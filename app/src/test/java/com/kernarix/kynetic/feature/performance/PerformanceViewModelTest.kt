package com.kernarix.kynetic.feature.performance

import app.cash.turbine.test
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseProgressMetric
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformanceTimeframe
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.TrainingTrendMetric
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerformanceViewModelTest {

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
    fun emitsPerformanceReportAndRespondsToTimeframeExerciseAndMetricSelection() = runTest {
        val workoutRepo = FakeWorkoutRepository()
        val analyticsRepo = FakeAnalyticsRepository()
        val prefsRepo = FakeUserPreferencesRepository()
        val timeProvider = FakeTimeProvider()

        val viewModel = PerformanceViewModel(
            workoutRepository = workoutRepo,
            analyticsRepository = analyticsRepo,
            userPreferencesRepository = prefsRepo,
            timeProvider = timeProvider
        )

        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading)

            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            assertFalse(loaded.isLoading)
            assertEquals(PerformanceTimeframe.THIRTY_DAYS, loaded.selectedTimeframe)
            assertNotNull(loaded.report)
            assertEquals(2, loaded.report?.summary?.sessionCount)
            assertEquals(12.5, loaded.report?.exerciseImprovements?.firstOrNull()?.primaryPercentChange ?: 0.0, 0.01)

            viewModel.onSelectTrainingMetric(TrainingTrendMetric.WORKING_SETS)
            advanceUntilIdle()
            assertEquals(TrainingTrendMetric.WORKING_SETS, expectMostRecentItem().selectedTrainingMetric)

            viewModel.onSelectExerciseMetric(ExerciseProgressMetric.MAX_LOAD)
            advanceUntilIdle()
            assertEquals(ExerciseProgressMetric.MAX_LOAD, expectMostRecentItem().selectedExerciseMetric)

            viewModel.onSelectTimeframe(PerformanceTimeframe.ALL_TIME)
            advanceUntilIdle()
            val allTimeState = expectMostRecentItem()
            assertEquals(PerformanceTimeframe.ALL_TIME, allTimeState.selectedTimeframe)
            assertEquals(3, allTimeState.report?.summary?.sessionCount)

            prefsRepo.setWeightUnit(WeightUnit.LB)
            advanceUntilIdle()
            assertEquals(WeightUnit.LB, expectMostRecentItem().weightUnit)
        }
    }

    private class FakeTimeProvider : TimeProvider {
        override fun nowEpochMillis(): Long = 1_797_000_000_000L
        override fun zoneId(): String = "UTC"
        override fun localDateIso(epochMillis: Long, zoneId: String): String = "2026-12-11"
    }

    private class FakeAnalyticsRepository : AnalyticsRepository {
        override fun observeMuscleExposure(range: AnalyticsDateRange): Flow<PeriodMuscleExposureSummary> =
            flowOf(
                PeriodMuscleExposureSummary(
                    range = range,
                    scaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
                    includeWarmups = false,
                    warmupWeight = 0.25,
                    maxMuscleScoreInPeriod = 0.0,
                    totalCompletedSessions = 0,
                    totalContributingWorkingSets = 0,
                    muscles = emptyList()
                )
            )
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = prefs
        override suspend fun setWeightUnit(unit: WeightUnit) {
            prefs.value = prefs.value.copy(weightUnit = unit)
        }
        override suspend fun setThemeMode(themeMode: ThemeMode) {
            prefs.value = prefs.value.copy(themeMode = themeMode)
        }
        override suspend fun setIncludeWarmupsInExposure(include: Boolean) {
            prefs.value = prefs.value.copy(includeWarmupsInExposure = include)
        }
        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) {
            prefs.value = prefs.value.copy(heatmapScaleMode = mode)
        }
        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) {
            prefs.value = prefs.value.copy(userBodyweightKg = bodyweightKg)
        }
        override suspend fun replacePreferences(preferences: UserPreferences) {
            prefs.value = preferences
        }
    }

    private class FakeWorkoutRepository : WorkoutRepository {
        private val sessions = MutableStateFlow(
            listOf(
                completedSession("s-old", "2026-09-10", 1_000L, 70.0, 5),
                completedSession("s-1", "2026-11-25", 2_000L, 80.0, 5),
                completedSession("s-2", "2026-12-09", 3_000L, 90.0, 5)
            )
        )

        override fun observeActiveSession(): Flow<WorkoutSession?> = flowOf(null)
        override fun observeSession(sessionId: String): Flow<WorkoutSession?> = flowOf(null)
        override fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionSummary>> = flowOf(emptyList())
        override fun observeCompletedSessionDetailsInRange(
            startLocalDateIso: String,
            endLocalDateIso: String
        ): Flow<List<WorkoutSession>> = flowOf(emptyList())
        override fun observeAllCompletedSessionDetails(): Flow<List<WorkoutSession>> = sessions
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
        override suspend fun deleteWorkout(sessionId: String) = Result.success(Unit)
        override suspend fun duplicateCompletedWorkoutAsActive(sessionId: String): Result<WorkoutSession> =
            Result.failure(UnsupportedOperationException())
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

        private fun completedSession(
            id: String,
            dateIso: String,
            startedAt: Long,
            loadKg: Double,
            reps: Int
        ): WorkoutSession = WorkoutSession(
            id = id,
            name = "Upper",
            startedAtEpochMillis = startedAt,
            endedAtEpochMillis = startedAt + 3600_000L,
            localDateIso = dateIso,
            timezoneId = "UTC",
            status = WorkoutSessionStatus.COMPLETED,
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "$id-e1",
                    workoutSessionId = id,
                    exerciseId = "bench",
                    exerciseNameSnapshot = "Barbell Bench Press",
                    position = 0,
                    sets = listOf(
                        PerformedSet(
                            id = "$id-s1",
                            workoutExerciseEntryId = "$id-e1",
                            setNumber = 1,
                            setType = SetType.WORKING,
                            isCompleted = true,
                            segments = listOf(
                                SetSegment(
                                    id = "$id-seg1",
                                    performedSetId = "$id-s1",
                                    segmentIndex = 0,
                                    loadKg = loadKg,
                                    loadKind = LoadKind.EXTERNAL_LOAD,
                                    reps = reps
                                )
                            )
                        )
                    )
                )
            )
        )
    }
}
