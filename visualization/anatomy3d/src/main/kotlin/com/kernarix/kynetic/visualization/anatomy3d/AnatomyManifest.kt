package com.kernarix.kynetic.visualization.anatomy3d

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.kernarix.kynetic.core.designsystem.theme.KyneticHeatmapColors
import com.kernarix.kynetic.core.model.DataAvailabilityState
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleRenderState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AnatomyManifestDto(
    val assetFile: String,
    val version: String,
    val isPlaceholderContract: Boolean = false,
    val nodes: List<AnatomyManifestNodeDto> = emptyList()
)

@Serializable
data class AnatomyManifestNodeDto(
    val nodeId: String,
    val muscleId: String,
    val side: String,
    val depthLayer: String
)

enum class ManifestSide {
    LEFT,
    RIGHT,
    MIDLINE;

    companion object {
        fun fromRaw(raw: String): ManifestSide = when (raw.lowercase()) {
            "left" -> LEFT
            "right" -> RIGHT
            else -> MIDLINE
        }
    }
}

data class AnatomyManifestNode(
    val nodeId: String,
    val muscleId: String,
    val side: ManifestSide,
    val depthLayer: MuscleDepthLayer
)

data class AnatomyManifest(
    val assetFile: String,
    val version: String,
    val isPlaceholderContract: Boolean,
    val nodes: List<AnatomyManifestNode>
) {
    private val nodesById: Map<String, AnatomyManifestNode> = nodes.associateBy { it.nodeId }
    private val nodesByMuscleId: Map<String, List<AnatomyManifestNode>> = nodes.groupBy { it.muscleId }

    fun findNode(nodeId: String): AnatomyManifestNode? = nodesById[nodeId]

    fun nodesForMuscle(muscleId: String): List<AnatomyManifestNode> =
        nodesByMuscleId[muscleId].orEmpty()

    fun muscleIdForNode(nodeId: String): String? = nodesById[nodeId]?.muscleId
}

data class SceneNodeBindingReport(
    val boundNodeIds: Set<String>,
    val missingManifestNodeIds: List<String>,
    val unmappedSceneNodeIds: List<String>
)

data class ManifestMuscleCoverageReport(
    val matchedMuscleIds: Set<String>,
    val missingNodeIdsForVisibleMuscles: List<String>,
    val orphanManifestMuscleIds: List<String>
)

data class NodeVisualAppearance(
    val isVisible: Boolean,
    val isInteractive: Boolean,
    val isSelected: Boolean,
    val isDimmed: Boolean,
    val exposureBand: ExposureBand,
    val color: Color,
    val alpha: Float
)

object AnatomyManifestParser {

    const val DEFAULT_MANIFEST_ASSET_PATH = "models/anatomy_3d_manifest.json"

    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun parse(rawJson: String): AnatomyManifest {
        val dto = json.decodeFromString<AnatomyManifestDto>(rawJson)
        val parsedNodes = dto.nodes.map { node ->
            val depth = when (node.depthLayer.lowercase()) {
                "deep" -> MuscleDepthLayer.DEEP
                "intermediate" -> MuscleDepthLayer.INTERMEDIATE
                else -> MuscleDepthLayer.SUPERFICIAL
            }
            AnatomyManifestNode(
                nodeId = node.nodeId,
                muscleId = node.muscleId,
                side = ManifestSide.fromRaw(node.side),
                depthLayer = depth
            )
        }
        return AnatomyManifest(
            assetFile = dto.assetFile,
            version = dto.version,
            isPlaceholderContract = dto.isPlaceholderContract,
            nodes = parsedNodes
        )
    }

    fun loadFromAssets(
        context: Context,
        assetPath: String = DEFAULT_MANIFEST_ASSET_PATH
    ): Result<AnatomyManifest> = runCatching {
        context.assets.open(assetPath).bufferedReader().use { reader ->
            parse(reader.readText())
        }
    }

    fun assetExists(context: Context, assetPath: String): Boolean {
        val directory = assetPath.substringBeforeLast('/', "")
        val fileName = assetPath.substringAfterLast('/')
        return runCatching {
            val entries = context.assets.list(directory)?.toSet().orEmpty()
            fileName in entries
        }.getOrDefault(false)
    }

    fun validateAgainstMuscles(
        manifest: AnatomyManifest,
        muscles: List<Muscle>
    ): ManifestMuscleCoverageReport {
        val musclesById = muscles.associateBy { it.id }
        val manifestNodeIds = manifest.nodes.map { it.nodeId }.toSet()
        val missingForVisible = mutableListOf<String>()
        val matched = linkedSetOf<String>()

        muscles.forEach { muscle ->
            if (muscle.isVisibleIn3D) {
                var allPresent = muscle.meshNodeIds.isNotEmpty()
                muscle.meshNodeIds.forEach { expectedNode ->
                    if (expectedNode !in manifestNodeIds) {
                        missingForVisible += expectedNode
                        allPresent = false
                    }
                }
                if (allPresent) {
                    matched += muscle.id
                }
            }
        }

        val orphanMuscles = manifest.nodes
            .map { it.muscleId }
            .distinct()
            .filter { it !in musclesById }

        return ManifestMuscleCoverageReport(
            matchedMuscleIds = matched,
            missingNodeIdsForVisibleMuscles = missingForVisible.distinct(),
            orphanManifestMuscleIds = orphanMuscles
        )
    }

    fun bindAvailableSceneNodes(
        manifest: AnatomyManifest,
        availableSceneNodeNames: Collection<String>
    ): SceneNodeBindingReport {
        val availableSet = availableSceneNodeNames.toSet()
        val manifestIds = manifest.nodes.map { it.nodeId }.toSet()
        val bound = manifestIds.intersect(availableSet)
        val missing = manifestIds.filterNot { it in availableSet }
        val unmapped = availableSet.filter { it.startsWith("muscle.") && it !in manifestIds }
        return SceneNodeBindingReport(
            boundNodeIds = bound,
            missingManifestNodeIds = missing,
            unmappedSceneNodeIds = unmapped
        )
    }
}

object AnatomyVisualStyleResolver {

    fun resolveNodeAppearance(
        node: AnatomyManifestNode,
        renderStates: Map<String, MuscleRenderState>,
        bilateralBands: Map<String, BilateralExposureBands> = emptyMap(),
        sideFilter: SideFilter,
        layerFilter: LayerFilter,
        isolateSelected: Boolean,
        selectedMuscleId: String?,
        heatmapColors: KyneticHeatmapColors,
        selectionHighlightColor: Color,
        isDark: Boolean
    ): NodeVisualAppearance {
        val state = renderStates[node.muscleId]
        val isExplicitlyVisible = state?.isVisible ?: true

        val sideMatches = when (sideFilter) {
            SideFilter.BOTH -> true
            SideFilter.LEFT -> node.side == ManifestSide.LEFT || node.side == ManifestSide.MIDLINE
            SideFilter.RIGHT -> node.side == ManifestSide.RIGHT || node.side == ManifestSide.MIDLINE
        }

        val layerVisible = when (layerFilter) {
            LayerFilter.SUPERFICIAL -> node.depthLayer != MuscleDepthLayer.DEEP
            LayerFilter.DEEP -> true
        }

        val effectiveVisible = isExplicitlyVisible && layerVisible
        val isSelected = (state?.isSelected == true) || (selectedMuscleId != null && selectedMuscleId == node.muscleId)

        val effectiveBand = when (node.side) {
            ManifestSide.LEFT -> bilateralBands[node.muscleId]?.left ?: state?.exposureBand ?: ExposureBand.NONE
            ManifestSide.RIGHT -> bilateralBands[node.muscleId]?.right ?: state?.exposureBand ?: ExposureBand.NONE
            ManifestSide.MIDLINE -> state?.exposureBand ?: ExposureBand.NONE
        }

        val baseColor = when (state?.dataState) {
            DataAvailabilityState.NOT_MAPPED,
            DataAvailabilityState.NOT_SEPARATELY_VISUALIZED -> heatmapColors.none
            else -> heatmapColors.colorFor(effectiveBand)
        }

        val isDimmedBySide = !sideMatches
        val isDimmedByIsolation = isolateSelected && selectedMuscleId != null && !isSelected
        val isDimmedByDepth = layerFilter == LayerFilter.DEEP &&
            node.depthLayer == MuscleDepthLayer.SUPERFICIAL &&
            !isSelected

        val isDimmed = isDimmedBySide || isDimmedByIsolation || isDimmedByDepth

        val mutedNeutral = if (isDark) Color(0xFF1F232A) else Color(0xFFC9D0DA)
        val finalColor = when {
            isSelected -> lerp(baseColor, selectionHighlightColor, 0.38f)
            isDimmedBySide -> mutedNeutral
            isDimmedByIsolation -> lerp(baseColor, mutedNeutral, 0.72f)
            isDimmedByDepth -> lerp(baseColor, mutedNeutral, 0.55f)
            else -> baseColor
        }

        val finalAlpha = when {
            !effectiveVisible -> 0f
            isDimmedBySide -> 0.25f
            isDimmedByIsolation -> 0.28f
            isDimmedByDepth -> 0.35f
            else -> 1.0f
        }

        return NodeVisualAppearance(
            isVisible = effectiveVisible,
            isInteractive = effectiveVisible && sideMatches,
            isSelected = isSelected,
            isDimmed = isDimmed,
            exposureBand = effectiveBand,
            color = finalColor,
            alpha = finalAlpha
        )
    }
}
