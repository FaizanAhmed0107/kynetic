package com.kernarix.kynetic.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.DateRangeHelper
import com.kernarix.kynetic.core.domain.PersonalRecordCalculator
import com.kernarix.kynetic.core.domain.TrainingFrequencyCalculator
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.domain.WorkoutSummaryCalculator
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExercisePersonalRecords
import com.kernarix.kynetic.core.model.PeriodComparison
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistorySection {
    SESSIONS,
    TRENDS,
    EXPOSURE
}

data class HistorySessionItem(
    val session: WorkoutSession,
    val summary: WorkoutSessionSummary,
    val durationSeconds: Int?
)

data class HistoryDateGroup(
    val localDateIso: String,
    val sessions: List<HistorySessionItem>
)

data class HistoryUiState(
    val isLoading: Boolean = true,
    val selectedRange: AnalyticsDateRange,
    val selectedSection: HistorySection = HistorySection.SESSIONS,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val includeWarmupsInExposure: Boolean = false,
    val periodComparison: PeriodComparison? = null,
    val dateGroups: List<HistoryDateGroup> = emptyList(),
    val exerciseRecords: List<ExercisePersonalRecords> = emptyList(),
    val selectedExerciseRecord: ExercisePersonalRecords? = null,
    val exposureSummary: PeriodMuscleExposureSummary? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    analyticsRepository: AnalyticsRepository,
    userPreferencesRepository: UserPreferencesRepository,
    timeProvider: TimeProvider
) : ViewModel() {

    private val anchorDateIso: String = timeProvider.localDateIso(timeProvider.nowEpochMillis())
    private val selectedRangeState = MutableStateFlow(
        DateRangeHelper.forPreset(DateRangePreset.WEEK, anchorDateIso)
    )
    private val selectedSectionState = MutableStateFlow(HistorySection.SESSIONS)
    private val selectedExerciseIdState = MutableStateFlow<String?>(null)
    private val errorState = MutableStateFlow<String?>(null)

    private val exposureWithRangeFlow = selectedRangeState.flatMapLatest { range ->
        analyticsRepository.observeMuscleExposure(range).map { summary ->
            range to summary
        }
    }

    private val baseDataFlow = combine(
        workoutRepository.observeAllCompletedSessionDetails(),
        exposureWithRangeFlow,
        userPreferencesRepository.preferences
    ) { allSessions, (range, exposureSummary), prefs ->
        Triple(allSessions, range to exposureSummary, prefs)
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        baseDataFlow,
        selectedSectionState,
        selectedExerciseIdState,
        errorState
    ) { (allSessions, rangeExposure, prefs), section, selectedExerciseId, error ->
        val (range, exposureSummary) = rangeExposure
        val sessionsInPeriod = allSessions
            .filter { DateRangeHelper.contains(range, it.localDateIso) }
            .sortedByDescending { it.startedAtEpochMillis }

        val dateGroups = sessionsInPeriod
            .map { session ->
                val durationSec = session.endedAtEpochMillis?.let { ended ->
                    val diff = (ended - session.startedAtEpochMillis) / 1000L
                    if (diff > 0L && diff <= 24L * 3600L) diff.toInt() else null
                }
                HistorySessionItem(
                    session = session,
                    summary = WorkoutSummaryCalculator.summarize(session),
                    durationSeconds = durationSec
                )
            }
            .groupBy { it.session.localDateIso }
            .entries
            .sortedByDescending { it.key }
            .map { (dateIso, items) ->
                HistoryDateGroup(localDateIso = dateIso, sessions = items)
            }

        val periodComparison = TrainingFrequencyCalculator.comparePeriods(
            currentRange = range,
            allCompletedSessions = allSessions,
            includeWarmups = prefs.includeWarmupsInExposure
        )

        val exerciseRecords = PersonalRecordCalculator.computeAllExercises(allSessions)
        val activeExerciseRecord = selectedExerciseId?.let { id ->
            exerciseRecords.firstOrNull { it.exerciseId == id }
        } ?: exerciseRecords.firstOrNull()

        HistoryUiState(
            isLoading = false,
            selectedRange = range,
            selectedSection = section,
            weightUnit = prefs.weightUnit,
            includeWarmupsInExposure = prefs.includeWarmupsInExposure,
            periodComparison = periodComparison,
            dateGroups = dateGroups,
            exerciseRecords = exerciseRecords,
            selectedExerciseRecord = activeExerciseRecord,
            exposureSummary = exposureSummary,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(selectedRange = selectedRangeState.value)
    )

    fun onSelectPreset(preset: DateRangePreset) {
        selectedRangeState.value = DateRangeHelper.forPreset(preset, anchorDateIso)
    }

    fun onSelectCustomRange(startLocalDateIso: String, endLocalDateIso: String) {
        selectedRangeState.value = DateRangeHelper.normalizeCustomRange(
            startLocalDateIso = startLocalDateIso,
            endLocalDateIso = endLocalDateIso
        )
    }

    fun onSelectSection(section: HistorySection) {
        selectedSectionState.value = section
    }

    fun onSelectExerciseForTrend(exerciseId: String) {
        selectedExerciseIdState.value = exerciseId
    }

    fun onDeleteSession(sessionId: String) {
        viewModelScope.launch {
            workoutRepository.deleteWorkout(sessionId).onFailure { throwable ->
                errorState.value = throwable.message ?: "Unable to delete workout."
            }
        }
    }

    fun onDuplicateSession(sessionId: String, onDuplicated: () -> Unit) {
        viewModelScope.launch {
            workoutRepository.duplicateCompletedWorkoutAsActive(sessionId)
                .onSuccess { onDuplicated() }
                .onFailure { throwable ->
                    errorState.value = throwable.message ?: "Unable to duplicate workout."
                }
        }
    }

    fun onDismissError() {
        errorState.value = null
    }
}
