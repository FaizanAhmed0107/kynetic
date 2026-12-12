package com.kernarix.kynetic.feature.home

import app.cash.turbine.test
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.LocalAppStateRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.LocalAppState
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun emitsSeededCatalogueStatusActiveSessionAndWeeklyStats() = runTest {
        val statusRepo = FakeCatalogueStatusRepository()
        val prefsRepo = FakeUserPreferencesRepository()
        val workoutRepo = FakeWorkoutRepository()
        val localStateRepo = FakeLocalAppStateRepository()
        val seeder = FakeCatalogueSeeder(statusRepo)
        val timeProvider = FakeTimeProvider()

        val viewModel = HomeViewModel(statusRepo, prefsRepo, workoutRepo, localStateRepo, seeder, timeProvider)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(true, initial.isLoading)

            advanceUntilIdle()
            val loaded = expectMostRecentItem()
            assertFalse(loaded.isLoading)
            assertEquals("2026-12-11", loaded.todayLocalDateIso)
            assertEquals("1.0.0-pilot", loaded.catalogueStatus?.catalogueVersion)
            assertEquals(26, loaded.catalogueStatus?.exerciseCount)
            assertEquals(WeightUnit.KG, loaded.preferences.weightUnit)
            assertEquals(2, loaded.weeklyTrainingDays)
            assertEquals(3, loaded.weeklyCompletedSets)
            assertEquals(1, loaded.recentSessions.size)
            assertNotNull(loaded.activeSessionSummary)
            assertEquals("Upper A", loaded.activeSessionSummary?.name)
            assertTrue(loaded.showOnboarding)
            assertTrue(loaded.showBackupReminder)

            viewModel.onCompleteOnboarding()
            advanceUntilIdle()
            val afterOnboarding = expectMostRecentItem()
            assertFalse(afterOnboarding.showOnboarding)
            assertTrue(afterOnboarding.showBackupReminder)

            viewModel.onDismissBackupReminder()
            advanceUntilIdle()
            val afterDismissReminder = expectMostRecentItem()
            assertFalse(afterDismissReminder.showBackupReminder)

            prefsRepo.setWeightUnit(WeightUnit.LB)
            advanceUntilIdle()
            val updated = expectMostRecentItem()
            assertEquals(WeightUnit.LB, updated.preferences.weightUnit)
        }
    }

    private class FakeLocalAppStateRepository : LocalAppStateRepository {
        private val flow = MutableStateFlow(LocalAppState())
        override val state: Flow<LocalAppState> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            flow.value = flow.value.copy(hasCompletedOnboarding = completed)
        }
        override suspend fun recordBackupExported(epochMillis: Long) {
            flow.value = flow.value.copy(
                lastBackupEpochMillis = epochMillis,
                backupReminderDismissedAtEpochMillis = null
            )
        }
        override suspend fun dismissBackupReminder(epochMillis: Long) {
            flow.value = flow.value.copy(backupReminderDismissedAtEpochMillis = epochMillis)
        }
    }

    private class FakeTimeProvider : TimeProvider {
        override fun nowEpochMillis(): Long = 1_797_000_000_000L
        override fun zoneId(): String = "UTC"
        override fun localDateIso(epochMillis: Long, zoneId: String): String = "2026-12-11"
    }

    private class FakeCatalogueStatusRepository : CatalogueStatusRepository {
        val status = MutableStateFlow<CatalogueStatus?>(null)
        override fun observeCatalogueStatus(): Flow<CatalogueStatus?> = status
        override suspend fun ensureSeedPlaceholder(version: String) = Unit
    }

    private class FakeCatalogueSeeder(
        private val statusRepo: FakeCatalogueStatusRepository
    ) : CatalogueSeeder {
        override suspend fun seedIfNeeded(): Result<CatalogueStatus> {
            val seeded = CatalogueStatus(
                catalogueVersion = "1.0.0-pilot",
                exerciseCount = 26,
                muscleCount = 44,
                lastSeededEpochMillis = 1234L
            )
            statusRepo.status.value = seeded
            return Result.success(seeded)
        }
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
        private val activeSession = MutableStateFlow<WorkoutSession?>(
            WorkoutSession(
                id = "active-1",
                name = "Upper A",
                startedAtEpochMillis = 1_000L,
                endedAtEpochMillis = null,
                localDateIso = "2026-12-11",
                timezoneId = "UTC",
                status = WorkoutSessionStatus.IN_PROGRESS
            )
        )
        private val completed = MutableStateFlow(
            listOf(
                WorkoutSessionSummary(
                    id = "done-1",
                    name = "Lower B",
                    startedAtEpochMillis = 500L,
                    endedAtEpochMillis = 900L,
                    localDateIso = "2026-12-10",
                    status = WorkoutSessionStatus.COMPLETED,
                    exerciseCount = 4,
                    completedSetCount = 3,
                    totalSegmentCount = 3,
                    externalVolumeKg = 1200.0
                )
            )
        )

        override fun observeActiveSession(): Flow<WorkoutSession?> = activeSession
        override fun observeSession(sessionId: String): Flow<WorkoutSession?> = flowOf(null)
        override fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionSummary>> = completed
        override fun observeCompletedSessionDetailsInRange(
            startLocalDateIso: String,
            endLocalDateIso: String
        ): Flow<List<WorkoutSession>> = flowOf(emptyList())
        override fun observeAllCompletedSessionDetails(): Flow<List<WorkoutSession>> = flowOf(emptyList())
        override fun observeRecentTrainingDates(sinceLocalDateIso: String): Flow<Set<String>> =
            flowOf(setOf("2026-12-10", "2026-12-08"))
        override fun observeLatestPerformanceForExercises(
            exerciseIds: List<String>
        ): Flow<Map<String, PreviousExercisePerformance>> = flowOf(emptyMap())

        override suspend fun startOrResumeWorkout(name: String?): Result<WorkoutSession> =
            Result.success(activeSession.value!!)
        override suspend fun updateSessionMetadata(sessionId: String, name: String?, notes: String) = Result.success(Unit)
        override suspend fun finishWorkout(sessionId: String): Result<WorkoutSession> = Result.success(activeSession.value!!)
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
    }
}
