package com.kernarix.kynetic.feature.performance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.PerformanceAnalyticsCalculator
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.model.ExerciseImprovementSummary
import com.kernarix.kynetic.core.model.ExerciseProgressMetric
import com.kernarix.kynetic.core.model.PerformanceReport
import com.kernarix.kynetic.core.model.PerformanceTimeframe
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.TrainingTrendMetric
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PerformanceUiState(
    val isLoading: Boolean = true,
    val selectedTimeframe: PerformanceTimeframe = PerformanceTimeframe.THIRTY_DAYS,
    val selectedTrainingMetric: TrainingTrendMetric = TrainingTrendMetric.VOLUME,
    val selectedExercise: ExerciseImprovementSummary? = null,
    val selectedExerciseMetric: ExerciseProgressMetric = ExerciseProgressMetric.ESTIMATED_ONE_RM,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val report: PerformanceReport? = null
)

private data class ScopedPerformanceInputs(
    val timeframe: PerformanceTimeframe,
    val allSessions: List<WorkoutSession>,
    val currentExposure: PeriodMuscleExposureSummary,
    val previousExposure: PeriodMuscleExposureSummary?
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PerformanceViewModel @Inject constructor(
    workoutRepository: WorkoutRepository,
    analyticsRepository: AnalyticsRepository,
    userPreferencesRepository: UserPreferencesRepository,
    timeProvider: TimeProvider
) : ViewModel() {

    private val anchorDateIso: String = timeProvider.localDateIso(timeProvider.nowEpochMillis())
    private val selectedTimeframeState = MutableStateFlow(PerformanceTimeframe.THIRTY_DAYS)
    private val selectedTrainingMetricState = MutableStateFlow(TrainingTrendMetric.VOLUME)
    private val selectedExerciseIdState = MutableStateFlow<String?>(null)
    private val selectedExerciseMetricState = MutableStateFlow<ExerciseProgressMetric?>(null)

    private val scopedInputsFlow = combine(
        selectedTimeframeState,
        workoutRepository.observeAllCompletedSessionDetails()
    ) { timeframe, allSessions ->
        timeframe to allSessions
    }.flatMapLatest { (timeframe, allSessions) ->
        val (currentRange, previousRange) = PerformanceAnalyticsCalculator.rangesForTimeframe(
            timeframe = timeframe,
            anchorLocalDateIso = anchorDateIso,
            allCompletedSessions = allSessions
        )
        val currentExposureFlow = analyticsRepository.observeMuscleExposure(currentRange)
        val previousExposureFlow = if (previousRange != null) {
            analyticsRepository.observeMuscleExposure(previousRange)
        } else {
            flowOf(null)
        }
        combine(currentExposureFlow, previousExposureFlow) { currentExposure, previousExposure ->
            ScopedPerformanceInputs(
                timeframe = timeframe,
                allSessions = allSessions,
                currentExposure = currentExposure,
                previousExposure = previousExposure
            )
        }
    }

    val uiState: StateFlow<PerformanceUiState> = combine(
        scopedInputsFlow,
        userPreferencesRepository.preferences,
        selectedTrainingMetricState,
        selectedExerciseIdState,
        selectedExerciseMetricState
    ) { inputs, prefs, trainingMetric, selectedExerciseId, requestedExerciseMetric ->
        val report = PerformanceAnalyticsCalculator.buildReport(
            timeframe = inputs.timeframe,
            anchorLocalDateIso = anchorDateIso,
            allSessions = inputs.allSessions,
            includeWarmups = prefs.includeWarmupsInExposure,
            currentExposure = inputs.currentExposure,
            previousExposure = inputs.previousExposure
        )

        val selectedExercise = selectedExerciseId?.let { id ->
            report.exerciseImprovements.firstOrNull { it.exerciseId == id }
        } ?: report.exerciseImprovements.firstOrNull()

        val resolvedExerciseMetric = resolveExerciseMetric(
            exercise = selectedExercise,
            requested = requestedExerciseMetric
        )

        PerformanceUiState(
            isLoading = false,
            selectedTimeframe = inputs.timeframe,
            selectedTrainingMetric = trainingMetric,
            selectedExercise = selectedExercise,
            selectedExerciseMetric = resolvedExerciseMetric,
            weightUnit = prefs.weightUnit,
            report = report
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PerformanceUiState()
    )

    fun onSelectTimeframe(timeframe: PerformanceTimeframe) {
        selectedTimeframeState.value = timeframe
    }

    fun onSelectTrainingMetric(metric: TrainingTrendMetric) {
        selectedTrainingMetricState.value = metric
    }

    fun onSelectExercise(exerciseId: String) {
        selectedExerciseIdState.value = exerciseId
    }

    fun onSelectExerciseMetric(metric: ExerciseProgressMetric) {
        selectedExerciseMetricState.value = metric
    }

    private fun resolveExerciseMetric(
        exercise: ExerciseImprovementSummary?,
        requested: ExerciseProgressMetric?
    ): ExerciseProgressMetric {
        if (exercise == null) return requested ?: ExerciseProgressMetric.ESTIMATED_ONE_RM
        if (requested != null && hasMetricData(exercise, requested)) {
            return requested
        }
        return exercise.primaryMetric
    }

    private fun hasMetricData(
        exercise: ExerciseImprovementSummary,
        metric: ExerciseProgressMetric
    ): Boolean = when (metric) {
        ExerciseProgressMetric.ESTIMATED_ONE_RM -> exercise.estimatedOneRmProgress.latestValue != null
        ExerciseProgressMetric.MAX_LOAD -> exercise.maxLoadProgress.latestValue != null
        ExerciseProgressMetric.SESSION_VOLUME -> exercise.volumeProgress.latestValue != null
        ExerciseProgressMetric.TOTAL_REPS -> exercise.repsProgress.latestValue != null
    }
}
