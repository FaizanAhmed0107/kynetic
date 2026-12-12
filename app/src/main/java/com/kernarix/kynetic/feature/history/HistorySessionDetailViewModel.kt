package com.kernarix.kynetic.feature.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.VolumeLoadCalculator
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.domain.WorkoutSummaryCalculator
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import com.kernarix.kynetic.navigation.KyneticRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistorySessionDetailUiState(
    val isLoading: Boolean = true,
    val session: WorkoutSession? = null,
    val summary: WorkoutSessionSummary? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val hasNonExternalSegments: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class HistorySessionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<KyneticRoute.HistorySessionDetail>()
    private val errorState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HistorySessionDetailUiState> = combine(
        workoutRepository.observeSession(route.sessionId),
        userPreferencesRepository.preferences,
        errorState
    ) { session, prefs, error ->
        HistorySessionDetailUiState(
            isLoading = false,
            session = session,
            summary = session?.let(WorkoutSummaryCalculator::summarize),
            weightUnit = prefs.weightUnit,
            hasNonExternalSegments = session?.let { VolumeLoadCalculator.hasNonExternalSegments(listOf(it)) } == true,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistorySessionDetailUiState()
    )

    fun onDuplicateSession(onDuplicated: () -> Unit) {
        viewModelScope.launch {
            workoutRepository.duplicateCompletedWorkoutAsActive(route.sessionId)
                .onSuccess { onDuplicated() }
                .onFailure { throwable ->
                    errorState.value = throwable.message ?: "Unable to duplicate workout."
                }
        }
    }

    fun onDeleteSession(onDeleted: () -> Unit) {
        viewModelScope.launch {
            workoutRepository.deleteWorkout(route.sessionId)
                .onSuccess { onDeleted() }
                .onFailure { throwable ->
                    errorState.value = throwable.message ?: "Unable to delete workout."
                }
        }
    }

    fun onDismissError() {
        errorState.value = null
    }
}
