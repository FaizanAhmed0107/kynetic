package com.kernarix.kynetic.feature.exercisedetail

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.ErrorState
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.MuscleContributionBadge
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.MappingSource

@Composable
fun ExerciseDetailRoute(
    onEditExercise: (exerciseId: String, isOverrideMode: Boolean) -> Unit = { _, _ -> },
    onDuplicateExercise: (sourceExerciseId: String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ExerciseDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseDetailScreen(
        uiState = uiState,
        onSelectVariant = viewModel::onSelectVariant,
        onToggleFavorite = viewModel::onToggleFavorite,
        onNotesDraftChange = viewModel::onNotesDraftChange,
        onSaveNotes = viewModel::onSaveNotes,
        onEditOrOverrideClick = {
            val detail = uiState.detail ?: return@ExerciseDetailScreen
            onEditExercise(detail.exercise.id, !detail.exercise.isCustom)
        },
        onDuplicateAndCustomizeClick = {
            val detail = uiState.detail ?: return@ExerciseDetailScreen
            onDuplicateExercise(detail.exercise.id)
        },
        onResetOverrideClick = viewModel::onResetBuiltInOverrides,
        onToggleArchiveClick = viewModel::onToggleArchive,
        onNewTagInputChange = viewModel::onNewTagInputChange,
        onAddTag = viewModel::onAddTag,
        onRemoveTag = viewModel::onRemoveTag,
        onDismissActionMessage = viewModel::onDismissActionMessage,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(
    uiState: ExerciseDetailUiState,
    onSelectVariant: (String?) -> Unit,
    onToggleFavorite: () -> Unit,
    onNotesDraftChange: (String) -> Unit,
    onSaveNotes: () -> Unit,
    modifier: Modifier = Modifier,
    onEditOrOverrideClick: () -> Unit = {},
    onDuplicateAndCustomizeClick: () -> Unit = {},
    onResetOverrideClick: () -> Unit = {},
    onToggleArchiveClick: () -> Unit = {},
    onNewTagInputChange: (String) -> Unit = {},
    onAddTag: () -> Unit = {},
    onRemoveTag: (String) -> Unit = {},
    onDismissActionMessage: () -> Unit = {}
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

    val detail = uiState.detail
    if (detail == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            ErrorState(
                title = "Exercise not found",
                message = "This exercise record could not be loaded from the local catalogue."
            )
        }
        return
    }

    val exercise = detail.exercise

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        uiState.actionMessage?.let { message ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissActionMessage) {
                        Text("OK")
                    }
                }
            }
        }

        // Overview header card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (exercise.aliases.isNotEmpty()) {
                            Text(
                                text = "Also known as: ${exercise.aliases.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (detail.isFavorite) {
                                Icons.Filled.Bookmark
                            } else {
                                Icons.Outlined.BookmarkBorder
                            },
                            contentDescription = if (detail.isFavorite) {
                                "Remove from favorites"
                            } else {
                                "Add to favorites"
                            },
                            tint = if (detail.isFavorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                KyneticTheme.extended.secondaryText
                            }
                        )
                    }
                }

                if (exercise.description.isNotBlank()) {
                    Text(
                        text = exercise.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (exercise.isCustom) {
                        KyneticTagChip(label = "Custom exercise", emphasized = true)
                    }
                    if (exercise.hasOverride) {
                        KyneticTagChip(label = "User override active", emphasized = true)
                    }
                    if (detail.hasCustomMappings && !exercise.isCustom) {
                        KyneticTagChip(label = "Custom muscle mapping", emphasized = true)
                    }
                    if (exercise.isArchived) {
                        KyneticTagChip(label = "Archived")
                    }
                    detail.equipment.forEach { eq ->
                        KyneticTagChip(label = eq.name, emphasized = true)
                    }
                    detail.movementPatterns.forEach { pattern ->
                        KyneticTagChip(label = pattern.name)
                    }
                    detail.categories.forEach { category ->
                        KyneticTagChip(label = category.name)
                    }
                    exercise.difficulty?.let { diff ->
                        KyneticTagChip(
                            label = diff.name.lowercase().replaceFirstChar(Char::uppercase)
                        )
                    }
                    KyneticTagChip(
                        label = exercise.unilateralMode.name.lowercase().replaceFirstChar(Char::uppercase)
                    )
                    if (exercise.isBodyweight) {
                        KyneticTagChip(label = "Bodyweight")
                    }
                    if (exercise.isTimed) {
                        KyneticTagChip(label = "Timed")
                    }
                }

                detail.override?.customNotes?.takeIf { it.isNotBlank() }?.let { overrideNote ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp),
                        color = KyneticTheme.extended.elevatedSurface,
                        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                    ) {
                        Text(
                            text = "Override note: $overrideNote",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Custom / override management actions
        SectionHeader(title = "Catalogue customization")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onEditOrOverrideClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    if (exercise.isCustom) "Edit custom exercise"
                    else "Override / edit mappings"
                )
            }
            OutlinedButton(
                onClick = onDuplicateAndCustomizeClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Duplicate & customize")
            }
            if (!exercise.isCustom && (detail.override != null || detail.hasCustomMappings)) {
                OutlinedButton(
                    onClick = onResetOverrideClick,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset built-in overrides")
                }
            }
            if (exercise.isCustom) {
                OutlinedButton(
                    onClick = onToggleArchiveClick,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (exercise.isArchived) "Restore exercise" else "Archive exercise")
                }
            }
        }

        // Personal tags
        SectionHeader(title = "Personal tags")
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
                if (detail.userTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        detail.userTags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { onRemoveTag(tag) },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove tag $tag"
                                    )
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.newTagInput,
                        onValueChange = onNewTagInputChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Add tag (e.g. Push A, Hypertrophy)") }
                    )
                    OutlinedButton(
                        onClick = onAddTag,
                        enabled = uiState.newTagInput.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Add")
                    }
                }
            }
        }

        // Variants switcher
        if (detail.variants.isNotEmpty()) {
            SectionHeader(title = "Variants & stance / grip adjustments")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedVariantId == null,
                    onClick = { onSelectVariant(null) },
                    label = { Text("Standard (Base)") }
                )
                detail.variants.forEach { variant ->
                    FilterChip(
                        selected = uiState.selectedVariantId == variant.id,
                        onClick = { onSelectVariant(variant.id) },
                        label = { Text(variant.name) }
                    )
                }
            }

            uiState.selectedVariant?.let { selectedVariant ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = KyneticTheme.extended.elevatedSurface,
                    border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${selectedVariant.name} setup".uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = selectedVariant.setupNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Compact anatomy coverage & 3D availability disclosure
        SectionHeader(title = "Target muscles & anatomy coverage")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.activeContributions.size} mapped muscles",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${uiState.visibleIn3DCount}/${uiState.activeContributions.size} 3D mesh visible",
                        style = KyneticNumericTextStyles.metricSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (uiState.nonVisualizedMuscles.isNotEmpty()) {
                    val hiddenNames = uiState.nonVisualizedMuscles.joinToString(", ") {
                        it.muscle.commonName ?: it.muscle.name
                    }
                    Text(
                        text = "Not separately visualized on 3D mesh: $hiddenNames (shown in list below).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
                Text(
                    text = "Contribution tiers reflect qualitative anatomical involvement, not exact EMG activation percentages.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        }

        if (uiState.primeMovers.isNotEmpty()) {
            ContributionGroupSection(
                title = "Prime movers",
                contributions = uiState.primeMovers,
                sourcesById = detail.sourcesById
            )
        }
        if (uiState.strongAndModerateContributors.isNotEmpty()) {
            ContributionGroupSection(
                title = "Strong & moderate contributors",
                contributions = uiState.strongAndModerateContributors,
                sourcesById = detail.sourcesById
            )
        }
        if (uiState.stabilizers.isNotEmpty()) {
            ContributionGroupSection(
                title = "Stabilizers",
                contributions = uiState.stabilizers,
                sourcesById = detail.sourcesById
            )
        }

        // Execution instructions
        if (exercise.instructions.isNotEmpty()) {
            SectionHeader(title = "Execution instructions")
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
                    exercise.instructions.forEachIndexed { index, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = KyneticNumericTextStyles.metricSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Common form mistakes
        if (exercise.formMistakes.isNotEmpty()) {
            SectionHeader(title = "Common form mistakes")
            BulletCard(items = exercise.formMistakes)
        }

        // Safety notes
        if (exercise.safetyNotes.isNotEmpty()) {
            SectionHeader(title = "Safety notes")
            BulletCard(items = exercise.safetyNotes)
        }

        // Personal notes
        SectionHeader(title = "Personal notes")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Saved locally and preserved across built-in catalogue updates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                OutlinedTextField(
                    value = uiState.notesDraft,
                    onValueChange = onNotesDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    placeholder = { Text("Add seat settings, cue reminders, or grip width notes...") }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.hasUnsavedNotes) "Unsaved changes" else "Saved locally",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.hasUnsavedNotes) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            KyneticTheme.extended.secondaryText
                        }
                    )
                    Button(
                        onClick = onSaveNotes,
                        enabled = uiState.hasUnsavedNotes && !uiState.isSavingNotes
                    ) {
                        Text(text = if (uiState.isSavingNotes) "Saving..." else "Save note")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContributionGroupSection(
    title: String,
    contributions: List<ExerciseMuscleContribution>,
    sourcesById: Map<String, MappingSource>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = KyneticTheme.extended.secondaryText
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                contributions.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = KyneticTheme.extended.hairlineBorder
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.muscle.commonName ?: item.muscle.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (item.muscle.commonName != null && item.muscle.commonName != item.muscle.name) {
                                    Text(
                                        text = item.muscle.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KyneticTheme.extended.secondaryText
                                    )
                                }
                            }
                            MuscleContributionBadge(level = item.mapping.contributionLevel)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val confidenceLabel = when (item.mapping.confidence) {
                                ConfidenceLevel.HIGH -> "High confidence"
                                ConfidenceLevel.MEDIUM -> "Medium confidence"
                                ConfidenceLevel.LOW -> "Low confidence"
                            }
                            KyneticTagChip(label = confidenceLabel)
                            if (item.isVariantOverride) {
                                KyneticTagChip(label = "Variant override", emphasized = true)
                            }
                            if (!item.muscle.isVisibleIn3D) {
                                KyneticTagChip(label = "Not separately visualized in 3D")
                            }
                        }

                        if (item.mapping.rationale.isNotBlank()) {
                            Text(
                                text = item.mapping.rationale,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (item.mapping.conditions.isNotEmpty()) {
                            Text(
                                text = "Conditions: ${item.mapping.conditions.joinToString("; ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }

                        val sourceTitles = item.mapping.sourceIds.mapNotNull { sourcesById[it]?.title }
                        if (sourceTitles.isNotEmpty()) {
                            Text(
                                text = "Sources: ${sourceTitles.joinToString("; ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BulletCard(items: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
