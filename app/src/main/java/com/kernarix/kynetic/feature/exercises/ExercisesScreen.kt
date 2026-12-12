package com.kernarix.kynetic.feature.exercises

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.ErrorState
import com.kernarix.kynetic.core.designsystem.component.ExerciseSummaryCard
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.ExerciseSortOrder

@Composable
fun ExercisesRoute(
    onExerciseClick: (String) -> Unit,
    onCreateExerciseClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ExercisesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExercisesScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onMuscleGroupSelected = viewModel::onMuscleGroupSelected,
        onEquipmentSelected = viewModel::onEquipmentSelected,
        onMovementPatternSelected = viewModel::onMovementPatternSelected,
        onToggleFavoritesOnly = viewModel::onToggleFavoritesOnly,
        onSortOrderSelected = viewModel::onSortOrderSelected,
        onClearFilters = viewModel::onClearFilters,
        onToggleFavorite = viewModel::onToggleFavorite,
        onRetrySeed = viewModel::onRetrySeed,
        onExerciseClick = onExerciseClick,
        onCreateExerciseClick = onCreateExerciseClick,
        onToggleCustomOnly = viewModel::onToggleCustomOnly,
        onToggleIncludeArchived = viewModel::onToggleIncludeArchived,
        onTagSelected = viewModel::onTagSelected,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExercisesScreen(
    uiState: ExercisesUiState,
    onQueryChange: (String) -> Unit,
    onMuscleGroupSelected: (String?) -> Unit,
    onEquipmentSelected: (String?) -> Unit,
    onMovementPatternSelected: (String?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onSortOrderSelected: (ExerciseSortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRetrySeed: () -> Unit,
    onExerciseClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onCreateExerciseClick: () -> Unit = {},
    onToggleCustomOnly: () -> Unit = {},
    onToggleIncludeArchived: () -> Unit = {},
    onTagSelected: (String?) -> Unit = {}
) {
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf(uiState.query.query) }
    val clearAllFilters = {
        searchText = ""
        onClearFilters()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = searchText,
            onValueChange = { updated ->
                searchText = updated
                onQueryChange(updated)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search name, alias, tag, muscle, equipment...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (searchText.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            searchText = ""
                            onQueryChange("")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search query"
                        )
                    }
                }
            }
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                AssistChip(
                    onClick = onCreateExerciseClick,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null
                        )
                    },
                    label = { Text("New exercise") }
                )
            }
            item {
                FilterChip(
                    selected = filtersExpanded || uiState.activeFilterCount > 0,
                    onClick = { filtersExpanded = !filtersExpanded },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.FilterList,
                            contentDescription = null
                        )
                    },
                    label = {
                        val suffix = if (uiState.activeFilterCount > 0) " (${uiState.activeFilterCount})" else ""
                        Text("Filters$suffix")
                    }
                )
            }
            item {
                FilterChip(
                    selected = uiState.query.favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null
                        )
                    },
                    label = { Text("Favorites") }
                )
            }
            item {
                FilterChip(
                    selected = uiState.query.customOnly,
                    onClick = onToggleCustomOnly,
                    label = { Text("Custom") }
                )
            }
            item {
                FilterChip(
                    selected = uiState.query.sortOrder == ExerciseSortOrder.ALPHABETICAL,
                    onClick = { onSortOrderSelected(ExerciseSortOrder.ALPHABETICAL) },
                    label = { Text("A–Z") }
                )
            }
            item {
                FilterChip(
                    selected = uiState.query.sortOrder == ExerciseSortOrder.RECENTLY_USED,
                    onClick = { onSortOrderSelected(ExerciseSortOrder.RECENTLY_USED) },
                    label = { Text("Recently used") }
                )
            }
            if (uiState.activeFilterCount > 0 || searchText.isNotEmpty()) {
                item {
                    TextButton(onClick = clearAllFilters) {
                        Text("Clear")
                    }
                }
            }
        }

        AnimatedVisibility(visible = filtersExpanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CATALOGUE SCOPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = uiState.query.customOnly,
                            onClick = onToggleCustomOnly,
                            label = { Text("Custom only") }
                        )
                        FilterChip(
                            selected = uiState.query.includeArchivedCustom,
                            onClick = onToggleIncludeArchived,
                            label = { Text("Show archived") }
                        )
                    }

                    if (uiState.filterOptions.userTags.isNotEmpty()) {
                        Text(
                            text = "PERSONAL TAGS",
                            style = MaterialTheme.typography.labelSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.filterOptions.userTags.forEach { tag ->
                                FilterChip(
                                    selected = uiState.query.tag.equals(tag, ignoreCase = true),
                                    onClick = { onTagSelected(tag) },
                                    label = { Text("#$tag") }
                                )
                            }
                        }
                    }

                    if (uiState.filterOptions.muscleGroups.isNotEmpty()) {
                        Text(
                            text = "MUSCLE GROUP",
                            style = MaterialTheme.typography.labelSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.filterOptions.muscleGroups.forEach { group ->
                                FilterChip(
                                    selected = uiState.query.muscleGroupId == group.id,
                                    onClick = { onMuscleGroupSelected(group.id) },
                                    label = { Text(group.name) }
                                )
                            }
                        }
                    }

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
                                    selected = uiState.query.equipmentId == eq.id,
                                    onClick = { onEquipmentSelected(eq.id) },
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
                                    selected = uiState.query.movementPatternId == pattern.id,
                                    onClick = { onMovementPatternSelected(pattern.id) },
                                    label = { Text(pattern.name) }
                                )
                            }
                        }
                    }
                }
            }
        }

        val error = uiState.errorMessage
        if (error != null) {
            ErrorState(
                title = "Catalogue load failed",
                message = error,
                onRetry = onRetrySeed
            )
        } else if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            SectionHeader(
                title = "${uiState.exercises.size} exercises",
                trailing = if (uiState.query.sortOrder == ExerciseSortOrder.RECENTLY_USED) {
                    {
                        Text(
                            text = "RECENT FIRST",
                            style = MaterialTheme.typography.labelSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                } else {
                    null
                }
            )

            if (uiState.exercises.isEmpty()) {
                EmptyState(
                    title = "No matching exercises",
                    description = "Try clearing one or more filters or creating a custom exercise.",
                    actionLabel = "Clear filters",
                    onActionClick = clearAllFilters
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = uiState.exercises,
                        key = { it.exercise.id }
                    ) { item ->
                        ExerciseSummaryCard(
                            name = item.exercise.name,
                            aliases = item.exercise.aliases,
                            primeMoverLabels = item.primeMoverLabels,
                            secondaryContributorCount = item.secondaryContributorCount,
                            equipmentNames = item.equipmentNames,
                            movementPatternNames = item.movementPatternNames,
                            isFavorite = item.isFavorite,
                            onFavoriteClick = { onToggleFavorite(item.exercise.id) },
                            onClick = { onExerciseClick(item.exercise.id) },
                            isCustom = item.exercise.isCustom,
                            hasOverride = item.exercise.hasOverride,
                            isArchived = item.exercise.isArchived,
                            userTags = item.exercise.userTags
                        )
                    }
                }
            }
        }
    }
}
