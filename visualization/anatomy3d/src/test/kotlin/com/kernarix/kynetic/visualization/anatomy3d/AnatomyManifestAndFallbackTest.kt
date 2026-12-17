package com.kernarix.kynetic.visualization.anatomy3d

import androidx.compose.ui.graphics.Color
import com.kernarix.kynetic.core.designsystem.theme.KyneticHeatmapColors
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.DataAvailabilityState
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleRenderState
import com.kernarix.kynetic.core.model.MuscleSideMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AnatomyManifestAndFallbackTest {

    @Serializable
    private data class MuscleJsonStub(
        val id: String,
        val name: String,
        val depthLayer: String,
        val isVisibleIn3D: Boolean,
        val meshNodeIds: List<String>
    )

    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveAppAssetsDir(): File {
        val candidates = listOf(
            File("app/src/main/assets"),
            File("../app/src/main/assets"),
            File("../../app/src/main/assets")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: error("Could not locate app/src/main/assets from ${File(".").absolutePath}")
    }

    private fun loadRealManifest(): AnatomyManifest {
        val assets = resolveAppAssetsDir()
        val raw = File(assets, "models/anatomy_3d_manifest.json").readText()
        return AnatomyManifestParser.parse(raw)
    }

    private fun loadRealMuscles(): List<Muscle> {
        val assets = resolveAppAssetsDir()
        val raw = File(assets, "catalogue/muscles.json").readText()
        return json.decodeFromString<List<MuscleJsonStub>>(raw).map { stub ->
            Muscle(
                id = stub.id,
                parentId = null,
                bodyRegionId = "upper_body",
                muscleGroupId = "chest",
                name = stub.name,
                commonName = stub.name,
                anatomicalLevel = AnatomicalLevel.MUSCLE,
                sideMode = MuscleSideMode.BILATERAL,
                depthLayer = when (stub.depthLayer.lowercase()) {
                    "deep" -> MuscleDepthLayer.DEEP
                    "intermediate" -> MuscleDepthLayer.INTERMEDIATE
                    else -> MuscleDepthLayer.SUPERFICIAL
                },
                description = "",
                functionTags = emptyList(),
                isVisibleIn3D = stub.isVisibleIn3D,
                meshNodeIds = stub.meshNodeIds,
                source = "pilot",
                confidenceNotes = "",
                revision = 1
            )
        }
    }

    @Test
    fun manifestMatchesMusclesCatalogueAndProcedural3dSpecs() {
        val manifest = loadRealManifest()
        val muscles = loadRealMuscles()

        val coverage = AnatomyManifestParser.validateAgainstMuscles(manifest, muscles)
        assertTrue(
            "Missing nodes for 3D-visible muscles: ${coverage.missingNodeIdsForVisibleMuscles}",
            coverage.missingNodeIdsForVisibleMuscles.isEmpty()
        )
        assertTrue(
            "Orphan manifest muscleIds: ${coverage.orphanManifestMuscleIds}",
            coverage.orphanManifestMuscleIds.isEmpty()
        )
        assertEquals(40, coverage.matchedMuscleIds.size)
        assertEquals(80, manifest.nodes.size)

        // Every manifest node must resolve a bilateral procedural 3D geometry spec
        manifest.nodes.forEach { node ->
            val spec = ProceduralAnatomySpec.resolveNodeSpec(node)
            assertNotNull("Missing procedural 3D spec for ${node.nodeId}", spec)
            if (node.side == ManifestSide.LEFT) {
                assertTrue("Expected positive X for anatomical left ${node.nodeId}", spec!!.x > 0f)
            } else if (node.side == ManifestSide.RIGHT) {
                assertTrue("Expected negative X for anatomical right ${node.nodeId}", spec!!.x < 0f)
            }
        }
    }

    @Test
    fun bundledGlbExistsAndMatchesAllManifestNodes() {
        val manifest = loadRealManifest()
        val assets = resolveAppAssetsDir()
        val glbFile = File(assets, manifest.assetFile)
        assertTrue("Bundled GLB missing at ${glbFile.absolutePath}", glbFile.exists())
        assertFalse("Manifest should not remain placeholder once GLB is bundled", manifest.isPlaceholderContract)

        val bytes = glbFile.readBytes()
        assertTrue("GLB file too small", bytes.size > 1024)
        // glTF binary header: magic 'glTF' (0x46546C67), version 2
        val magic = (bytes[0].toInt() and 0xFF) or
            ((bytes[1].toInt() and 0xFF) shl 8) or
            ((bytes[2].toInt() and 0xFF) shl 16) or
            ((bytes[3].toInt() and 0xFF) shl 24)
        assertEquals(0x46546C67, magic)

        val jsonChunkLen = (bytes[12].toInt() and 0xFF) or
            ((bytes[13].toInt() and 0xFF) shl 8) or
            ((bytes[14].toInt() and 0xFF) shl 16) or
            ((bytes[15].toInt() and 0xFF) shl 24)
        val jsonText = String(bytes, 20, jsonChunkLen, Charsets.UTF_8)
        val gltfRoot = Json.parseToJsonElement(jsonText)
        val nodeNames = gltfRoot
            .let { it as kotlinx.serialization.json.JsonObject }["nodes"]
            ?.let { it as kotlinx.serialization.json.JsonArray }
            ?.mapNotNull { elem ->
                (elem as? kotlinx.serialization.json.JsonObject)?.get("name")
                    ?.let { nameElem -> (nameElem as? kotlinx.serialization.json.JsonPrimitive)?.content }
            }
            .orEmpty()

        val report = AnatomyManifestParser.bindAvailableSceneNodes(manifest, nodeNames)
        assertEquals(80, report.boundNodeIds.size)
        assertTrue("Missing GLB nodes: ${report.missingManifestNodeIds}", report.missingManifestNodeIds.isEmpty())
        assertTrue("Unmapped muscle.* nodes: ${report.unmappedSceneNodeIds}", report.unmappedSceneNodeIds.isEmpty())
    }

    @Test
    fun missingSceneNodesReportDiagnosticsWithoutCrashing() {
        val manifest = loadRealManifest()
        val partialSceneNames = manifest.nodes
            .drop(4)
            .map { it.nodeId } + "muscle.extra_unmapped.left"

        val report = AnatomyManifestParser.bindAvailableSceneNodes(
            manifest = manifest,
            availableSceneNodeNames = partialSceneNames
        )

        assertEquals(76, report.boundNodeIds.size)
        assertEquals(4, report.missingManifestNodeIds.size)
        assertEquals(listOf("muscle.extra_unmapped.left"), report.unmappedSceneNodeIds)
    }

    @Test
    fun anatomy2dFallbackCoversAll3dVisibleMusclesAndHitTestsCleanly() {
        val manifest = loadRealManifest()
        val all2dRegions = Anatomy2dLayoutSpec.frontRegions + Anatomy2dLayoutSpec.backRegions
        val all2dNodeIds = all2dRegions.map { it.nodeId }.toSet()

        val missingIn2d = manifest.nodes.map { it.nodeId }.filterNot { it in all2dNodeIds }
        assertTrue("2D fallback missing nodes: $missingIn2d", missingIn2d.isEmpty())

        // Verify Front figure left/right orientation & hit testing
        val chestLeftRegion = Anatomy2dLayoutSpec.frontRegions.first {
            it.muscleId == "pec_sternal" && it.side == ManifestSide.LEFT
        }
        val hit = Anatomy2dLayoutSpec.hitTest(
            viewSide = Anatomy2dViewSide.FRONT,
            normX = (chestLeftRegion.normLeft + chestLeftRegion.normRight) / 2f,
            normY = (chestLeftRegion.normTop + chestLeftRegion.normBottom) / 2f,
            renderStates = emptyMap(),
            sideFilter = SideFilter.BOTH,
            layerFilter = LayerFilter.SUPERFICIAL
        )
        assertEquals("pec_sternal", hit?.muscleId)
        assertEquals(ManifestSide.LEFT, hit?.side)

        // SideFilter.RIGHT blocks tapping anatomical LEFT regions
        val blockedBySideFilter = Anatomy2dLayoutSpec.hitTest(
            viewSide = Anatomy2dViewSide.FRONT,
            normX = (chestLeftRegion.normLeft + chestLeftRegion.normRight) / 2f,
            normY = (chestLeftRegion.normTop + chestLeftRegion.normBottom) / 2f,
            renderStates = emptyMap(),
            sideFilter = SideFilter.RIGHT,
            layerFilter = LayerFilter.SUPERFICIAL
        )
        assertNull(blockedBySideFilter)

        // Empty corner returns null
        val emptyHit = Anatomy2dLayoutSpec.hitTest(
            viewSide = Anatomy2dViewSide.FRONT,
            normX = 0.02f,
            normY = 0.02f,
            renderStates = emptyMap(),
            sideFilter = SideFilter.BOTH,
            layerFilter = LayerFilter.SUPERFICIAL
        )
        assertNull(emptyHit)
    }

    @Test
    fun styleResolverAppliesBilateralBandsIsolationAndSideFiltering() {
        val palette = KyneticHeatmapColors(
            none = Color(0xFF2B303A),
            low = Color(0xFF4A7C9B),
            moderate = Color(0xFFD98A2B),
            high = Color(0xFFD94E28),
            veryHigh = Color(0xFFB81D24)
        )
        val highlight = Color(0xFFF59E0B)

        val leftBiceps = AnatomyManifestNode(
            nodeId = "muscle.biceps_long_head.left",
            muscleId = "biceps_long_head",
            side = ManifestSide.LEFT,
            depthLayer = MuscleDepthLayer.SUPERFICIAL
        )
        val rightBiceps = AnatomyManifestNode(
            nodeId = "muscle.biceps_long_head.right",
            muscleId = "biceps_long_head",
            side = ManifestSide.RIGHT,
            depthLayer = MuscleDepthLayer.SUPERFICIAL
        )
        val chestNode = AnatomyManifestNode(
            nodeId = "muscle.pec_sternal.left",
            muscleId = "pec_sternal",
            side = ManifestSide.LEFT,
            depthLayer = MuscleDepthLayer.SUPERFICIAL
        )

        val renderStates = mapOf(
            "biceps_long_head" to MuscleRenderState(
                muscleId = "biceps_long_head",
                exposureBand = ExposureBand.HIGH,
                isSelected = true,
                isVisible = true,
                dataState = DataAvailabilityState.AVAILABLE
            ),
            "pec_sternal" to MuscleRenderState(
                muscleId = "pec_sternal",
                exposureBand = ExposureBand.LOW,
                isSelected = false,
                isVisible = true,
                dataState = DataAvailabilityState.AVAILABLE
            )
        )
        val bilateral = mapOf(
            "biceps_long_head" to BilateralExposureBands(
                left = ExposureBand.VERY_HIGH,
                right = ExposureBand.LOW
            )
        )

        val leftAppearance = AnatomyVisualStyleResolver.resolveNodeAppearance(
            node = leftBiceps,
            renderStates = renderStates,
            bilateralBands = bilateral,
            sideFilter = SideFilter.LEFT,
            layerFilter = LayerFilter.SUPERFICIAL,
            isolateSelected = true,
            selectedMuscleId = "biceps_long_head",
            heatmapColors = palette,
            selectionHighlightColor = highlight,
            isDark = true
        )
        assertTrue(leftAppearance.isVisible)
        assertTrue(leftAppearance.isInteractive)
        assertTrue(leftAppearance.isSelected)
        assertFalse(leftAppearance.isDimmed)
        assertEquals(ExposureBand.VERY_HIGH, leftAppearance.exposureBand)
        assertEquals(1.0f, leftAppearance.alpha, 0.001f)

        val rightAppearance = AnatomyVisualStyleResolver.resolveNodeAppearance(
            node = rightBiceps,
            renderStates = renderStates,
            bilateralBands = bilateral,
            sideFilter = SideFilter.LEFT,
            layerFilter = LayerFilter.SUPERFICIAL,
            isolateSelected = true,
            selectedMuscleId = "biceps_long_head",
            heatmapColors = palette,
            selectionHighlightColor = highlight,
            isDark = true
        )
        assertFalse(rightAppearance.isInteractive)
        assertTrue(rightAppearance.isDimmed)
        assertTrue(rightAppearance.alpha < 0.5f)
        assertEquals(ExposureBand.LOW, rightAppearance.exposureBand)

        val isolatedOtherAppearance = AnatomyVisualStyleResolver.resolveNodeAppearance(
            node = chestNode,
            renderStates = renderStates,
            bilateralBands = bilateral,
            sideFilter = SideFilter.BOTH,
            layerFilter = LayerFilter.SUPERFICIAL,
            isolateSelected = true,
            selectedMuscleId = "biceps_long_head",
            heatmapColors = palette,
            selectionHighlightColor = highlight,
            isDark = true
        )
        assertTrue(isolatedOtherAppearance.isVisible)
        assertTrue(isolatedOtherAppearance.isDimmed)
        assertTrue(isolatedOtherAppearance.alpha < 0.5f)
    }
}
