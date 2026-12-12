package com.kernarix.kynetic.feature.customexercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.MuscleContributionBadge
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.UnilateralMode

@Composable
fun CustomExerciseEditorRoute(
    onSaved: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomExerciseEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.savedExerciseId) {
        val savedId = uiState.savedExerciseId
        if (savedId != null) {
            onSaved(savedId)
        }
    }

    CustomExerciseEditorScreen(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onAliasesChange = viewModel::onAliasesChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onInstructionsChange = viewModel::onInstructionsChange,
        onFormMistakesChange = viewModel::onFormMistakesChange,
        onSafetyNotesChange = viewModel::onSafetyNotesChange,
        onTagsChange = viewModel::onTagsChange,
        onOverrideNotesChange = viewModel::onOverrideNotesChange,
        onToggleEquipment = viewModel::onToggleEquipment,
        onToggleMovementPattern = viewModel::onToggleMovementPattern,
        onToggleCategory = viewModel::onToggleCategory,
        onDifficultySelected = viewModel::onDifficultySelected,
        onUnilateralModeSelected = viewModel::onUnilateralModeSelected,
        onBodyweightChanged = viewModel::onBodyweightChanged,
        onTimedChanged = viewModel::onTimedChanged,
        onOpenMusclePicker = viewModel::onOpenMusclePicker,
        onDismissMusclePicker = viewModel::onDismissMusclePicker,
        onMuscleSearchChange = viewModel::onMuscleSearchChange,
        onAddMuscleMapping = viewModel::onAddMuscleMapping,
        onMappingLevelChanged = viewModel::onMappingLevelChanged,
        onMappingConfidenceChanged = viewModel::onMappingConfidenceChanged,
        onMappingRationaleChanged = viewModel::onMappingRationaleChanged,
        onRemoveMuscleMapping = viewModel::onRemoveMuscleMapping,
        onSave = viewModel::onSave,
        onResetOverridesAndMappings = viewModel::onResetOverridesAndMappings,
        onCancel = onCancel,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseEditorScreen(
    uiState: CustomExerciseEditorUiState,
    onNameChange: (String) -> Unit,
    onAliasesChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onInstructionsChange: (String) -> Unit,
    onFormMistakesChange: (String) -> Unit,
    onSafetyNotesChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onOverrideNotesChange: (String) -> Unit,
    onToggleEquipment: (String) -> Unit,
    onToggleMovementPattern: (String) -> Unit,
    onToggleCategory: (String) -> Unit,
    onDifficultySelected: (ExerciseDifficulty?) -> Unit,
    onUnilateralModeSelected: (UnilateralMode) -> Unit,
    onBodyweightChanged: (Boolean) -> Unit,
    onTimedChanged: (Boolean) -> Unit,
    onOpenMusclePicker: () -> Unit,
    onDismissMusclePicker: () -> Unit,
    onMuscleSearchChange: (String) -> Unit,
    onAddMuscleMapping: (Muscle, ContributionLevel) -> Unit,
    onMappingLevelChanged: (String, ContributionLevel) -> Unit,
    onMappingConfidenceChanged: (String, ConfidenceLevel) -> Unit,
    onMappingRationaleChanged: (String, String) -> Unit,
    onRemoveMuscleMapping: (String) -> Unit,
    onSave: () -> Unit,
    onResetOverridesAndMappings: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.isOverrideMode) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Non-destructive built-in override: bundled catalogue assets stay untouched and your overrides & custom mappings are preserved across updates and backups.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        uiState.errorMessage?.let { error ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        SectionHeader(title = "Identity & instructions")
        OutlinedTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Exercise name *") }
        )
        OutlinedTextField(
            value = uiState.aliasesText,
            onValueChange = onAliasesChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Aliases (comma-separated)") }
        )
        OutlinedTextField(
            value = uiState.tagsText,
            onValueChange = onTagsChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Personal tags (comma-separated, e.g. Push A, Rehab)") }
        )
        OutlinedTextField(
            value = uiState.description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            label = { Text("Description") }
        )
        OutlinedTextField(
            value = uiState.instructionsText,
            onValueChange = onInstructionsChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            label = { Text("Execution steps (one per line)") }
        )

        if (uiState.isOverrideMode) {
            OutlinedTextField(
                value = uiState.overrideNotes,
                onValueChange = onOverrideNotesChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("Override / coaching notes") }
            )
        } else {
            OutlinedTextField(
                value = uiState.formMistakesText,
                onValueChange = onFormMistakesChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("Common form mistakes (one per line)") }
            )
            OutlinedTextField(
                value = uiState.safetyNotesText,
                onValueChange = onSafetyNotesChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                label = { Text("Safety notes (one per line)") }
            )

            SectionHeader(title = "Equipment & classification")
            if (uiState.filterOptions.equipment.isNotEmpty()) {
                Text(
                    text = "EQUIPMENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.filterOptions.equipment.forEach { eq ->
                        FilterChip(
                            selected = eq.id in uiState.selectedEquipmentIds,
                            onClick = { onToggleEquipment(eq.id) },
                            label = { Text(eq.name) }
                        )
                    }
                }
            }

            if (uiState.filterOptions.movementPatterns.isNotEmpty()) {
                Text(
                    text = "MOVEMENT PATTERN",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.filterOptions.movementPatterns.forEach { pattern ->
                        FilterChip(
                            selected = pattern.id in uiState.selectedMovementPatternIds,
                            onClick = { onToggleMovementPattern(pattern.id) },
                            label = { Text(pattern.name) }
                        )
                    }
                }
            }

            if (uiState.filterOptions.categories.isNotEmpty()) {
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.filterOptions.categories.forEach { cat ->
                        FilterChip(
                            selected = cat.id in uiState.selectedCategoryIds,
                            onClick = { onToggleCategory(cat.id) },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            Text(
                text = "DIFFICULTY",
                style = MaterialTheme.typography.labelSmall,
                color = KyneticTheme.extended.secondaryText
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = uiState.difficulty == null,
                    onClick = { onDifficultySelected(null) },
                    label = { Text("Unspecified") }
                )
                ExerciseDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = uiState.difficulty == diff,
                        onClick = { onDifficultySelected(diff) },
                        label = { Text(diff.name.lowercase().replaceFirstChar(Char::uppercase)) }
                    )
                }
            }

            Text(
                text = "EXECUTION MODE",
                style = MaterialTheme.typography.labelSmall,
                color = KyneticTheme.extended.secondaryText
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UnilateralMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.unilateralMode == mode,
                        onClick = { onUnilateralModeSelected(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar(Char::uppercase)) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bodyweight exercise", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = uiState.isBodyweight, onCheckedChange = onBodyweightChanged)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Timed / duration-based exercise", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = uiState.isTimed, onCheckedChange = onTimedChanged)
            }
        }

        SectionHeader(
            title = "Muscle contribution mappings (${uiState.mappings.size})",
            trailing = {
                TextButton(onClick = onOpenMusclePicker) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text("Add muscle")
                }
            }
        )

        if (uiState.mappings.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No target muscles mapped yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText
                    )
                    OutlinedButton(
                        onClick = onOpenMusclePicker,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Add target muscle")
                    }
                }
            }
        } else {
            uiState.mappings.forEach { item ->
                MappingEditorCard(
                    item = item,
                    onLevelChanged = { level -> onMappingLevelChanged(item.muscle.id, level) },
                    onConfidenceChanged = { conf -> onMappingConfidenceChanged(item.muscle.id, conf) },
                    onRationaleChanged = { text -> onMappingRationaleChanged(item.muscle.id, text) },
                    onRemove = { onRemoveMuscleMapping(item.muscle.id) }
                )
            }
        }

        if (uiState.isOverrideMode && (uiState.hasActiveOverride || uiState.hasCustomMappings)) {
            OutlinedButton(
                onClick = onResetOverridesAndMappings,
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Reset built-in overrides & custom mappings")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onSave,
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = when {
                        uiState.isSaving -> "Saving..."
                        uiState.isOverrideMode -> "Save override"
                        uiState.editingExerciseId != null -> "Save changes"
                        else -> "Create exercise"
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (uiState.showMusclePicker) {
        val existingIds = uiState.mappings.map { it.muscle.id }.toSet()
        val query = uiState.muscleSearchQuery.trim().lowercase()
        val candidates = uiState.availableMuscles.filter { muscle ->
            muscle.id !in existingIds && (
                query.isEmpty() ||
                    muscle.name.lowercase().contains(query) ||
                    (muscle.commonName?.lowercase()?.contains(query) == true)
                )
        }

        AlertDialog(
            onDismissRequest = onDismissMusclePicker,
            title = { Text("Add target muscle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.muscleSearchQuery,
                        onValueChange = onMuscleSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search muscle...") }
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                    ) {
                        items(candidates, key = { it.id }) { muscle ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddMuscleMapping(muscle, ContributionLevel.PRIME_MOVER)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = muscle.commonName ?: muscle.name,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (muscle.commonName != null && muscle.commonName != muscle.name) {
                                    Text(
                                        text = muscle.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KyneticTheme.extended.secondaryText
                                    )
                                }
                            }
                            HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismissMusclePicker) {
                    Text("Close")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MappingEditorCard(
    item: EditableMappingItem,
    onLevelChanged: (ContributionLevel) -> Unit,
    onConfidenceChanged: (ConfidenceLevel) -> Unit,
    onRationaleChanged: (String) -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.muscle.commonName ?: item.muscle.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    MuscleContributionBadge(level = item.contributionLevel)
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove ${item.muscle.commonName ?: item.muscle.name}"
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ContributionLevel.PRIME_MOVER to "Prime (4)",
                    ContributionLevel.STRONG_SYNERGIST to "Synergist (3)",
                    ContributionLevel.MODERATE_CONTRIBUTOR to "Moderate (2)",
                    ContributionLevel.STABILIZER to "Stabilizer (1)"
                ).forEach { (level, label) ->
                    FilterChip(
                        selected = item.contributionLevel == level,
                        onClick = { onLevelChanged(level) },
                        label = { Text(label) }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ConfidenceLevel.entries.forEach { conf ->
                    FilterChip(
                        selected = item.confidence == conf,
                        onClick = { onConfidenceChanged(conf) },
                        label = { Text("Conf: ${conf.name.lowercase()}") }
                    )
                }
            }

            OutlinedTextField(
                value = item.rationale,
                onValueChange = onRationaleChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Rationale (optional)") }
            )
        }
    }
}
