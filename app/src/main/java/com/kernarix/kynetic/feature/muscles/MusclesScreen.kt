package com.kernarix.kynetic.feature.muscles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.DateRangeSelector
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.ExposureBandBadge
import com.kernarix.kynetic.core.designsystem.component.HeatmapLegend
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.visualization.anatomy3d.Anatomy2dBodyMap
import com.kernarix.kynetic.visualization.anatomy3d.Anatomy3dViewport
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyRenderSource
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyViewMode
import com.kernarix.kynetic.visualization.anatomy3d.CameraPreset
import com.kernarix.kynetic.visualization.anatomy3d.LayerFilter
import com.kernarix.kynetic.visualization.anatomy3d.SceneNodeBindingReport
import com.kernarix.kynetic.visualization.anatomy3d.SideFilter
import java.util.Locale

@Composable
fun MusclesRoute(
    onOpenExerciseDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MusclesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MusclesScreen(
        uiState = uiState,
        onSelectPreset = viewModel::onSelectPreset,
        onSelectCustomRange = viewModel::onSelectCustomRange,
        onSelectHeatmapScaleMode = viewModel::onSelectHeatmapScaleMode,
        onSelectViewMode = viewModel::onSelectViewMode,
        onSelectSideFilter = viewModel::onSelectSideFilter,
        onSelectLayerFilter = viewModel::onSelectLayerFilter,
        onToggleIsolateSelected = viewModel::onToggleIsolateSelected,
        onApplyCameraPreset = viewModel::onApplyCameraPreset,
        onSelectMuscle = { id -> viewModel.onSelectMuscle(id, openSheet = true) },
        onOpenDetailSheet = viewModel::onOpenDetailSheet,
        onDismissDetailSheet = viewModel::onDismissDetailSheet,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSelectMuscleGroupFilter = viewModel::onSelectMuscleGroupFilter,
        onRenderSourceChanged = viewModel::onRenderSourceChanged,
        onBindingReport = viewModel::onBindingReport,
        on3dUnavailable = viewModel::on3dUnavailable,
        onOpenExerciseDetail = onOpenExerciseDetail,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusclesScreen(
    uiState: MusclesUiState,
    onSelectPreset: (DateRangePreset) -> Unit,
    onSelectCustomRange: (String, String) -> Unit,
    onSelectHeatmapScaleMode: (HeatmapScaleMode) -> Unit,
    onSelectViewMode: (AnatomyViewMode) -> Unit,
    onSelectSideFilter: (SideFilter) -> Unit,
    onSelectLayerFilter: (LayerFilter) -> Unit,
    onToggleIsolateSelected: () -> Unit,
    onApplyCameraPreset: (CameraPreset) -> Unit,
    onSelectMuscle: (String?) -> Unit,
    onOpenDetailSheet: () -> Unit,
    onDismissDetailSheet: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectMuscleGroupFilter: (String?) -> Unit,
    onRenderSourceChanged: (AnatomyRenderSource) -> Unit,
    onBindingReport: (SceneNodeBindingReport) -> Unit,
    on3dUnavailable: (String) -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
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

    var muscleSearchText by rememberSaveable { mutableStateOf(uiState.searchQuery) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DateRangeSelector(
                selectedRange = uiState.selectedRange,
                onSelectPreset = onSelectPreset,
                onSelectCustomRange = onSelectCustomRange
            )
        }

        item {
            ScaleModeAndLegendSection(
                scaleMode = uiState.scaleMode,
                includeWarmupsInExposure = uiState.includeWarmupsInExposure,
                onSelectHeatmapScaleMode = onSelectHeatmapScaleMode
            )
        }

        item {
            ViewportControlsCard(
                viewMode = uiState.viewMode,
                sideFilter = uiState.sideFilter,
                layerFilter = uiState.layerFilter,
                isolateSelected = uiState.isolateSelected,
                hasSelectedMuscle = uiState.selectedMuscleId != null,
                onSelectViewMode = onSelectViewMode,
                onSelectSideFilter = onSelectSideFilter,
                onSelectLayerFilter = onSelectLayerFilter,
                onToggleIsolateSelected = onToggleIsolateSelected
            )
        }

        val unavailableReason = uiState.unavailable3dReason
        if (unavailableReason != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = KyneticTheme.extended.elevatedSurface,
                    border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                ) {
                    Text(
                        text = unavailableReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (uiState.viewMode == AnatomyViewMode.THREE_D) {
            item {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (uiState.renderSource) {
                                    AnatomyRenderSource.SCULPTED_GLB -> "SEGMENTED 3D ANATOMY"
                                    AnatomyRenderSource.PROCEDURAL_3D -> "PROCEDURAL 3D PREVIEW · GLB NOT BUNDLED"
                                    AnatomyRenderSource.FALLBACK_2D -> "2D FALLBACK"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                            Text(
                                text = "Drag to orbit · Pinch to zoom · Tap muscle",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                CameraPreset.FRONT to "Front",
                                CameraPreset.BACK to "Back",
                                CameraPreset.LEFT to "Left",
                                CameraPreset.RIGHT to "Right",
                                CameraPreset.RESET to "Reset"
                            ).forEach { (preset, label) ->
                                FilterChip(
                                    selected = uiState.cameraPreset == preset && preset != CameraPreset.RESET,
                                    onClick = { onApplyCameraPreset(preset) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(350.dp)
                                .testTag("anatomy_3d_viewport"),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                        ) {
                            Anatomy3dViewport(
                                renderStates = uiState.renderStates,
                                bilateralBands = uiState.bilateralBands,
                                sideFilter = uiState.sideFilter,
                                layerFilter = uiState.layerFilter,
                                isolateSelected = uiState.isolateSelected,
                                selectedMuscleId = uiState.selectedMuscleId,
                                cameraPreset = uiState.cameraPreset,
                                presetTrigger = uiState.presetTrigger,
                                onSelectMuscle = onSelectMuscle,
                                onRenderSourceChanged = onRenderSourceChanged,
                                onBindingReport = onBindingReport,
                                on3dUnavailable = on3dUnavailable,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        } else if (uiState.viewMode == AnatomyViewMode.TWO_D) {
            item {
                Anatomy2dBodyMap(
                    renderStates = uiState.renderStates,
                    bilateralBands = uiState.bilateralBands,
                    sideFilter = uiState.sideFilter,
                    layerFilter = uiState.layerFilter,
                    isolateSelected = uiState.isolateSelected,
                    selectedMuscleId = uiState.selectedMuscleId,
                    onSelectMuscle = onSelectMuscle
                )
            }
        }

        val selectedDetail = uiState.selectedMuscleDetail
        if (selectedDetail != null) {
            item {
                SelectedMuscleBanner(
                    item = selectedDetail,
                    onOpenDetailSheet = onOpenDetailSheet,
                    onClearSelection = { onSelectMuscle(null) }
                )
            }
        }

        if (uiState.totalContributingWorkingSets == 0) {
            item {
                EmptyState(
                    title = "No completed sets in this date range",
                    description = "All muscles show No recorded exposure until you complete workout sets within this period."
                )
            }
        }

        item {
            SectionHeader(
                title = "Muscles (${uiState.filteredMuscles.size})",
                trailing = {
                    if (uiState.nonVisualizedIn3dMuscles.isNotEmpty()) {
                        Text(
                            text = "${uiState.nonVisualizedIn3dMuscles.size} deep not in 3D",
                            style = MaterialTheme.typography.labelSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = muscleSearchText,
                onValueChange = { updated ->
                    muscleSearchText = updated
                    onSearchQueryChange(updated)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (muscleSearchText.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                muscleSearchText = ""
                                onSearchQueryChange("")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Clear muscle search"
                            )
                        }
                    }
                },
                placeholder = { Text("Search muscles (anatomical or common name)...") }
            )
        }

        if (uiState.muscleGroups.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = uiState.selectedMuscleGroupId == null,
                            onClick = { onSelectMuscleGroupFilter(null) },
                            label = { Text("All groups") }
                        )
                    }
                    items(uiState.muscleGroups, key = { it.id }) { group ->
                        FilterChip(
                            selected = uiState.selectedMuscleGroupId == group.id,
                            onClick = { onSelectMuscleGroupFilter(group.id) },
                            label = { Text(group.name) }
                        )
                    }
                }
            }
        }

        if (uiState.filteredMuscles.isEmpty()) {
            item {
                EmptyState(
                    title = "No matching muscles",
                    description = "Adjust your search query, muscle group filter, or depth layer toggle."
                )
            }
        } else {
            items(uiState.filteredMuscles, key = { it.muscle.id }) { item ->
                MuscleListRow(
                    item = item,
                    isSelected = item.muscle.id == uiState.selectedMuscleId,
                    onClick = { onSelectMuscle(item.muscle.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    val sheetItem = uiState.selectedMuscleDetail
    if (uiState.isDetailSheetOpen && sheetItem != null) {
        MuscleDetailSheet(
            item = sheetItem,
            onDismiss = onDismissDetailSheet,
            onOpenExerciseDetail = { exerciseId ->
                onDismissDetailSheet()
                onOpenExerciseDetail(exerciseId)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScaleModeAndLegendSection(
    scaleMode: HeatmapScaleMode,
    includeWarmupsInExposure: Boolean,
    onSelectHeatmapScaleMode: (HeatmapScaleMode) -> Unit
) {
    val scaleLabel = when (scaleMode) {
        HeatmapScaleMode.RELATIVE_TO_PERIOD -> "Relative to period"
        HeatmapScaleMode.CONSISTENT_THRESHOLD -> "Consistent threshold"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Text(
                    text = "ESTIMATED TRAINING EXPOSURE SCALE",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = scaleMode == HeatmapScaleMode.RELATIVE_TO_PERIOD,
                        onClick = { onSelectHeatmapScaleMode(HeatmapScaleMode.RELATIVE_TO_PERIOD) },
                        label = { Text("Relative to period") }
                    )
                    FilterChip(
                        selected = scaleMode == HeatmapScaleMode.CONSISTENT_THRESHOLD,
                        onClick = { onSelectHeatmapScaleMode(HeatmapScaleMode.CONSISTENT_THRESHOLD) },
                        label = { Text("Consistent scale") }
                    )
                }
                Text(
                    text = if (includeWarmupsInExposure) {
                        "Estimated exposure weighted by set contribution (warm-up sets included at reduced weight)."
                    } else {
                        "Estimated exposure weighted by set contribution (working sets only; not EMG %)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        }

        HeatmapLegend(scaleLabel = scaleLabel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ViewportControlsCard(
    viewMode: AnatomyViewMode,
    sideFilter: SideFilter,
    layerFilter: LayerFilter,
    isolateSelected: Boolean,
    hasSelectedMuscle: Boolean,
    onSelectViewMode: (AnatomyViewMode) -> Unit,
    onSelectSideFilter: (SideFilter) -> Unit,
    onSelectLayerFilter: (LayerFilter) -> Unit,
    onToggleIsolateSelected: () -> Unit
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
            Text(
                text = "VIEW & ANATOMY FILTERS",
                style = MaterialTheme.typography.labelSmall,
                color = KyneticTheme.extended.secondaryText
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = viewMode == AnatomyViewMode.THREE_D,
                    onClick = { onSelectViewMode(AnatomyViewMode.THREE_D) },
                    label = { Text("3D View") }
                )
                FilterChip(
                    selected = viewMode == AnatomyViewMode.TWO_D,
                    onClick = { onSelectViewMode(AnatomyViewMode.TWO_D) },
                    label = { Text("2D Map") }
                )
                FilterChip(
                    selected = viewMode == AnatomyViewMode.LIST,
                    onClick = { onSelectViewMode(AnatomyViewMode.LIST) },
                    label = { Text("List Only") }
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = sideFilter == SideFilter.BOTH,
                    onClick = { onSelectSideFilter(SideFilter.BOTH) },
                    label = { Text("Both sides") }
                )
                FilterChip(
                    selected = sideFilter == SideFilter.LEFT,
                    onClick = { onSelectSideFilter(SideFilter.LEFT) },
                    label = { Text("Left") }
                )
                FilterChip(
                    selected = sideFilter == SideFilter.RIGHT,
                    onClick = { onSelectSideFilter(SideFilter.RIGHT) },
                    label = { Text("Right") }
                )
                FilterChip(
                    selected = layerFilter == LayerFilter.SUPERFICIAL,
                    onClick = { onSelectLayerFilter(LayerFilter.SUPERFICIAL) },
                    label = { Text("Superficial") }
                )
                FilterChip(
                    selected = layerFilter == LayerFilter.DEEP,
                    onClick = { onSelectLayerFilter(LayerFilter.DEEP) },
                    label = { Text("Deep") }
                )
                FilterChip(
                    selected = isolateSelected,
                    onClick = onToggleIsolateSelected,
                    enabled = hasSelectedMuscle || isolateSelected,
                    label = { Text("Isolate") }
                )
            }
        }
    }
}

@Composable
private fun SelectedMuscleBanner(
    item: MuscleMapListItem,
    onOpenDetailSheet: () -> Unit,
    onClearSelection: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = KyneticTheme.extended.elevatedSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "SELECTED: ${item.muscle.commonName ?: item.muscle.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ExposureBandBadge(band = item.exposureBand)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = onOpenDetailSheet,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Details")
                }
                TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Clear")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleListRow(
    item: MuscleMapListItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else KyneticTheme.extended.hairlineBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
                    Text(
                        text = item.muscleGroupName,
                        style = MaterialTheme.typography.labelSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
                ExposureBandBadge(band = item.exposureBand)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!item.muscle.isVisibleIn3D) {
                    KyneticTagChip(label = "Not separately visualized in 3D", emphasized = true)
                }
                if (item.muscle.depthLayer != MuscleDepthLayer.SUPERFICIAL) {
                    KyneticTagChip(
                        label = item.muscle.depthLayer.name.lowercase().replaceFirstChar(Char::uppercase)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.contributingSetCount} sets · ${item.contributingSessionCount} sessions",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
                Text(
                    text = "${String.format(Locale.US, "%.2f", item.rawExposureScore)} eq. sets",
                    style = KyneticNumericTextStyles.metricSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
