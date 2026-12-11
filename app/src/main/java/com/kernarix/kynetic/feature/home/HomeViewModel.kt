package com.kernarix.kynetic.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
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
    val weeklyCompletedSets: Int = 0
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    catalogueStatusRepository: CatalogueStatusRepository,
    userPreferencesRepository: UserPreferencesRepository,
    workoutRepository: WorkoutRepository,
    private val catalogueSeeder: CatalogueSeeder,
    timeProvider: TimeProvider
) : ViewModel() {

    private val todayIso: String = timeProvider.localDateIso(timeProvider.nowEpochMillis())
    private val weekStartIso: String = LocalDate.parse(todayIso).minusDays(6).toString()

    val uiState: StateFlow<HomeUiState> = combine(
        catalogueStatusRepository.observeCatalogueStatus(),
        userPreferencesRepository.preferences,
        workoutRepository.observeActiveSession(),
        workoutRepository.observeCompletedSessions(limit = 30),
        workoutRepository.observeRecentTrainingDates(weekStartIso)
    ) { status, prefs, activeSession, completedSessions, recentDates ->
        val weeklySets = completedSessions
            .filter { it.localDateIso >= weekStartIso }
            .sumOf { it.completedSetCount }
        HomeUiState(
            isLoading = false,
            todayLocalDateIso = todayIso,
            catalogueStatus = status,
            preferences = prefs,
            activeSessionSummary = activeSession?.let(WorkoutSummaryCalculator::summarize),
            recentSessions = completedSessions.take(5),
            weeklyTrainingDays = recentDates.size,
            weeklyCompletedSets = weeklySets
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
}
