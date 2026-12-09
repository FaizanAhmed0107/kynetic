package com.kernarix.kynetic.feature.exercisedetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.ExerciseVariant
import com.kernarix.kynetic.navigation.KyneticRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,
    val detail: ExerciseDetail? = null,
    val selectedVariantId: String? = null,
    val selectedVariant: ExerciseVariant? = null,
    val activeContributions: List<ExerciseMuscleContribution> = emptyList(),
    val primeMovers: List<ExerciseMuscleContribution> = emptyList(),
    val strongAndModerateContributors: List<ExerciseMuscleContribution> = emptyList(),
    val stabilizers: List<ExerciseMuscleContribution> = emptyList(),
    val notesDraft: String = "",
    val hasUnsavedNotes: Boolean = false,
    val isSavingNotes: Boolean = false
) {
    val visibleIn3DCount: Int
        get() = activeContributions.count { it.muscle.isVisibleIn3D }

    val nonVisualizedMuscles: List<ExerciseMuscleContribution>
        get() = activeContributions.filter { !it.muscle.isVisibleIn3D }
}

@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<KyneticRoute.ExerciseDetail>()
    private val selectedVariantId = MutableStateFlow<String?>(null)
    private val notesDraft = MutableStateFlow<String?>(null)
    private val isSavingNotes = MutableStateFlow(false)

    val uiState: StateFlow<ExerciseDetailUiState> = combine(
        exerciseRepository.observeExerciseDetail(route.exerciseId),
        selectedVariantId,
        notesDraft,
        isSavingNotes
    ) { detail, variantId, draft, saving ->
        if (detail == null) {
            ExerciseDetailUiState(isLoading = false, detail = null)
        } else {
            val activeVariant = variantId?.let { id ->
                detail.variants.firstOrNull { it.id == id }
            }
            val contributions = if (activeVariant != null) {
                detail.variantContributions[activeVariant.id].orEmpty()
            } else {
                detail.baseContributions
            }
            val currentDraft = draft ?: detail.userNotes

            ExerciseDetailUiState(
                isLoading = false,
                detail = detail,
                selectedVariantId = activeVariant?.id,
                selectedVariant = activeVariant,
                activeContributions = contributions,
                primeMovers = contributions.filter {
                    it.mapping.contributionLevel == ContributionLevel.PRIME_MOVER
                },
                strongAndModerateContributors = contributions.filter {
                    it.mapping.contributionLevel == ContributionLevel.STRONG_SYNERGIST ||
                        it.mapping.contributionLevel == ContributionLevel.MODERATE_CONTRIBUTOR
                },
                stabilizers = contributions.filter {
                    it.mapping.contributionLevel == ContributionLevel.STABILIZER
                },
                notesDraft = currentDraft,
                hasUnsavedNotes = currentDraft != detail.userNotes,
                isSavingNotes = saving
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExerciseDetailUiState()
    )

    fun onSelectVariant(variantId: String?) {
        selectedVariantId.value = variantId
    }

    fun onToggleFavorite() {
        viewModelScope.launch {
            exerciseRepository.toggleFavorite(route.exerciseId)
        }
    }

    fun onNotesDraftChange(text: String) {
        notesDraft.value = text
    }

    fun onSaveNotes() {
        val currentState = uiState.value
        if (currentState.detail == null || !currentState.hasUnsavedNotes) return
        viewModelScope.launch {
            isSavingNotes.value = true
            exerciseRepository.updateUserNotes(route.exerciseId, currentState.notesDraft.trimEnd())
            notesDraft.value = null
            isSavingNotes.value = false
        }
    }
}
