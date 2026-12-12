package com.kernarix.kynetic.feature.customexercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kernarix.kynetic.core.domain.AnatomyRepository
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserExerciseOverride
import com.kernarix.kynetic.navigation.KyneticRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditableMappingItem(
    val muscle: Muscle,
    val contributionLevel: ContributionLevel,
    val confidence: ConfidenceLevel = ConfidenceLevel.MEDIUM,
    val rationale: String = ""
)

data class CustomExerciseEditorUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isOverrideMode: Boolean = false,
    val editingExerciseId: String? = null,
    val sourceExerciseId: String? = null,
    val hasActiveOverride: Boolean = false,
    val hasCustomMappings: Boolean = false,
    val name: String = "",
    val aliasesText: String = "",
    val description: String = "",
    val instructionsText: String = "",
    val formMistakesText: String = "",
    val safetyNotesText: String = "",
    val tagsText: String = "",
    val overrideNotes: String = "",
    val selectedEquipmentIds: Set<String> = emptySet(),
    val selectedMovementPatternIds: Set<String> = emptySet(),
    val selectedCategoryIds: Set<String> = emptySet(),
    val difficulty: ExerciseDifficulty? = null,
    val unilateralMode: UnilateralMode = UnilateralMode.EITHER,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val mappings: List<EditableMappingItem> = emptyList(),
    val availableMuscles: List<Muscle> = emptyList(),
    val filterOptions: ExerciseFilterOptions = ExerciseFilterOptions(),
    val showMusclePicker: Boolean = false,
    val muscleSearchQuery: String = "",
    val errorMessage: String? = null,
    val savedExerciseId: String? = null
)

@HiltViewModel
class CustomExerciseEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    private val anatomyRepository: AnatomyRepository
) : ViewModel() {

    private val route: KyneticRoute.CustomExerciseEditor = runCatching {
        savedStateHandle.toRoute<KyneticRoute.CustomExerciseEditor>()
    }.getOrElse {
        KyneticRoute.CustomExerciseEditor(
            exerciseId = savedStateHandle["exerciseId"],
            duplicateFromId = savedStateHandle["duplicateFromId"],
            isOverrideMode = savedStateHandle["isOverrideMode"] ?: false
        )
    }
    private val _uiState = MutableStateFlow(
        CustomExerciseEditorUiState(
            isOverrideMode = route.isOverrideMode,
            editingExerciseId = route.exerciseId,
            sourceExerciseId = route.duplicateFromId
        )
    )
    val uiState: StateFlow<CustomExerciseEditorUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val options = exerciseRepository.observeFilterOptions().first()
            val muscles = anatomyRepository.observeMuscles().first()
                .sortedBy { (it.commonName ?: it.name).lowercase() }

            val targetId = route.exerciseId ?: route.duplicateFromId
            val detail = targetId?.let { id ->
                exerciseRepository.observeExerciseDetail(id).first()
            }

            if (detail == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        availableMuscles = muscles,
                        filterOptions = options
                    )
                }
            } else {
                val isDuplicate = route.exerciseId == null && route.duplicateFromId != null
                val ex = detail.exercise
                val initialName = if (isDuplicate) "${ex.name} (Custom)" else ex.name
                val editableMappings = detail.baseContributions.map { contrib ->
                    EditableMappingItem(
                        muscle = contrib.muscle,
                        contributionLevel = contrib.mapping.contributionLevel,
                        confidence = contrib.mapping.confidence,
                        rationale = contrib.mapping.rationale
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOverrideMode = route.isOverrideMode && !ex.isCustom,
                        editingExerciseId = if (isDuplicate) null else ex.id,
                        sourceExerciseId = route.duplicateFromId,
                        hasActiveOverride = detail.override != null,
                        hasCustomMappings = detail.hasCustomMappings,
                        name = initialName,
                        aliasesText = ex.aliases.joinToString(", "),
                        description = ex.description,
                        instructionsText = ex.instructions.joinToString("\n"),
                        formMistakesText = ex.formMistakes.joinToString("\n"),
                        safetyNotesText = ex.safetyNotes.joinToString("\n"),
                        tagsText = detail.userTags.joinToString(", "),
                        overrideNotes = detail.override?.customNotes.orEmpty(),
                        selectedEquipmentIds = ex.equipmentIds.toSet(),
                        selectedMovementPatternIds = ex.movementPatternIds.toSet(),
                        selectedCategoryIds = ex.categoryIds.toSet(),
                        difficulty = ex.difficulty,
                        unilateralMode = ex.unilateralMode,
                        isBodyweight = ex.isBodyweight,
                        isTimed = ex.isTimed,
                        mappings = editableMappings,
                        availableMuscles = muscles,
                        filterOptions = options
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, errorMessage = null) }
    fun onAliasesChange(value: String) = _uiState.update { it.copy(aliasesText = value) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onInstructionsChange(value: String) = _uiState.update { it.copy(instructionsText = value) }
    fun onFormMistakesChange(value: String) = _uiState.update { it.copy(formMistakesText = value) }
    fun onSafetyNotesChange(value: String) = _uiState.update { it.copy(safetyNotesText = value) }
    fun onTagsChange(value: String) = _uiState.update { it.copy(tagsText = value) }
    fun onOverrideNotesChange(value: String) = _uiState.update { it.copy(overrideNotes = value) }

    fun onToggleEquipment(id: String) {
        _uiState.update { state ->
            val next = if (id in state.selectedEquipmentIds) {
                state.selectedEquipmentIds - id
            } else {
                state.selectedEquipmentIds + id
            }
            state.copy(selectedEquipmentIds = next)
        }
    }

    fun onToggleMovementPattern(id: String) {
        _uiState.update { state ->
            val next = if (id in state.selectedMovementPatternIds) {
                state.selectedMovementPatternIds - id
            } else {
                state.selectedMovementPatternIds + id
            }
            state.copy(selectedMovementPatternIds = next)
        }
    }

    fun onToggleCategory(id: String) {
        _uiState.update { state ->
            val next = if (id in state.selectedCategoryIds) {
                state.selectedCategoryIds - id
            } else {
                state.selectedCategoryIds + id
            }
            state.copy(selectedCategoryIds = next)
        }
    }

    fun onDifficultySelected(difficulty: ExerciseDifficulty?) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun onUnilateralModeSelected(mode: UnilateralMode) {
        _uiState.update { it.copy(unilateralMode = mode) }
    }

    fun onBodyweightChanged(isBodyweight: Boolean) {
        _uiState.update { it.copy(isBodyweight = isBodyweight) }
    }

    fun onTimedChanged(isTimed: Boolean) {
        _uiState.update { it.copy(isTimed = isTimed) }
    }

    fun onOpenMusclePicker() {
        _uiState.update { it.copy(showMusclePicker = true, muscleSearchQuery = "") }
    }

    fun onDismissMusclePicker() {
        _uiState.update { it.copy(showMusclePicker = false) }
    }

    fun onMuscleSearchChange(query: String) {
        _uiState.update { it.copy(muscleSearchQuery = query) }
    }

    fun onAddMuscleMapping(muscle: Muscle, level: ContributionLevel = ContributionLevel.PRIME_MOVER) {
        _uiState.update { state ->
            if (state.mappings.any { it.muscle.id == muscle.id }) {
                state.copy(showMusclePicker = false)
            } else {
                state.copy(
                    mappings = state.mappings + EditableMappingItem(
                        muscle = muscle,
                        contributionLevel = level,
                        confidence = ConfidenceLevel.MEDIUM,
                        rationale = ""
                    ),
                    showMusclePicker = false
                )
            }
        }
    }

    fun onMappingLevelChanged(muscleId: String, level: ContributionLevel) {
        _uiState.update { state ->
            state.copy(
                mappings = state.mappings.map {
                    if (it.muscle.id == muscleId) it.copy(contributionLevel = level) else it
                }
            )
        }
    }

    fun onMappingConfidenceChanged(muscleId: String, confidence: ConfidenceLevel) {
        _uiState.update { state ->
            state.copy(
                mappings = state.mappings.map {
                    if (it.muscle.id == muscleId) it.copy(confidence = confidence) else it
                }
            )
        }
    }

    fun onMappingRationaleChanged(muscleId: String, rationale: String) {
        _uiState.update { state ->
            state.copy(
                mappings = state.mappings.map {
                    if (it.muscle.id == muscleId) it.copy(rationale = rationale) else it
                }
            )
        }
    }

    fun onRemoveMuscleMapping(muscleId: String) {
        _uiState.update { state ->
            state.copy(mappings = state.mappings.filterNot { it.muscle.id == muscleId })
        }
    }

    fun onSave() {
        val state = _uiState.value
        val trimmedName = state.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Exercise name is required.") }
            return
        }

        val parsedAliases = state.aliasesText
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        val parsedInstructions = state.instructionsText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val parsedMistakes = state.formMistakesText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val parsedSafety = state.safetyNotesText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val parsedTags = state.tagsText
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val mappingDrafts = state.mappings.map { item ->
            CustomMuscleMappingDraft(
                muscleRegionId = item.muscle.id,
                variantId = null,
                contributionLevel = item.contributionLevel,
                role = roleForContribution(item.contributionLevel),
                confidence = item.confidence,
                rationale = item.rationale.trim()
            )
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            if (state.isOverrideMode && state.editingExerciseId != null) {
                val exId = state.editingExerciseId
                val overrideResult = exerciseRepository.saveBuiltInOverride(
                    exerciseId = exId,
                    override = UserExerciseOverride(
                        exerciseId = exId,
                        customName = trimmedName,
                        customAliases = parsedAliases,
                        customDescription = state.description.trim(),
                        customInstructions = parsedInstructions,
                        customNotes = state.overrideNotes.trim().takeIf { it.isNotEmpty() }
                    )
                )
                val mappingResult = exerciseRepository.saveCustomMappings(exId, mappingDrafts)
                val tagsResult = exerciseRepository.setExerciseTags(exId, parsedTags)

                val firstError = listOf(overrideResult, mappingResult, tagsResult)
                    .firstNotNullOfOrNull { it.exceptionOrNull() }
                if (firstError != null) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = firstError.message ?: "Failed saving override."
                        )
                    }
                } else {
                    _uiState.update { it.copy(isSaving = false, savedExerciseId = exId) }
                }
            } else {
                val draft = CustomExerciseDraft(
                    id = state.editingExerciseId,
                    name = trimmedName,
                    aliases = parsedAliases,
                    description = state.description.trim(),
                    instructions = parsedInstructions,
                    formMistakes = parsedMistakes,
                    safetyNotes = parsedSafety,
                    equipmentIds = state.selectedEquipmentIds.toList(),
                    movementPatternIds = state.selectedMovementPatternIds.toList(),
                    categoryIds = state.selectedCategoryIds.toList(),
                    difficulty = state.difficulty,
                    unilateralMode = state.unilateralMode,
                    isBodyweight = state.isBodyweight,
                    isTimed = state.isTimed,
                    mappings = mappingDrafts,
                    tags = parsedTags
                )

                val existingId = state.editingExerciseId
                if (existingId != null) {
                    exerciseRepository.updateCustomExercise(existingId, draft).fold(
                        onSuccess = {
                            _uiState.update { it.copy(isSaving = false, savedExerciseId = existingId) }
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    isSaving = false,
                                    errorMessage = err.message ?: "Unable to update exercise."
                                )
                            }
                        }
                    )
                } else {
                    exerciseRepository.createCustomExercise(draft).fold(
                        onSuccess = { newId ->
                            _uiState.update { it.copy(isSaving = false, savedExerciseId = newId) }
                        },
                        onFailure = { err ->
                            _uiState.update {
                                it.copy(
                                    isSaving = false,
                                    errorMessage = err.message ?: "Unable to create exercise."
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    fun onResetOverridesAndMappings() {
        val exId = _uiState.value.editingExerciseId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            exerciseRepository.clearBuiltInOverride(exId)
            exerciseRepository.clearCustomMappings(exId)
            _uiState.update { it.copy(isSaving = false, savedExerciseId = exId) }
        }
    }

    private fun roleForContribution(level: ContributionLevel): String = when (level) {
        ContributionLevel.PRIME_MOVER -> "prime_mover"
        ContributionLevel.STRONG_SYNERGIST -> "strong_synergist"
        ContributionLevel.MODERATE_CONTRIBUTOR -> "moderate_contributor"
        ContributionLevel.STABILIZER -> "stabilizer"
        ContributionLevel.NONE -> "none"
    }
}
