package com.kernarix.kynetic.feature.workout

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserExerciseOverride
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startAddExerciseAddDropStepWeightAndFinishFlow() = runTest {
        val workoutRepo = InMemoryWorkoutRepository()
        val exerciseRepo = FakeExerciseRepository()
        val prefsRepo = FakeUserPreferencesRepository()
        val seeder = FakeCatalogueSeeder()

        val viewModel = WorkoutViewModel(
            savedStateHandle = SavedStateHandle(),
            workoutRepository = workoutRepo,
            exerciseRepository = exerciseRepo,
            userPreferencesRepository = prefsRepo,
            catalogueSeeder = seeder
        )

        viewModel.uiState.test {
            awaitItem() // initial loading
            testDispatcher.scheduler.advanceUntilIdle()
            val idle = expectMostRecentItem()
            assertFalse(idle.isLoading)
            assertNull(idle.session)
            assertEquals(1, idle.pickerExercises.size)

            viewModel.onStartWorkout("Push A")
            testDispatcher.scheduler.advanceUntilIdle()
            val started = expectMostRecentItem()
            assertNotNull(started.session)
            assertEquals("Push A", started.session?.name)

            viewModel.onAddExercise("barbell_bench_press")
            testDispatcher.scheduler.advanceUntilIdle()
            val withExercise = expectMostRecentItem()
            val entry = withExercise.session?.entries?.single()
            assertNotNull(entry)
            val set = entry!!.sets.single()
            val segment = set.segments.single()

            // Step weight +1 step in KG -> 2.5 kg
            viewModel.onStepSegmentWeight(segment, +1)
            testDispatcher.scheduler.advanceUntilIdle()
            val afterStepKg = expectMostRecentItem()
            val steppedKg = afterStepKg.session!!.entries.single().sets.single().segments.single()
            assertEquals(2.5, steppedKg.loadKg ?: 0.0, 0.01)

            // Add drop segment inside the same set
            viewModel.onAddDropSegment(set.id)
            testDispatcher.scheduler.advanceUntilIdle()
            val afterDrop = expectMostRecentItem()
            val dropSet = afterDrop.session!!.entries.single().sets.single()
            assertEquals(2, dropSet.segments.size)
            assertEquals(SetType.DROP, dropSet.setType)

            // Complete set -> activates rest timer (pause immediately so coroutine completes cleanly)
            viewModel.onUpdateSet(
                entryRestTargetSeconds = 60,
                previousSet = dropSet,
                setType = dropSet.setType,
                isCompleted = true,
                rpe = 8.5,
                rir = 1,
                isFailure = false,
                notes = "Strong"
            )
            testDispatcher.scheduler.runCurrent()
            viewModel.onToggleRestTimerPause()
            testDispatcher.scheduler.advanceUntilIdle()

            val latest = expectMostRecentItem()
            assertTrue(latest.restTimer.isVisible)
            assertFalse(latest.restTimer.isRunning)
            assertEquals(60, latest.restTimer.totalSeconds)

            // Finish workout -> clears active session and dismisses rest timer
            viewModel.onFinishWorkout()
            testDispatcher.scheduler.advanceUntilIdle()
            val finished = expectMostRecentItem()
            assertNull(finished.session)
            assertFalse(finished.restTimer.isVisible)
        }
    }

    @Test
    fun abandonWorkoutDiscardsSessionWithoutRecordingIt() = runTest {
        val workoutRepo = InMemoryWorkoutRepository()
        val viewModel = WorkoutViewModel(
            savedStateHandle = SavedStateHandle(),
            workoutRepository = workoutRepo,
            exerciseRepository = FakeExerciseRepository(),
            userPreferencesRepository = FakeUserPreferencesRepository(),
            catalogueSeeder = FakeCatalogueSeeder()
        )

        viewModel.uiState.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onStartWorkout("Abandoned Push")
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onAddExercise("barbell_bench_press")
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(1, workoutRepo.recordedSessions().size)

            viewModel.onAbandonWorkout()
            testDispatcher.scheduler.advanceUntilIdle()

            val afterAbandon = expectMostRecentItem()
            assertNull(afterAbandon.session)
            assertTrue(workoutRepo.recordedSessions().isEmpty())
        }
    }

    private class FakeCatalogueSeeder : CatalogueSeeder {
        override suspend fun seedIfNeeded(): Result<CatalogueStatus> = Result.success(
            CatalogueStatus("1.0.0-pilot", 26, 44, 1_000L)
        )
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences(weightUnit = WeightUnit.KG))
        override val preferences: Flow<UserPreferences> = prefs
        override suspend fun setWeightUnit(unit: WeightUnit) {
            prefs.value = prefs.value.copy(weightUnit = unit)
        }
        override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
        override suspend fun setIncludeWarmupsInExposure(include: Boolean) = Unit
        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) = Unit
        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) = Unit
        override suspend fun replacePreferences(preferences: UserPreferences) {
            prefs.value = preferences
        }
    }

    private class FakeExerciseRepository : ExerciseRepository {
        private val sampleExercise = Exercise(
            id = "barbell_bench_press",
            slug = "barbell-bench-press",
            name = "Barbell Bench Press",
            aliases = listOf("Bench"),
            description = "",
            instructions = emptyList(),
            formMistakes = emptyList(),
            safetyNotes = emptyList(),
            equipmentIds = listOf("barbell"),
            movementPatternIds = listOf("horizontal_push"),
            categoryIds = listOf("compound"),
            difficulty = ExerciseDifficulty.INTERMEDIATE,
            unilateralMode = UnilateralMode.BILATERAL,
            isBodyweight = false,
            isTimed = false,
            isCustom = false,
            source = "pilot",
            revision = 1,
            isArchived = false
        )

        override fun observeExercises(query: ExerciseSearchQuery): Flow<List<ExerciseListItem>> = flowOf(
            listOf(
                ExerciseListItem(
                    exercise = sampleExercise,
                    primeMoverLabels = listOf("Mid Chest"),
                    secondaryContributorCount = 2,
                    equipmentNames = listOf("Barbell"),
                    movementPatternNames = listOf("Horizontal Push"),
                    isFavorite = false,
                    lastPerformedEpochMillis = null
                )
            )
        )

        override fun observeExerciseDetail(exerciseId: String): Flow<ExerciseDetail?> = flowOf(
            ExerciseDetail(
                exercise = sampleExercise,
                equipment = emptyList(),
                movementPatterns = emptyList(),
                categories = emptyList(),
                variants = emptyList(),
                baseContributions = emptyList(),
                variantContributions = emptyMap(),
                sourcesById = emptyMap(),
                isFavorite = false,
                userNotes = ""
            )
        )

        override fun observeFilterOptions(): Flow<ExerciseFilterOptions> = flowOf(ExerciseFilterOptions())
        override suspend fun toggleFavorite(exerciseId: String) = Unit
        override suspend fun updateUserNotes(exerciseId: String, notes: String) = Unit
        override suspend fun createCustomExercise(draft: CustomExerciseDraft) = Result.success("custom_1")
        override suspend fun updateCustomExercise(exerciseId: String, draft: CustomExerciseDraft) = Result.success(Unit)
        override suspend fun duplicateExerciseAsCustom(sourceExerciseId: String, customName: String?) = Result.success("custom_dup")
        override suspend fun archiveCustomExercise(exerciseId: String) = Result.success(Unit)
        override suspend fun restoreCustomExercise(exerciseId: String) = Result.success(Unit)
        override suspend fun saveBuiltInOverride(exerciseId: String, override: UserExerciseOverride) = Result.success(Unit)
        override suspend fun clearBuiltInOverride(exerciseId: String) = Result.success(Unit)
        override suspend fun saveCustomMappings(exerciseId: String, mappings: List<CustomMuscleMappingDraft>) = Result.success(Unit)
        override suspend fun clearCustomMappings(exerciseId: String) = Result.success(Unit)
        override suspend fun setExerciseTags(exerciseId: String, tags: List<String>) = Result.success(Unit)
    }

    private class InMemoryWorkoutRepository : WorkoutRepository {
        private val sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
        private var idSeq = 0

        override fun observeActiveSession(): Flow<WorkoutSession?> =
            sessions.map { list -> list.firstOrNull { it.status == WorkoutSessionStatus.IN_PROGRESS } }

        override fun observeSession(sessionId: String): Flow<WorkoutSession?> =
            sessions.map { list -> list.firstOrNull { it.id == sessionId } }

        override fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionSummary>> = flowOf(emptyList())
        override fun observeCompletedSessionDetailsInRange(
            startLocalDateIso: String,
            endLocalDateIso: String
        ): Flow<List<WorkoutSession>> = flowOf(emptyList())
        override fun observeAllCompletedSessionDetails(): Flow<List<WorkoutSession>> = flowOf(emptyList())
        override fun observeRecentTrainingDates(sinceLocalDateIso: String): Flow<Set<String>> = flowOf(emptySet())
        override fun observeLatestPerformanceForExercises(
            exerciseIds: List<String>
        ): Flow<Map<String, PreviousExercisePerformance>> = flowOf(emptyMap())

        override suspend fun startOrResumeWorkout(name: String?): Result<WorkoutSession> {
            val existing = sessions.value.firstOrNull { it.status == WorkoutSessionStatus.IN_PROGRESS }
            if (existing != null) return Result.success(existing)
            val created = WorkoutSession(
                id = "s-${++idSeq}",
                name = name,
                startedAtEpochMillis = 1_000L,
                endedAtEpochMillis = null,
                localDateIso = "2026-12-11",
                timezoneId = "UTC",
                status = WorkoutSessionStatus.IN_PROGRESS
            )
            sessions.value = sessions.value + created
            return Result.success(created)
        }

        override suspend fun updateSessionMetadata(sessionId: String, name: String?, notes: String): Result<Unit> =
            Result.success(Unit)

        override suspend fun finishWorkout(sessionId: String): Result<WorkoutSession> {
            var finished: WorkoutSession? = null
            sessions.value = sessions.value.map { s ->
                if (s.id == sessionId) {
                    s.copy(status = WorkoutSessionStatus.COMPLETED, endedAtEpochMillis = 2_000L)
                        .also { finished = it }
                } else {
                    s
                }
            }
            return Result.success(finished!!)
        }

        fun recordedSessions(): List<WorkoutSession> = sessions.value

        override suspend fun abandonWorkout(sessionId: String): Result<Unit> {
            sessions.value = sessions.value.filterNot { it.id == sessionId }
            return Result.success(Unit)
        }

        override suspend fun deleteWorkout(sessionId: String): Result<Unit> = Result.success(Unit)
        override suspend fun duplicateCompletedWorkoutAsActive(sessionId: String): Result<WorkoutSession> =
            Result.failure(UnsupportedOperationException())

        override suspend fun addExerciseToSession(
            sessionId: String,
            exerciseId: String,
            variantId: String?
        ): Result<WorkoutExerciseEntry> {
            val entryId = "e-${++idSeq}"
            val setId = "set-${++idSeq}"
            val segId = "seg-${++idSeq}"
            val entry = WorkoutExerciseEntry(
                id = entryId,
                workoutSessionId = sessionId,
                exerciseId = exerciseId,
                exerciseNameSnapshot = "Barbell Bench Press",
                position = 0,
                sets = listOf(
                    PerformedSet(
                        id = setId,
                        workoutExerciseEntryId = entryId,
                        setNumber = 1,
                        setType = SetType.WORKING,
                        isCompleted = false,
                        segments = listOf(
                            SetSegment(
                                id = segId,
                                performedSetId = setId,
                                segmentIndex = 0,
                                loadKg = null,
                                loadKind = LoadKind.EXTERNAL_LOAD,
                                reps = null
                            )
                        )
                    )
                )
            )
            sessions.value = sessions.value.map { s ->
                if (s.id == sessionId) s.copy(entries = s.entries + entry) else s
            }
            return Result.success(entry)
        }

        override suspend fun removeExerciseFromSession(entryId: String): Result<Unit> = Result.success(Unit)
        override suspend fun moveExerciseInSession(sessionId: String, entryId: String, moveUp: Boolean): Result<Unit> =
            Result.success(Unit)
        override suspend fun selectVariantForEntry(entryId: String, variantId: String?): Result<Unit> =
            Result.success(Unit)
        override suspend fun updateEntryNotes(entryId: String, notes: String): Result<Unit> = Result.success(Unit)
        override suspend fun updateEntryRestTarget(entryId: String, restTargetSeconds: Int?): Result<Unit> =
            Result.success(Unit)
        override suspend fun addSetToEntry(entryId: String, setType: SetType?, copyLastSet: Boolean): Result<PerformedSet> =
            Result.failure(UnsupportedOperationException())
        override suspend fun duplicateSet(setId: String): Result<PerformedSet> =
            Result.failure(UnsupportedOperationException())
        override suspend fun deleteSet(setId: String): Result<Unit> = Result.success(Unit)

        override suspend fun updateSet(
            setId: String,
            setType: SetType,
            isCompleted: Boolean,
            rpe: Double?,
            rir: Int?,
            isFailure: Boolean,
            restSecondsAfter: Int?,
            notes: String
        ): Result<Unit> {
            sessions.value = sessions.value.map { session ->
                session.copy(
                    entries = session.entries.map { entry ->
                        entry.copy(
                            sets = entry.sets.map { set ->
                                if (set.id == setId) {
                                    set.copy(
                                        setType = setType,
                                        isCompleted = isCompleted,
                                        rpe = rpe,
                                        rir = rir,
                                        isFailure = isFailure,
                                        notes = notes
                                    )
                                } else {
                                    set
                                }
                            }
                        )
                    }
                )
            }
            return Result.success(Unit)
        }

        override suspend fun applyPreviousSetSuggestion(setId: String, sourceSet: PerformedSet): Result<Unit> =
            Result.success(Unit)

        override suspend fun addSegmentToSet(setId: String, copyLastSegment: Boolean): Result<SetSegment> {
            val newSegment = SetSegment(
                id = "seg-${++idSeq}",
                performedSetId = setId,
                segmentIndex = 1,
                loadKg = 0.0,
                loadKind = LoadKind.EXTERNAL_LOAD,
                reps = null
            )
            sessions.value = sessions.value.map { session ->
                session.copy(
                    entries = session.entries.map { entry ->
                        entry.copy(
                            sets = entry.sets.map { set ->
                                if (set.id == setId) {
                                    set.copy(
                                        setType = SetType.DROP,
                                        segments = set.segments + newSegment
                                    )
                                } else {
                                    set
                                }
                            }
                        )
                    }
                )
            }
            return Result.success(newSegment)
        }

        override suspend fun updateSegment(
            segmentId: String,
            loadKg: Double?,
            loadKind: LoadKind,
            reps: Int?,
            durationSeconds: Int?,
            distanceMeters: Double?,
            assistanceKg: Double?,
            side: ExecutionSide,
            notes: String
        ): Result<Unit> {
            sessions.value = sessions.value.map { session ->
                session.copy(
                    entries = session.entries.map { entry ->
                        entry.copy(
                            sets = entry.sets.map { set ->
                                set.copy(
                                    segments = set.segments.map { seg ->
                                        if (seg.id == segmentId) {
                                            seg.copy(
                                                loadKg = loadKg,
                                                loadKind = loadKind,
                                                reps = reps,
                                                durationSeconds = durationSeconds,
                                                assistanceKg = assistanceKg,
                                                side = side,
                                                notes = notes
                                            )
                                        } else {
                                            seg
                                        }
                                    }
                                )
                            }
                        )
                    }
                )
            }
            return Result.success(Unit)
        }

        override suspend fun removeSegment(segmentId: String): Result<Unit> = Result.success(Unit)
        override suspend fun moveSegment(setId: String, segmentId: String, moveUp: Boolean): Result<Unit> =
            Result.success(Unit)
    }
}
