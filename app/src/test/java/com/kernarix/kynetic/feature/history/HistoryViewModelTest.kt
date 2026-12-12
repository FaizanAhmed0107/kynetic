package com.kernarix.kynetic.feature.history

import app.cash.turbine.test
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.MuscleExposureCalculator
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExposureCalculationConfig
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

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
    fun filtersDateRangesComputesTrendsExposureAndHandlesDelete() = runTest {
        val workoutRepo = FakeWorkoutRepository()
        val analyticsRepo = FakeAnalyticsRepository(workoutRepo)
        val prefsRepo = FakeUserPreferencesRepository()
        val viewModel = HistoryViewModel(
            workoutRepository = workoutRepo,
            analyticsRepository = analyticsRepo,
            userPreferencesRepository = prefsRepo,
            timeProvider = FakeTimeProvider()
        )

        viewModel.uiState.test {
            awaitItem() // initial loading
            testDispatcher.scheduler.advanceUntilIdle()

            // Default preset WEEK (2026-12-05 .. 2026-12-11) includes s2 (2026-12-10) only
            val weekState = expectMostRecentItem()
            assertEquals(DateRangePreset.WEEK, weekState.selectedRange.preset)
            assertEquals(1, weekState.dateGroups.size)
            assertEquals("Push Day", weekState.dateGroups.first().sessions.first().summary.name)
            assertEquals(1, weekState.exerciseRecords.size)
            assertEquals(100.0, weekState.selectedExerciseRecord?.maxLoadKg ?: 0.0, 0.01)
            assertEquals(1, weekState.exposureSummary?.totalCompletedSessions)

            // Switch to MONTH -> includes both s2 (2026-12-10) and s1 (2026-11-20)
            viewModel.onSelectPreset(DateRangePreset.MONTH)
            testDispatcher.scheduler.advanceUntilIdle()
            val monthState = expectMostRecentItem()
            assertEquals(2, monthState.dateGroups.size)

            // Switch to DAY (2026-12-11) -> 0 sessions
            viewModel.onSelectPreset(DateRangePreset.DAY)
            testDispatcher.scheduler.advanceUntilIdle()
            val dayState = expectMostRecentItem()
            assertTrue(dayState.dateGroups.isEmpty())

            // Duplicate fails with clear message when active session exists
            var callbackCalled = false
            viewModel.onDuplicateSession("s2") { callbackCalled = true }
            testDispatcher.scheduler.advanceUntilIdle()
            val errorState = expectMostRecentItem()
            assertEquals(false, callbackCalled)
            assertNotNull(errorState.errorMessage)

            // Delete removes session from history
            viewModel.onSelectPreset(DateRangePreset.MONTH)
            viewModel.onDeleteSession("s1")
            testDispatcher.scheduler.advanceUntilIdle()
            val afterDelete = expectMostRecentItem()
            assertEquals(1, afterDelete.dateGroups.size)
        }
    }

    private class FakeTimeProvider : TimeProvider {
        override fun nowEpochMillis(): Long = 1_797_000_000_000L
        override fun zoneId(): String = "UTC"
        override fun localDateIso(epochMillis: Long, zoneId: String): String = "2026-12-11"
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = prefs
        override suspend fun setWeightUnit(unit: WeightUnit) = Unit
        override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
        override suspend fun setIncludeWarmupsInExposure(include: Boolean) = Unit
        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) = Unit
        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) = Unit
        override suspend fun replacePreferences(preferences: UserPreferences) = Unit
    }

    private class FakeAnalyticsRepository(
        private val workoutRepo: FakeWorkoutRepository
    ) : AnalyticsRepository {
        private val chestMuscle = Muscle(
            id = "pec_sternal",
            parentId = null,
            bodyRegionId = "upper",
            muscleGroupId = "chest",
            name = "Pectoralis Major (Sternal)",
            commonName = "Mid Chest",
            anatomicalLevel = AnatomicalLevel.HEAD,
            sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
            depthLayer = MuscleDepthLayer.SUPERFICIAL,
            description = "",
            functionTags = emptyList(),
            isVisibleIn3D = true,
            meshNodeIds = emptyList(),
            source = "pilot",
            confidenceNotes = "",
            revision = 1
        )
        private val mappings = mapOf(
            "bench" to listOf(
                ExerciseMuscleMapping(
                    id = "m1",
                    exerciseId = "bench",
                    variantId = null,
                    muscleRegionId = "pec_sternal",
                    contributionLevel = ContributionLevel.PRIME_MOVER,
                    role = "prime_mover",
                    confidence = ConfidenceLevel.HIGH,
                    rationale = "Primary mover",
                    conditions = emptyList(),
                    sourceIds = listOf("src1"),
                    reviewStatus = ReviewStatus.PUBLISHED,
                    revision = 1
                )
            )
        )

        override fun observeMuscleExposure(range: AnalyticsDateRange): Flow<PeriodMuscleExposureSummary> =
            workoutRepo.observeAllCompletedSessionDetails().map { sessions ->
                MuscleExposureCalculator.calculate(
                    range = range,
                    sessions = sessions,
                    muscles = listOf(chestMuscle),
                    mappingsByExercise = mappings,
                    config = ExposureCalculationConfig()
                )
            }
    }

    private class FakeWorkoutRepository : WorkoutRepository {
        private val completedSessions = MutableStateFlow(
            listOf(
                WorkoutSession(
                    id = "s2",
                    name = "Push Day",
                    startedAtEpochMillis = 2_000_000L,
                    endedAtEpochMillis = 5_600_000L,
                    localDateIso = "2026-12-10",
                    timezoneId = "UTC",
                    status = WorkoutSessionStatus.COMPLETED,
                    entries = listOf(
                        WorkoutExerciseEntry(
                            id = "e2",
                            workoutSessionId = "s2",
                            exerciseId = "bench",
                            exerciseNameSnapshot = "Barbell Bench Press",
                            position = 0,
                            sets = listOf(
                                PerformedSet(
                                    id = "set2",
                                    workoutExerciseEntryId = "e2",
                                    setNumber = 1,
                                    setType = SetType.WORKING,
                                    isCompleted = true,
                                    segments = listOf(
                                        SetSegment("seg2", "set2", 0, 100.0, LoadKind.EXTERNAL_LOAD, 5)
                                    )
                                )
                            )
                        )
                    )
                ),
                WorkoutSession(
                    id = "s1",
                    name = "Old Push",
                    startedAtEpochMillis = 1_000_000L,
                    endedAtEpochMillis = 4_000_000L,
                    localDateIso = "2026-11-20",
                    timezoneId = "UTC",
                    status = WorkoutSessionStatus.COMPLETED,
                    entries = listOf(
                        WorkoutExerciseEntry(
                            id = "e1",
                            workoutSessionId = "s1",
                            exerciseId = "bench",
                            exerciseNameSnapshot = "Barbell Bench Press",
                            position = 0,
                            sets = listOf(
                                PerformedSet(
                                    id = "set1",
                                    workoutExerciseEntryId = "e1",
                                    setNumber = 1,
                                    setType = SetType.WORKING,
                                    isCompleted = true,
                                    segments = listOf(
                                        SetSegment("seg1", "set1", 0, 80.0, LoadKind.EXTERNAL_LOAD, 8)
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )

        override fun observeActiveSession(): Flow<WorkoutSession?> = flowOf(null)
        override fun observeSession(sessionId: String): Flow<WorkoutSession?> =
            completedSessions.map { list -> list.firstOrNull { it.id == sessionId } }
        override fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionSummary>> = flowOf(emptyList())
        override fun observeCompletedSessionDetailsInRange(
            startLocalDateIso: String,
            endLocalDateIso: String
        ): Flow<List<WorkoutSession>> = completedSessions.map { list ->
            list.filter { it.localDateIso in startLocalDateIso..endLocalDateIso }
        }
        override fun observeAllCompletedSessionDetails(): Flow<List<WorkoutSession>> = completedSessions
        override fun observeRecentTrainingDates(sinceLocalDateIso: String): Flow<Set<String>> = flowOf(emptySet())
        override fun observeLatestPerformanceForExercises(
            exerciseIds: List<String>
        ): Flow<Map<String, PreviousExercisePerformance>> = flowOf(emptyMap())

        override suspend fun startOrResumeWorkout(name: String?): Result<WorkoutSession> =
            Result.failure(UnsupportedOperationException())
        override suspend fun updateSessionMetadata(sessionId: String, name: String?, notes: String) = Result.success(Unit)
        override suspend fun finishWorkout(sessionId: String): Result<WorkoutSession> =
            Result.failure(UnsupportedOperationException())
        override suspend fun abandonWorkout(sessionId: String) = Result.success(Unit)
        override suspend fun deleteWorkout(sessionId: String): Result<Unit> {
            completedSessions.value = completedSessions.value.filterNot { it.id == sessionId }
            return Result.success(Unit)
        }
        override suspend fun duplicateCompletedWorkoutAsActive(sessionId: String): Result<WorkoutSession> =
            Result.failure(IllegalStateException("Finish or abandon your active workout before starting a duplicated workout."))

        override suspend fun addExerciseToSession(sessionId: String, exerciseId: String, variantId: String?): Result<WorkoutExerciseEntry> =
            Result.failure(UnsupportedOperationException())
        override suspend fun removeExerciseFromSession(entryId: String) = Result.success(Unit)
        override suspend fun moveExerciseInSession(sessionId: String, entryId: String, moveUp: Boolean) = Result.success(Unit)
        override suspend fun selectVariantForEntry(entryId: String, variantId: String?) = Result.success(Unit)
        override suspend fun updateEntryNotes(entryId: String, notes: String) = Result.success(Unit)
        override suspend fun updateEntryRestTarget(entryId: String, restTargetSeconds: Int?) = Result.success(Unit)
        override suspend fun addSetToEntry(entryId: String, setType: SetType?, copyLastSet: Boolean): Result<PerformedSet> =
            Result.failure(UnsupportedOperationException())
        override suspend fun duplicateSet(setId: String): Result<PerformedSet> =
            Result.failure(UnsupportedOperationException())
        override suspend fun deleteSet(setId: String) = Result.success(Unit)
        override suspend fun updateSet(
            setId: String,
            setType: SetType,
            isCompleted: Boolean,
            rpe: Double?,
            rir: Int?,
            isFailure: Boolean,
            restSecondsAfter: Int?,
            notes: String
        ) = Result.success(Unit)
        override suspend fun applyPreviousSetSuggestion(setId: String, sourceSet: PerformedSet) = Result.success(Unit)
        override suspend fun addSegmentToSet(setId: String, copyLastSegment: Boolean): Result<SetSegment> =
            Result.failure(UnsupportedOperationException())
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
        ) = Result.success(Unit)
        override suspend fun removeSegment(segmentId: String) = Result.success(Unit)
        override suspend fun moveSegment(setId: String, segmentId: String, moveUp: Boolean) = Result.success(Unit)
    }
}
