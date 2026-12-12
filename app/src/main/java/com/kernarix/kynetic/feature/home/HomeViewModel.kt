package com.kernarix.kynetic.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.LocalAppStateRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.domain.WorkoutSummaryCalculator
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val todayLocalDateIso: String = "",
    val catalogueStatus: CatalogueStatus? = null,
    val preferences: UserPreferences = UserPreferences(),
    val activeSessionSummary: WorkoutSessionSummary? = null,
    val recentSessions: List<WorkoutSessionSummary> = emptyList(),
    val weeklyTrainingDays: Int = 0,
    val weeklyCompletedSets: Int = 0,
    val showOnboarding: Boolean = false,
    val showBackupReminder: Boolean = false,
    val lastBackupDateIso: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    catalogueStatusRepository: CatalogueStatusRepository,
    userPreferencesRepository: UserPreferencesRepository,
    workoutRepository: WorkoutRepository,
    private val localAppStateRepository: LocalAppStateRepository,
    private val catalogueSeeder: CatalogueSeeder,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val todayIso: String = timeProvider.localDateIso(timeProvider.nowEpochMillis())
    private val weekStartIso: String = LocalDate.parse(todayIso).minusDays(6).toString()

    private val trainingFeedFlow = combine(
        catalogueStatusRepository.observeCatalogueStatus(),
        userPreferencesRepository.preferences,
        workoutRepository.observeActiveSession(),
        workoutRepository.observeCompletedSessions(limit = 30),
        workoutRepository.observeRecentTrainingDates(weekStartIso)
    ) { status, prefs, activeSession, completedSessions, recentDates ->
        TrainingFeed(
            status = status,
            preferences = prefs,
            activeSessionSummary = activeSession?.let(WorkoutSummaryCalculator::summarize),
            completedSessions = completedSessions,
            recentDates = recentDates
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        trainingFeedFlow,
        localAppStateRepository.state
    ) { feed, localState ->
        val weeklySets = feed.completedSessions
            .filter { it.localDateIso >= weekStartIso }
            .sumOf { it.completedSetCount }
        val now = timeProvider.nowEpochMillis()
        val hasCompletedWorkouts = feed.completedSessions.isNotEmpty()
        val lastBackup = localState.lastBackupEpochMillis
        val dismissedAt = localState.backupReminderDismissedAtEpochMillis
        val needsBackup = lastBackup == null ||
            (now - lastBackup >= BACKUP_REMINDER_INTERVAL_MILLIS)
        val notRecentlyDismissed = dismissedAt == null ||
            (now - dismissedAt >= BACKUP_REMINDER_SNOOZE_MILLIS)

        HomeUiState(
            isLoading = false,
            todayLocalDateIso = todayIso,
            catalogueStatus = feed.status,
            preferences = feed.preferences,
            activeSessionSummary = feed.activeSessionSummary,
            recentSessions = feed.completedSessions.take(5),
            weeklyTrainingDays = feed.recentDates.size,
            weeklyCompletedSets = weeklySets,
            showOnboarding = !localState.hasCompletedOnboarding,
            showBackupReminder = hasCompletedWorkouts && needsBackup && notRecentlyDismissed,
            lastBackupDateIso = localState.lastBackupEpochMillis?.let { ts ->
                timeProvider.localDateIso(ts)
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(todayLocalDateIso = todayIso)
    )

    init {
        viewModelScope.launch {
            catalogueSeeder.seedIfNeeded()
        }
    }

    fun onCompleteOnboarding() {
        viewModelScope.launch {
            localAppStateRepository.setOnboardingCompleted(true)
        }
    }

    fun onDismissBackupReminder() {
        viewModelScope.launch {
            localAppStateRepository.dismissBackupReminder(timeProvider.nowEpochMillis())
        }
    }

    private data class TrainingFeed(
        val status: CatalogueStatus?,
        val preferences: UserPreferences,
        val activeSessionSummary: WorkoutSessionSummary?,
        val completedSessions: List<WorkoutSessionSummary>,
        val recentDates: Set<String>
    )

    private companion object {
        const val BACKUP_REMINDER_INTERVAL_MILLIS = 14L * 86_400_000L
        const val BACKUP_REMINDER_SNOOZE_MILLIS = 7L * 86_400_000L
    }
}
