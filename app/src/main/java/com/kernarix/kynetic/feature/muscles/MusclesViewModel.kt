package com.kernarix.kynetic.feature.muscles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.AnatomyRepository
import com.kernarix.kynetic.core.domain.DateRangeHelper
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.DataAvailabilityState
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleExerciseContributionSummary
import com.kernarix.kynetic.core.model.MuscleGroup
import com.kernarix.kynetic.core.model.MuscleRenderState
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyRenderSource
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyViewMode
import com.kernarix.kynetic.visualization.anatomy3d.BilateralExposureBands
import com.kernarix.kynetic.visualization.anatomy3d.CameraPreset
import com.kernarix.kynetic.visualization.anatomy3d.LayerFilter
import com.kernarix.kynetic.visualization.anatomy3d.SceneNodeBindingReport
import com.kernarix.kynetic.visualization.anatomy3d.SideFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MuscleMapListItem(
    val muscle: Muscle,
    val muscleGroupName: String,
    val bodyRegionName: String,
    val exposureBand: ExposureBand,
    val rawExposureScore: Double,
    val leftExposureScore: Double,
    val rightExposureScore: Double,
    val leftExposureBand: ExposureBand,
    val rightExposureBand: ExposureBand,
    val contributingSetCount: Int,
    val contributingSessionCount: Int,
    val previousExposureBand: ExposureBand?,
    val previousExposureScore: Double?,
    val contributingExercises: List<MuscleExerciseContributionSummary>,
    val dataState: DataAvailabilityState,
    val highestConfidence: ConfidenceLevel?
)

data class MusclesUiState(
    val isLoading: Boolean = true,
    val selectedRange: AnalyticsDateRange,
    val scaleMode: HeatmapScaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
    val includeWarmupsInExposure: Boolean = false,
    val viewMode: AnatomyViewMode = AnatomyViewMode.THREE_D,
    val renderSource: AnatomyRenderSource = AnatomyRenderSource.PROCEDURAL_3D,
    val unavailable3dReason: String? = null,
    val sideFilter: SideFilter = SideFilter.BOTH,
    val layerFilter: LayerFilter = LayerFilter.SUPERFICIAL,
    val isolateSelected: Boolean = false,
    val cameraPreset: CameraPreset = CameraPreset.FRONT,
    val presetTrigger: Int = 0,
    val selectedMuscleId: String? = null,
    val isDetailSheetOpen: Boolean = false,
    val searchQuery: String = "",
    val selectedMuscleGroupId: String? = null,
    val muscleGroups: List<MuscleGroup> = emptyList(),
    val allMuscles: List<MuscleMapListItem> = emptyList(),
    val filteredMuscles: List<MuscleMapListItem> = emptyList(),
    val nonVisualizedIn3dMuscles: List<MuscleMapListItem> = emptyList(),
    val selectedMuscleDetail: MuscleMapListItem? = null,
    val renderStates: Map<String, MuscleRenderState> = emptyMap(),
    val bilateralBands: Map<String, BilateralExposureBands> = emptyMap(),
    val totalCompletedSessions: Int = 0,
    val totalContributingWorkingSets: Int = 0,
    val missingSceneNodeCount: Int = 0
)

private data class ViewportControlState(
    val viewMode: AnatomyViewMode = AnatomyViewMode.THREE_D,
    val renderSource: AnatomyRenderSource = AnatomyRenderSource.PROCEDURAL_3D,
    val unavailable3dReason: String? = null,
    val sideFilter: SideFilter = SideFilter.BOTH,
    val layerFilter: LayerFilter = LayerFilter.SUPERFICIAL,
    val isolateSelected: Boolean = false,
    val cameraPreset: CameraPreset = CameraPreset.FRONT,
    val presetTrigger: Int = 0,
    val selectedMuscleId: String? = null,
    val isDetailSheetOpen: Boolean = false,
    val searchQuery: String = "",
    val selectedMuscleGroupId: String? = null,
    val missingSceneNodeCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MusclesViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    anatomyRepository: AnatomyRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    timeProvider: TimeProvider
) : ViewModel() {

    private val anchorDateIso: String = timeProvider.localDateIso(timeProvider.nowEpochMillis())
    private val selectedRangeState = MutableStateFlow(
        DateRangeHelper.forPreset(DateRangePreset.WEEK, anchorDateIso)
    )
    private val controlsState = MutableStateFlow(ViewportControlState())

    private val periodExposurePairFlow = selectedRangeState.flatMapLatest { range ->
        val prevRange = DateRangeHelper.previousEquivalentPeriod(range)
        combine(
            analyticsRepository.observeMuscleExposure(range),
            analyticsRepository.observeMuscleExposure(prevRange)
        ) { current, previous ->
            Triple(range, current, previous)
        }
    }

    private val anatomyCatalogFlow = combine(
        anatomyRepository.observeBodyRegions(),
        anatomyRepository.observeMuscleGroups(),
        anatomyRepository.observeMuscles()
    ) { regions, groups, muscles ->
        Triple(regions, groups, muscles)
    }

    val uiState: StateFlow<MusclesUiState> = combine(
        periodExposurePairFlow,
        anatomyCatalogFlow,
        userPreferencesRepository.preferences,
        controlsState
    ) { (range, currentExposure, previousExposure), (regions, groups, muscles), prefs, controls ->
        val regionNameById = regions.associate { it.id to it.name }
        val groupNameById = groups.associate { it.id to it.name }
        val currentById = currentExposure.muscles.associateBy { it.muscle.id }
        val previousById = previousExposure.muscles.associateBy { it.muscle.id }

        val items = muscles.map { muscle ->
            val current = currentById[muscle.id]
            val previous = previousById[muscle.id]

            val bandForSide = when (controls.sideFilter) {
                SideFilter.BOTH -> current?.exposureBand ?: ExposureBand.NONE
                SideFilter.LEFT -> current?.leftExposureBand ?: ExposureBand.NONE
                SideFilter.RIGHT -> current?.rightExposureBand ?: ExposureBand.NONE
            }
            val scoreForSide = when (controls.sideFilter) {
                SideFilter.BOTH -> current?.rawExposureScore ?: 0.0
                SideFilter.LEFT -> current?.leftExposureScore ?: 0.0
                SideFilter.RIGHT -> current?.rightExposureScore ?: 0.0
            }
            val prevBandForSide = previous?.let {
                when (controls.sideFilter) {
                    SideFilter.BOTH -> it.exposureBand
                    SideFilter.LEFT -> it.leftExposureBand
                    SideFilter.RIGHT -> it.rightExposureBand
                }
            }
            val prevScoreForSide = previous?.let {
                when (controls.sideFilter) {
                    SideFilter.BOTH -> it.rawExposureScore
                    SideFilter.LEFT -> it.leftExposureScore
                    SideFilter.RIGHT -> it.rightExposureScore
                }
            }

            val dataState = when {
                !muscle.isVisibleIn3D -> DataAvailabilityState.NOT_SEPARATELY_VISUALIZED
                scoreForSide <= 0.0 -> DataAvailabilityState.ZERO_LOGGED_EXPOSURE
                else -> DataAvailabilityState.AVAILABLE
            }

            val topConfidence = current?.contributingExercises
                ?.maxByOrNull { it.confidence.ordinal }
                ?.confidence

            MuscleMapListItem(
                muscle = muscle,
                muscleGroupName = groupNameById[muscle.muscleGroupId] ?: muscle.muscleGroupId,
                bodyRegionName = regionNameById[muscle.bodyRegionId] ?: muscle.bodyRegionId,
                exposureBand = bandForSide,
                rawExposureScore = scoreForSide,
                leftExposureScore = current?.leftExposureScore ?: 0.0,
                rightExposureScore = current?.rightExposureScore ?: 0.0,
                leftExposureBand = current?.leftExposureBand ?: ExposureBand.NONE,
                rightExposureBand = current?.rightExposureBand ?: ExposureBand.NONE,
                contributingSetCount = current?.contributingSetCount ?: 0,
                contributingSessionCount = current?.contributingSessionCount ?: 0,
                previousExposureBand = prevBandForSide,
                previousExposureScore = prevScoreForSide,
                contributingExercises = current?.contributingExercises.orEmpty(),
                dataState = dataState,
                highestConfidence = topConfidence
            )
        }.sortedWith(
            compareByDescending<MuscleMapListItem> { it.rawExposureScore }
                .thenBy { it.muscle.commonName ?: it.muscle.name }
        )

        val renderStates = items.associate { item ->
            val layerVisible = when (controls.layerFilter) {
                LayerFilter.SUPERFICIAL -> item.muscle.depthLayer != MuscleDepthLayer.DEEP
                LayerFilter.DEEP -> true
            }
            item.muscle.id to MuscleRenderState(
                muscleId = item.muscle.id,
                exposureBand = item.exposureBand,
                isSelected = item.muscle.id == controls.selectedMuscleId,
                isVisible = layerVisible,
                dataState = item.dataState,
                confidenceLevel = item.highestConfidence
            )
        }

        val bilateralBands = items.associate { item ->
            item.muscle.id to BilateralExposureBands(
                left = item.leftExposureBand,
                right = item.rightExposureBand
            )
        }

        val query = controls.searchQuery.trim().lowercase()
        val filtered = items.filter { item ->
            val matchesGroup = controls.selectedMuscleGroupId == null ||
                item.muscle.muscleGroupId == controls.selectedMuscleGroupId
            val matchesLayer = when (controls.layerFilter) {
                LayerFilter.SUPERFICIAL -> true
                LayerFilter.DEEP -> item.muscle.depthLayer != MuscleDepthLayer.SUPERFICIAL
            }
            val matchesQuery = query.isEmpty() ||
                item.muscle.name.lowercase().contains(query) ||
                (item.muscle.commonName?.lowercase()?.contains(query) == true) ||
                item.muscleGroupName.lowercase().contains(query)
            matchesGroup && matchesLayer && matchesQuery
        }

        val selectedDetail = controls.selectedMuscleId?.let { id ->
            items.firstOrNull { it.muscle.id == id }
        }

        MusclesUiState(
            isLoading = false,
            selectedRange = range,
            scaleMode = prefs.heatmapScaleMode,
            includeWarmupsInExposure = prefs.includeWarmupsInExposure,
            viewMode = controls.viewMode,
            renderSource = controls.renderSource,
            unavailable3dReason = controls.unavailable3dReason,
            sideFilter = controls.sideFilter,
            layerFilter = controls.layerFilter,
            isolateSelected = controls.isolateSelected,
            cameraPreset = controls.cameraPreset,
            presetTrigger = controls.presetTrigger,
            selectedMuscleId = controls.selectedMuscleId,
            isDetailSheetOpen = controls.isDetailSheetOpen && selectedDetail != null,
            searchQuery = controls.searchQuery,
            selectedMuscleGroupId = controls.selectedMuscleGroupId,
            muscleGroups = groups.sortedBy { it.sortOrder },
            allMuscles = items,
            filteredMuscles = filtered,
            nonVisualizedIn3dMuscles = items.filter { !it.muscle.isVisibleIn3D },
            selectedMuscleDetail = selectedDetail,
            renderStates = renderStates,
            bilateralBands = bilateralBands,
            totalCompletedSessions = currentExposure.totalCompletedSessions,
            totalContributingWorkingSets = currentExposure.totalContributingWorkingSets,
            missingSceneNodeCount = controls.missingSceneNodeCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MusclesUiState(selectedRange = selectedRangeState.value)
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

    fun onSelectHeatmapScaleMode(mode: HeatmapScaleMode) {
        viewModelScope.launch {
            userPreferencesRepository.setHeatmapScaleMode(mode)
        }
    }

    fun onSelectViewMode(mode: AnatomyViewMode) {
        controlsState.value = controlsState.value.copy(
            viewMode = mode,
            renderSource = when (mode) {
                AnatomyViewMode.TWO_D -> AnatomyRenderSource.FALLBACK_2D
                AnatomyViewMode.LIST -> AnatomyRenderSource.FALLBACK_2D
                AnatomyViewMode.THREE_D -> controlsState.value.renderSource
            }
        )
    }

    fun onSelectSideFilter(sideFilter: SideFilter) {
        controlsState.value = controlsState.value.copy(sideFilter = sideFilter)
    }

    fun onSelectLayerFilter(layerFilter: LayerFilter) {
        controlsState.value = controlsState.value.copy(layerFilter = layerFilter)
    }

    fun onToggleIsolateSelected() {
        val current = controlsState.value
        controlsState.value = current.copy(isolateSelected = !current.isolateSelected)
    }

    fun onApplyCameraPreset(preset: CameraPreset) {
        val current = controlsState.value
        controlsState.value = current.copy(
            cameraPreset = preset,
            presetTrigger = current.presetTrigger + 1
        )
    }

    fun onSelectMuscle(muscleId: String?, openSheet: Boolean = true) {
        val current = controlsState.value
        controlsState.value = current.copy(
            selectedMuscleId = muscleId,
            isDetailSheetOpen = muscleId != null && openSheet
        )
    }

    fun onOpenDetailSheet() {
        val current = controlsState.value
        if (current.selectedMuscleId != null) {
            controlsState.value = current.copy(isDetailSheetOpen = true)
        }
    }

    fun onDismissDetailSheet() {
        controlsState.value = controlsState.value.copy(isDetailSheetOpen = false)
    }

    fun onSearchQueryChange(query: String) {
        controlsState.value = controlsState.value.copy(searchQuery = query)
    }

    fun onSelectMuscleGroupFilter(groupId: String?) {
        val current = controlsState.value
        val next = if (current.selectedMuscleGroupId == groupId) null else groupId
        controlsState.value = current.copy(selectedMuscleGroupId = next)
    }

    fun onRenderSourceChanged(source: AnatomyRenderSource) {
        controlsState.value = controlsState.value.copy(renderSource = source)
    }

    fun onBindingReport(report: SceneNodeBindingReport) {
        controlsState.value = controlsState.value.copy(
            missingSceneNodeCount = report.missingManifestNodeIds.size
        )
    }

    fun on3dUnavailable(reason: String) {
        controlsState.value = controlsState.value.copy(
            viewMode = AnatomyViewMode.TWO_D,
            renderSource = AnatomyRenderSource.FALLBACK_2D,
            unavailable3dReason = reason
        )
    }
}
