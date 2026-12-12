package com.kernarix.kynetic

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.data.catalogue.AssetCatalogueLoader
import com.kernarix.kynetic.core.data.catalogue.CatalogueSeederImpl
import com.kernarix.kynetic.core.data.repository.BackupRepositoryImpl
import com.kernarix.kynetic.core.data.repository.ExerciseRepositoryImpl
import com.kernarix.kynetic.core.data.repository.WorkoutRepositoryImpl
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ImportMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserExerciseOverride
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackupRoundTripInstrumentedTest {

    private lateinit var context: Context
    private lateinit var database: KyneticDatabase
    private lateinit var preferencesRepo: InMemoryUserPreferencesRepository
    private lateinit var timeProvider: MutableTestTimeProvider
    private lateinit var seeder: CatalogueSeederImpl
    private lateinit var exerciseRepo: ExerciseRepositoryImpl
    private lateinit var workoutRepo: WorkoutRepositoryImpl
    private lateinit var backupRepo: BackupRepositoryImpl

    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.IO
        override val default: CoroutineDispatcher = Dispatchers.Default
    }

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        clearRecoveryFolder()

        database = Room.inMemoryDatabaseBuilder(context, KyneticDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesRepo = InMemoryUserPreferencesRepository()
        timeProvider = MutableTestTimeProvider(1_765_000_000_000L)

        seeder = CatalogueSeederImpl(
            database = database,
            catalogueMetadataDao = database.catalogueMetadataDao(),
            anatomyDao = database.anatomyDao(),
            exerciseDao = database.exerciseDao(),
            assetLoader = AssetCatalogueLoader(context, dispatchers),
            timeProvider = timeProvider,
            dispatcherProvider = dispatchers
        )
        exerciseRepo = ExerciseRepositoryImpl(
            database = database,
            exerciseDao = database.exerciseDao(),
            anatomyDao = database.anatomyDao(),
            customCatalogueDao = database.customCatalogueDao(),
            timeProvider = timeProvider,
            dispatcherProvider = dispatchers
        )
        workoutRepo = WorkoutRepositoryImpl(
            database = database,
            workoutDao = database.workoutDao(),
            exerciseDao = database.exerciseDao(),
            customCatalogueDao = database.customCatalogueDao(),
            timeProvider = timeProvider,
            dispatcherProvider = dispatchers
        )
        backupRepo = BackupRepositoryImpl(
            context = context,
            database = database,
            catalogueMetadataDao = database.catalogueMetadataDao(),
            anatomyDao = database.anatomyDao(),
            exerciseDao = database.exerciseDao(),
            workoutDao = database.workoutDao(),
            customCatalogueDao = database.customCatalogueDao(),
            userPreferencesRepository = preferencesRepo,
            timeProvider = timeProvider,
            dispatcherProvider = dispatchers
        )

        val seedStatus = seeder.seedIfNeeded().getOrThrow()
        assertTrue(seedStatus.exerciseCount >= 25)
    }

    @After
    fun tearDown() {
        database.close()
        clearRecoveryFolder()
    }

    @Test
    fun fullBackupExportCleanResetAndImportRestores100PercentParity() = runTest {
        // 1. Customize preferences
        preferencesRepo.replacePreferences(
            UserPreferences(
                weightUnit = WeightUnit.LB,
                themeMode = ThemeMode.DARK,
                includeWarmupsInExposure = true,
                warmupExposureWeight = 0.3,
                heatmapScaleMode = HeatmapScaleMode.CONSISTENT_THRESHOLD,
                userBodyweightKg = 82.5
            )
        )

        // 2. Create custom exercise, duplicate built-in, save non-destructive override + custom mappings + tags + favorite/notes
        val customId = exerciseRepo.createCustomExercise(
            CustomExerciseDraft(
                name = "Ring Chest Fly",
                aliases = listOf("Gymnastic Fly", "Ring Fly"),
                description = "Controlled bodyweight chest fly on rings.",
                instructions = listOf("Set rings at chest height", "Lower under control"),
                formMistakes = listOf("Dropping elbows below torso"),
                safetyNotes = listOf("Keep shoulder blades depressed"),
                equipmentIds = listOf("dumbbell"),
                movementPatternIds = listOf("horizontal_push"),
                categoryIds = listOf("isolation"),
                difficulty = ExerciseDifficulty.INTERMEDIATE,
                unilateralMode = UnilateralMode.BILATERAL,
                isBodyweight = true,
                isTimed = false,
                mappings = listOf(
                    CustomMuscleMappingDraft(
                        muscleRegionId = "pec_sternal",
                        contributionLevel = ContributionLevel.PRIME_MOVER,
                        role = "prime_mover",
                        confidence = ConfidenceLevel.HIGH,
                        rationale = "Primary horizontal adductor on rings."
                    )
                ),
                tags = listOf("Home Gym", "Hypertrophy")
            )
        ).getOrThrow()

        val duplicatedId = exerciseRepo.duplicateExerciseAsCustom(
            sourceExerciseId = "barbell_bench_press",
            customName = "Tempo Bench Press"
        ).getOrThrow()

        exerciseRepo.saveBuiltInOverride(
            exerciseId = "barbell_bench_press",
            override = UserExerciseOverride(
                exerciseId = "barbell_bench_press",
                customName = "Paused Barbell Bench Press",
                customAliases = listOf("Comp Bench", "Paused Bench"),
                customDescription = "Competition-style pause on chest.",
                customInstructions = listOf("Pause 1 second on chest", "Drive straight up"),
                customNotes = "Tuck elbows ~45 deg."
            )
        ).getOrThrow()

        exerciseRepo.saveCustomMappings(
            exerciseId = "barbell_bench_press",
            mappings = listOf(
                CustomMuscleMappingDraft(
                    muscleRegionId = "pec_sternal",
                    contributionLevel = ContributionLevel.PRIME_MOVER,
                    role = "prime_mover",
                    confidence = ConfidenceLevel.HIGH,
                    rationale = "Custom high-focus chest cue."
                ),
                CustomMuscleMappingDraft(
                    muscleRegionId = "triceps_lateral_head",
                    contributionLevel = ContributionLevel.STRONG_SYNERGIST,
                    role = "strong_synergist",
                    confidence = ConfidenceLevel.MEDIUM,
                    rationale = "Lockout drive."
                )
            )
        ).getOrThrow()

        exerciseRepo.setExerciseTags("barbell_bench_press", listOf("Strength", "Push A")).getOrThrow()
        exerciseRepo.toggleFavorite("barbell_bench_press")
        exerciseRepo.updateUserNotes("barbell_bench_press", "Use 20kg competition plates.")

        // 3. Log & complete a workout with variant + ordinary set + multi-segment drop set + RPE/RIR
        val started = workoutRepo.startOrResumeWorkout("Heavy Push").getOrThrow()
        workoutRepo.updateSessionMetadata(started.id, "Heavy Push", "Strong session").getOrThrow()

        val benchEntry = workoutRepo.addExerciseToSession(
            sessionId = started.id,
            exerciseId = "barbell_bench_press",
            variantId = "barbell_bench_press_close_grip"
        ).getOrThrow()
        workoutRepo.updateEntryNotes(benchEntry.id, "2-count pause").getOrThrow()

        val firstSet = benchEntry.sets.first()
        workoutRepo.updateSegment(
            segmentId = firstSet.segments.first().id,
            loadKg = 100.0,
            loadKind = LoadKind.EXTERNAL_LOAD,
            reps = 6,
            durationSeconds = null,
            distanceMeters = null,
            assistanceKg = null,
            side = ExecutionSide.BOTH,
            notes = "Top set"
        ).getOrThrow()
        workoutRepo.updateSet(
            setId = firstSet.id,
            setType = SetType.WORKING,
            isCompleted = true,
            rpe = 8.5,
            rir = 1,
            isFailure = false,
            restSecondsAfter = 180,
            notes = "Crisp lockout"
        ).getOrThrow()

        val dropSet = workoutRepo.addSetToEntry(
            entryId = benchEntry.id,
            setType = SetType.DROP,
            copyLastSet = true
        ).getOrThrow()
        val dropSeg2 = workoutRepo.addSegmentToSet(dropSet.id, copyLastSegment = true).getOrThrow()
        workoutRepo.updateSegment(
            segmentId = dropSet.segments.first().id,
            loadKg = 90.0,
            loadKind = LoadKind.EXTERNAL_LOAD,
            reps = 8,
            durationSeconds = null,
            distanceMeters = null,
            assistanceKg = null,
            side = ExecutionSide.BOTH,
            notes = "First drop"
        ).getOrThrow()
        workoutRepo.updateSegment(
            segmentId = dropSeg2.id,
            loadKg = 70.0,
            loadKind = LoadKind.EXTERNAL_LOAD,
            reps = 10,
            durationSeconds = null,
            distanceMeters = null,
            assistanceKg = null,
            side = ExecutionSide.BOTH,
            notes = "Second drop"
        ).getOrThrow()
        workoutRepo.updateSet(
            setId = dropSet.id,
            setType = SetType.DROP,
            isCompleted = true,
            rpe = 9.5,
            rir = 0,
            isFailure = true,
            restSecondsAfter = 120,
            notes = "To failure"
        ).getOrThrow()

        val customEntry = workoutRepo.addExerciseToSession(started.id, customId).getOrThrow()
        workoutRepo.updateSegment(
            segmentId = customEntry.sets.first().segments.first().id,
            loadKg = null,
            loadKind = LoadKind.BODYWEIGHT,
            reps = 12,
            durationSeconds = null,
            distanceMeters = null,
            assistanceKg = null,
            side = ExecutionSide.BOTH,
            notes = "Tempo 3-1-1"
        ).getOrThrow()
        workoutRepo.updateSet(
            setId = customEntry.sets.first().id,
            setType = SetType.BODYWEIGHT,
            isCompleted = true,
            rpe = 8.0,
            rir = 2,
            isFailure = false,
            restSecondsAfter = 90,
            notes = ""
        ).getOrThrow()

        timeProvider.now += 2_400_000L
        val finishedBefore = workoutRepo.finishWorkout(started.id).getOrThrow()
        val customDetailBefore = exerciseRepo.observeExerciseDetail(customId).first()!!
        val duplicatedDetailBefore = exerciseRepo.observeExerciseDetail(duplicatedId).first()!!
        val benchDetailBefore = exerciseRepo.observeExerciseDetail("barbell_bench_press").first()!!
        val benchLastPerformedBefore = database.exerciseDao()
            .getUserExerciseState("barbell_bench_press")
            ?.lastPerformedEpochMillis
        val prefsBefore = preferencesRepo.preferences.first()

        // 4. Export full backup
        val exportedJson = backupRepo.exportBackupJson().getOrThrow()

        // 5. Reset all user data & verify built-in catalogue remains intact
        backupRepo.resetUserData().getOrThrow()
        assertTrue(workoutRepo.observeCompletedSessions().first().isEmpty())
        assertNull(exerciseRepo.observeExerciseDetail(customId).first())
        assertNull(exerciseRepo.observeExerciseDetail(duplicatedId).first())
        assertEquals(UserPreferences(), preferencesRepo.preferences.first())

        val builtInAfterReset = exerciseRepo.observeExerciseDetail("barbell_bench_press").first()!!
        assertEquals("Barbell Bench Press", builtInAfterReset.exercise.name)
        assertFalse(builtInAfterReset.exercise.hasOverride)
        assertFalse(builtInAfterReset.hasCustomMappings)
        assertTrue(builtInAfterReset.userTags.isEmpty())

        // 6. Stage preview & import in REPLACE_USER_DATA mode
        val preview = backupRepo.previewImport(exportedJson)
        assertTrue(preview.isValid)
        assertEquals(1, preview.sessionCount)
        assertEquals(2, preview.entryCount)
        assertEquals(3, preview.setCount)
        assertEquals(4, preview.segmentCount)
        assertEquals(2, preview.customExerciseCount)
        assertEquals(1, preview.overrideCount)
        assertEquals(11, preview.customMappingCount)
        assertEquals(1, preview.favoriteCount)
        assertEquals(4, preview.userTagCount)

        val report = backupRepo.importBackup(exportedJson, ImportMode.REPLACE_USER_DATA).getOrThrow()
        assertEquals(1, report.importedSessions)
        assertEquals(2, report.importedCustomExercises)
        assertEquals(1, report.importedOverrides)
        assertEquals(11, report.importedCustomMappings)
        assertEquals(4, report.importedUserTags)
        assertTrue(report.preferencesRestored)
        assertTrue(report.recoverySnapshotCreated)

        // 7. Assert 100% parity
        assertEquals(prefsBefore, preferencesRepo.preferences.first())

        val finishedAfter = workoutRepo.observeSession(finishedBefore.id).first()!!
        assertEquals(finishedBefore.name, finishedAfter.name)
        assertEquals(finishedBefore.notes, finishedAfter.notes)
        assertEquals(finishedBefore.status, finishedAfter.status)
        assertEquals(finishedBefore.startedAtEpochMillis, finishedAfter.startedAtEpochMillis)
        assertEquals(finishedBefore.endedAtEpochMillis, finishedAfter.endedAtEpochMillis)
        assertEquals(finishedBefore.entries.size, finishedAfter.entries.size)
        assertEquals(
            finishedBefore.entries[0].mappingRevisionSnapshot,
            finishedAfter.entries[0].mappingRevisionSnapshot
        )
        assertEquals(finishedBefore.entries[0].variantId, finishedAfter.entries[0].variantId)
        assertEquals(
            finishedBefore.entries[0].sets[1].segments.map { it.loadKg to it.reps },
            finishedAfter.entries[0].sets[1].segments.map { it.loadKg to it.reps }
        )
        assertEquals(
            finishedBefore.entries[0].sets[1].rpe,
            finishedAfter.entries[0].sets[1].rpe
        )
        assertEquals(
            finishedBefore.entries[0].sets[1].isFailure,
            finishedAfter.entries[0].sets[1].isFailure
        )

        val customDetailAfter = exerciseRepo.observeExerciseDetail(customId).first()!!
        assertEquals(customDetailBefore.exercise.name, customDetailAfter.exercise.name)
        assertEquals(customDetailBefore.exercise.aliases, customDetailAfter.exercise.aliases)
        assertEquals(customDetailBefore.userTags, customDetailAfter.userTags)
        assertEquals(
            customDetailBefore.baseContributions.map { it.muscle.id to it.mapping.contributionLevel },
            customDetailAfter.baseContributions.map { it.muscle.id to it.mapping.contributionLevel }
        )

        val duplicatedDetailAfter = exerciseRepo.observeExerciseDetail(duplicatedId).first()!!
        assertEquals(duplicatedDetailBefore.exercise.name, duplicatedDetailAfter.exercise.name)
        assertEquals(duplicatedDetailBefore.variants.size, duplicatedDetailAfter.variants.size)

        val benchDetailAfter = exerciseRepo.observeExerciseDetail("barbell_bench_press").first()!!
        assertFalse(benchDetailAfter.exercise.isCustom)
        assertTrue(benchDetailAfter.exercise.hasOverride)
        assertTrue(benchDetailAfter.hasCustomMappings)
        assertEquals("Paused Barbell Bench Press", benchDetailAfter.exercise.name)
        assertEquals(benchDetailBefore.override?.customNotes, benchDetailAfter.override?.customNotes)
        assertEquals(benchDetailBefore.userNotes, benchDetailAfter.userNotes)
        assertEquals(benchDetailBefore.isFavorite, benchDetailAfter.isFavorite)
        assertEquals(benchDetailBefore.userTags.toSet(), benchDetailAfter.userTags.toSet())
        val benchLastPerformedAfter = database.exerciseDao()
            .getUserExerciseState("barbell_bench_press")
            ?.lastPerformedEpochMillis
        assertNotNull(benchLastPerformedBefore)
        assertEquals(benchLastPerformedBefore, benchLastPerformedAfter)
    }

    @Test
    fun malformedJsonAndFutureSchemaFailWithoutTouchingLiveData() = runTest {
        preferencesRepo.setWeightUnit(WeightUnit.LB)
        val liveCustomId = exerciseRepo.createCustomExercise(
            CustomExerciseDraft(name = "Safe Custom Press")
        ).getOrThrow()
        val liveSession = workoutRepo.startOrResumeWorkout("Live Session").getOrThrow()
        workoutRepo.addExerciseToSession(liveSession.id, "barbell_bench_press").getOrThrow()
        workoutRepo.finishWorkout(liveSession.id).getOrThrow()

        val validBackup = backupRepo.exportBackupJson().getOrThrow()
        val futureSchemaJson = validBackup.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")

        val malformedPreview = backupRepo.previewImport("{ not valid json")
        assertFalse(malformedPreview.isValid)
        assertTrue(backupRepo.importBackup("{ not valid json", ImportMode.REPLACE_USER_DATA).isFailure)

        val futurePreview = backupRepo.previewImport(futureSchemaJson)
        assertFalse(futurePreview.isValid)
        assertTrue(backupRepo.importBackup(futureSchemaJson, ImportMode.REPLACE_USER_DATA).isFailure)

        // Verify live state is untouched
        assertEquals(WeightUnit.LB, preferencesRepo.preferences.first().weightUnit)
        assertNotNull(exerciseRepo.observeExerciseDetail(liveCustomId).first())
        assertEquals(1, workoutRepo.observeCompletedSessions().first().size)
        assertEquals("Live Session", workoutRepo.observeCompletedSessions().first().first().name)
    }

    @Test
    fun mergeAndReplaceConflictRulesAndRecoverySnapshot() = runTest {
        // State A: session S1 + custom exercise C1 + favorite on barbell_bench_press
        preferencesRepo.setWeightUnit(WeightUnit.KG)
        val c1 = exerciseRepo.createCustomExercise(CustomExerciseDraft(name = "Dataset A Press")).getOrThrow()
        val s1 = workoutRepo.startOrResumeWorkout("Session A1").getOrThrow()
        workoutRepo.addExerciseToSession(s1.id, "barbell_bench_press").getOrThrow()
        workoutRepo.finishWorkout(s1.id).getOrThrow()
        val jsonA = backupRepo.exportBackupJson().getOrThrow()

        // Mutate into State B: reset, add custom exercise C2 + session S2 + LB preference
        backupRepo.resetUserData().getOrThrow()
        preferencesRepo.setWeightUnit(WeightUnit.LB)
        val c2 = exerciseRepo.createCustomExercise(CustomExerciseDraft(name = "Dataset B Row")).getOrThrow()
        val s2 = workoutRepo.startOrResumeWorkout("Session B1").getOrThrow()
        workoutRepo.addExerciseToSession(s2.id, c2).getOrThrow()
        workoutRepo.finishWorkout(s2.id).getOrThrow()
        exerciseRepo.toggleFavorite("barbell_bench_press")

        // Merge A into B: should preserve B's LB preference, keep S2 + C2, and append S1 + C1
        val mergeReport = backupRepo.importBackup(jsonA, ImportMode.MERGE).getOrThrow()
        assertFalse(mergeReport.preferencesRestored)
        assertEquals(1, mergeReport.importedSessions)
        assertEquals(1, mergeReport.importedCustomExercises)
        assertEquals(WeightUnit.LB, preferencesRepo.preferences.first().weightUnit)
        assertEquals(2, workoutRepo.observeCompletedSessions().first().size)
        assertNotNull(exerciseRepo.observeExerciseDetail(c1).first())
        assertNotNull(exerciseRepo.observeExerciseDetail(c2).first())
        assertTrue(exerciseRepo.observeExerciseDetail("barbell_bench_press").first()!!.isFavorite)

        // Re-merge same A: colliding session S1 & custom exercise C1 are skipped cleanly
        val repeatMerge = backupRepo.importBackup(jsonA, ImportMode.MERGE).getOrThrow()
        assertEquals(0, repeatMerge.importedSessions)
        assertEquals(1, repeatMerge.skippedSessions)
        assertEquals(0, repeatMerge.importedCustomExercises)
        assertEquals(1, repeatMerge.skippedCustomExercises)

        // Replace with A creates pre-restore snapshot of merged (A+B) state
        assertFalse(backupRepo.hasRecoverySnapshot())
        val replaceReport = backupRepo.importBackup(jsonA, ImportMode.REPLACE_USER_DATA).getOrThrow()
        assertTrue(replaceReport.recoverySnapshotCreated)
        assertTrue(backupRepo.hasRecoverySnapshot())
        assertEquals(WeightUnit.KG, preferencesRepo.preferences.first().weightUnit)
        assertEquals(1, workoutRepo.observeCompletedSessions().first().size)
        assertNull(exerciseRepo.observeExerciseDetail(c2).first())

        // Restore recovery snapshot brings back merged (A+B) state (2 sessions, LB, C1 & C2)
        backupRepo.restoreRecoverySnapshot().getOrThrow()
        assertEquals(WeightUnit.LB, preferencesRepo.preferences.first().weightUnit)
        assertEquals(2, workoutRepo.observeCompletedSessions().first().size)
        assertNotNull(exerciseRepo.observeExerciseDetail(c1).first())
        assertNotNull(exerciseRepo.observeExerciseDetail(c2).first())
        val archivedFiltered = exerciseRepo.observeExercises(
            ExerciseSearchQuery(customOnly = true, includeArchivedCustom = true)
        ).first()
        assertEquals(2, archivedFiltered.size)
    }

    private fun clearRecoveryFolder() {
        File(context.filesDir, "backup_recovery").deleteRecursively()
    }

    private class InMemoryUserPreferencesRepository : UserPreferencesRepository {
        private val state = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = state

        override suspend fun setWeightUnit(unit: WeightUnit) {
            state.update { it.copy(weightUnit = unit) }
        }

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.update { it.copy(themeMode = themeMode) }
        }

        override suspend fun setIncludeWarmupsInExposure(include: Boolean) {
            state.update { it.copy(includeWarmupsInExposure = include) }
        }

        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) {
            state.update { it.copy(heatmapScaleMode = mode) }
        }

        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) {
            state.update { it.copy(userBodyweightKg = bodyweightKg) }
        }

        override suspend fun replacePreferences(preferences: UserPreferences) {
            state.value = preferences
        }
    }

    private class MutableTestTimeProvider(var now: Long) : TimeProvider {
        override fun nowEpochMillis(): Long = now
        override fun zoneId(): String = "UTC"
        override fun localDateIso(epochMillis: Long, zoneId: String): String = "2026-12-11"
    }
}
