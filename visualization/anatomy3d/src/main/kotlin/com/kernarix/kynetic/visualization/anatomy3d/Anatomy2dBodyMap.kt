package com.kernarix.kynetic.visualization.anatomy3d

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleRenderState
import kotlin.math.abs

enum class Anatomy2dViewSide {
    FRONT,
    BACK
}

data class Anatomy2dRegionTemplate(
    val muscleId: String,
    val viewSide: Anatomy2dViewSide,
    val depthLayer: MuscleDepthLayer,
    val normCenterOffsetFromMidline: Float, // Positive = anatomical LEFT side magnitude (0..0.5)
    val normCenterY: Float,                // 0.0 (top) .. 1.0 (bottom)
    val normWidth: Float,
    val normHeight: Float,
    val cornerRadiusRatio: Float = 0.35f
)

data class Resolved2dRegion(
    val nodeId: String,
    val muscleId: String,
    val side: ManifestSide,
    val viewSide: Anatomy2dViewSide,
    val depthLayer: MuscleDepthLayer,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val cornerRadiusRatio: Float
) {
    fun contains(normX: Float, normY: Float): Boolean =
        normX in normLeft..normRight && normY in normTop..normBottom

    fun toAnatomyManifestNode(): AnatomyManifestNode = AnatomyManifestNode(
        nodeId = nodeId,
        muscleId = muscleId,
        side = side,
        depthLayer = depthLayer
    )
}

object Anatomy2dLayoutSpec {

    val templates: List<Anatomy2dRegionTemplate> = listOf(
        // FRONT — Upper Torso & Shoulders
        Anatomy2dRegionTemplate("traps_upper", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.095f, 0.162f, 0.105f, 0.036f),
        Anatomy2dRegionTemplate("pec_clavicular", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.092f, 0.215f, 0.125f, 0.036f),
        Anatomy2dRegionTemplate("pec_sternal", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.092f, 0.264f, 0.130f, 0.052f),
        Anatomy2dRegionTemplate("delt_anterior", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.205f, 0.214f, 0.068f, 0.056f),
        Anatomy2dRegionTemplate("delt_lateral", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.252f, 0.228f, 0.048f, 0.064f),

        // FRONT — Arms & Forearms
        Anatomy2dRegionTemplate("biceps_short_head", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.238f, 0.312f, 0.044f, 0.088f),
        Anatomy2dRegionTemplate("biceps_long_head", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.278f, 0.312f, 0.042f, 0.088f),
        Anatomy2dRegionTemplate("brachialis", Anatomy2dViewSide.FRONT, MuscleDepthLayer.INTERMEDIATE, 0.264f, 0.370f, 0.046f, 0.042f),
        Anatomy2dRegionTemplate("brachioradialis", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.314f, 0.425f, 0.044f, 0.072f),
        Anatomy2dRegionTemplate("forearm_flexors", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.296f, 0.482f, 0.048f, 0.090f),

        // FRONT — Trunk & Core
        Anatomy2dRegionTemplate("serratus_anterior", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.156f, 0.314f, 0.044f, 0.056f),
        Anatomy2dRegionTemplate("rectus_abdominis_upper", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.048f, 0.338f, 0.068f, 0.068f),
        Anatomy2dRegionTemplate("rectus_abdominis_lower", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.048f, 0.415f, 0.064f, 0.068f),
        Anatomy2dRegionTemplate("obliques_external", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.130f, 0.382f, 0.058f, 0.108f),

        // FRONT — Hips, Thighs & Shins
        Anatomy2dRegionTemplate("tfl", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.162f, 0.488f, 0.046f, 0.058f),
        Anatomy2dRegionTemplate("hip_adductors", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.056f, 0.578f, 0.062f, 0.125f),
        Anatomy2dRegionTemplate("quad_rectus_femoris", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.106f, 0.600f, 0.054f, 0.160f),
        Anatomy2dRegionTemplate("quad_vastus_lateralis", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.156f, 0.598f, 0.052f, 0.165f),
        Anatomy2dRegionTemplate("quad_vastus_medialis", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.082f, 0.684f, 0.046f, 0.064f),
        Anatomy2dRegionTemplate("tibialis_anterior", Anatomy2dViewSide.FRONT, MuscleDepthLayer.SUPERFICIAL, 0.114f, 0.818f, 0.048f, 0.132f),

        // BACK — Upper Back & Posterior Shoulders
        Anatomy2dRegionTemplate("traps_upper", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.090f, 0.162f, 0.115f, 0.038f),
        Anatomy2dRegionTemplate("traps_mid", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.064f, 0.214f, 0.094f, 0.048f),
        Anatomy2dRegionTemplate("traps_lower", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.048f, 0.278f, 0.068f, 0.064f),
        Anatomy2dRegionTemplate("delt_posterior", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.205f, 0.214f, 0.068f, 0.056f),
        Anatomy2dRegionTemplate("infraspinatus", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.128f, 0.220f, 0.070f, 0.042f),
        Anatomy2dRegionTemplate("teres_major", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.156f, 0.264f, 0.060f, 0.034f),

        // BACK — Posterior Arms
        Anatomy2dRegionTemplate("triceps_long_head", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.240f, 0.312f, 0.044f, 0.092f),
        Anatomy2dRegionTemplate("triceps_lateral_head", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.278f, 0.304f, 0.042f, 0.078f),
        Anatomy2dRegionTemplate("triceps_medial_head", Anatomy2dViewSide.BACK, MuscleDepthLayer.INTERMEDIATE, 0.258f, 0.368f, 0.044f, 0.044f),
        Anatomy2dRegionTemplate("forearm_extensors", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.304f, 0.474f, 0.050f, 0.098f),

        // BACK — Lats & Lower Back
        Anatomy2dRegionTemplate("lats_upper", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.138f, 0.306f, 0.082f, 0.074f),
        Anatomy2dRegionTemplate("lats_lower", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.114f, 0.376f, 0.076f, 0.068f),
        Anatomy2dRegionTemplate("erector_spinae", Anatomy2dViewSide.BACK, MuscleDepthLayer.INTERMEDIATE, 0.044f, 0.372f, 0.054f, 0.132f),

        // BACK — Glutes, Hamstrings & Calves
        Anatomy2dRegionTemplate("glute_medius", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.146f, 0.472f, 0.064f, 0.048f),
        Anatomy2dRegionTemplate("glute_maximus", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.088f, 0.514f, 0.104f, 0.084f),
        Anatomy2dRegionTemplate("ham_biceps_femoris", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.142f, 0.625f, 0.062f, 0.146f),
        Anatomy2dRegionTemplate("ham_semitendinosus", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.086f, 0.622f, 0.052f, 0.140f),
        Anatomy2dRegionTemplate("ham_semimembranosus", Anatomy2dViewSide.BACK, MuscleDepthLayer.INTERMEDIATE, 0.068f, 0.652f, 0.046f, 0.104f),
        Anatomy2dRegionTemplate("gastrocnemius_medial", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.086f, 0.788f, 0.046f, 0.082f),
        Anatomy2dRegionTemplate("gastrocnemius_lateral", Anatomy2dViewSide.BACK, MuscleDepthLayer.SUPERFICIAL, 0.132f, 0.788f, 0.044f, 0.082f),
        Anatomy2dRegionTemplate("soleus", Anatomy2dViewSide.BACK, MuscleDepthLayer.INTERMEDIATE, 0.109f, 0.858f, 0.062f, 0.082f)
    )

    val frontRegions: List<Resolved2dRegion> = buildRegionsForView(Anatomy2dViewSide.FRONT)
    val backRegions: List<Resolved2dRegion> = buildRegionsForView(Anatomy2dViewSide.BACK)

    fun regionsFor(viewSide: Anatomy2dViewSide): List<Resolved2dRegion> = when (viewSide) {
        Anatomy2dViewSide.FRONT -> frontRegions
        Anatomy2dViewSide.BACK -> backRegions
    }

    private fun buildRegionsForView(viewSide: Anatomy2dViewSide): List<Resolved2dRegion> {
        val result = mutableListOf<Resolved2dRegion>()
        templates
            .filter { it.viewSide == viewSide }
            .forEach { tpl ->
                listOf(ManifestSide.LEFT, ManifestSide.RIGHT).forEach { side ->
                    // Front figure faces viewer: anatomical LEFT is on viewer's right (+offset), RIGHT on viewer's left (-offset).
                    // Back figure faces away: anatomical LEFT is on viewer's left (-offset), RIGHT on viewer's right (+offset).
                    val xDirection = when (viewSide) {
                        Anatomy2dViewSide.FRONT -> if (side == ManifestSide.LEFT) 1f else -1f
                        Anatomy2dViewSide.BACK -> if (side == ManifestSide.LEFT) -1f else 1f
                    }
                    val cx = 0.5f + xDirection * tpl.normCenterOffsetFromMidline
                    val halfW = tpl.normWidth / 2f
                    val halfH = tpl.normHeight / 2f
                    val suffix = if (side == ManifestSide.LEFT) "left" else "right"
                    result += Resolved2dRegion(
                        nodeId = "muscle.${tpl.muscleId}.$suffix",
                        muscleId = tpl.muscleId,
                        side = side,
                        viewSide = viewSide,
                        depthLayer = tpl.depthLayer,
                        normLeft = cx - halfW,
                        normTop = tpl.normCenterY - halfH,
                        normRight = cx + halfW,
                        normBottom = tpl.normCenterY + halfH,
                        cornerRadiusRatio = tpl.cornerRadiusRatio
                    )
                }
            }
        return result
    }

    fun hitTest(
        viewSide: Anatomy2dViewSide,
        normX: Float,
        normY: Float,
        renderStates: Map<String, MuscleRenderState>,
        sideFilter: SideFilter,
        layerFilter: LayerFilter
    ): Resolved2dRegion? {
        val candidates = regionsFor(viewSide).filter { region ->
            val state = renderStates[region.muscleId]
            val explicitVisible = state?.isVisible ?: true
            val sideAllowed = when (sideFilter) {
                SideFilter.BOTH -> true
                SideFilter.LEFT -> region.side == ManifestSide.LEFT
                SideFilter.RIGHT -> region.side == ManifestSide.RIGHT
            }
            val layerAllowed = when (layerFilter) {
                LayerFilter.SUPERFICIAL -> region.depthLayer != MuscleDepthLayer.DEEP
                LayerFilter.DEEP -> true
            }
            explicitVisible && sideAllowed && layerAllowed && region.contains(normX, normY)
        }
        // Prefer smaller / intermediate (drawn on top) regions when overlapping
        return candidates.minByOrNull { region ->
            val area = (region.normRight - region.normLeft) * (region.normBottom - region.normTop)
            val depthBias = if (layerFilter == LayerFilter.DEEP && region.depthLayer == MuscleDepthLayer.INTERMEDIATE) 0.5f else 1f
            area * depthBias
        }
    }
}

@Composable
fun Anatomy2dBodyMap(
    renderStates: Map<String, MuscleRenderState>,
    bilateralBands: Map<String, BilateralExposureBands>,
    sideFilter: SideFilter,
    layerFilter: LayerFilter,
    isolateSelected: Boolean,
    selectedMuscleId: String?,
    onSelectMuscle: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectionHighlight = MaterialTheme.colorScheme.primary
    val outlineColor = KyneticTheme.extended.hairlineBorder
    val silhouetteFill = if (KyneticTheme.extended.isDark) Color(0xFF1A1E24) else Color(0xFFE6EAF0)
    val isDark = KyneticTheme.extended.isDark

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Interactive 2D front and back muscle exposure map"
            },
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Anatomy2dFigurePanel(
                    title = "FRONT",
                    leftEdgeLabel = "R",
                    rightEdgeLabel = "L",
                    viewSide = Anatomy2dViewSide.FRONT,
                    renderStates = renderStates,
                    bilateralBands = bilateralBands,
                    sideFilter = sideFilter,
                    layerFilter = layerFilter,
                    isolateSelected = isolateSelected,
                    selectedMuscleId = selectedMuscleId,
                    silhouetteFill = silhouetteFill,
                    outlineColor = outlineColor,
                    selectionHighlight = selectionHighlight,
                    isDark = isDark,
                    onSelectMuscle = onSelectMuscle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anatomy_2d_front")
                )
                Anatomy2dFigurePanel(
                    title = "BACK",
                    leftEdgeLabel = "L",
                    rightEdgeLabel = "R",
                    viewSide = Anatomy2dViewSide.BACK,
                    renderStates = renderStates,
                    bilateralBands = bilateralBands,
                    sideFilter = sideFilter,
                    layerFilter = layerFilter,
                    isolateSelected = isolateSelected,
                    selectedMuscleId = selectedMuscleId,
                    silhouetteFill = silhouetteFill,
                    outlineColor = outlineColor,
                    selectionHighlight = selectionHighlight,
                    isDark = isDark,
                    onSelectMuscle = onSelectMuscle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anatomy_2d_back")
                )
            }
        }
    }
}

@Composable
private fun Anatomy2dFigurePanel(
    title: String,
    leftEdgeLabel: String,
    rightEdgeLabel: String,
    viewSide: Anatomy2dViewSide,
    renderStates: Map<String, MuscleRenderState>,
    bilateralBands: Map<String, BilateralExposureBands>,
    sideFilter: SideFilter,
    layerFilter: LayerFilter,
    isolateSelected: Boolean,
    selectedMuscleId: String?,
    silhouetteFill: Color,
    outlineColor: Color,
    selectionHighlight: Color,
    isDark: Boolean,
    onSelectMuscle: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val heatmapColors = KyneticTheme.extended.heatmap
    val regions = remember(viewSide) { Anatomy2dLayoutSpec.regionsFor(viewSide) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val currentStates by rememberUpdatedState(renderStates)
    val currentSideFilter by rememberUpdatedState(sideFilter)
    val currentLayerFilter by rememberUpdatedState(layerFilter)
    val currentOnSelect by rememberUpdatedState(onSelectMuscle)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = KyneticTheme.extended.secondaryText,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(viewSide) {
                        detectTapGestures { offset ->
                            if (canvasSize.width <= 0 || canvasSize.height <= 0) return@detectTapGestures
                            val box = computeFigureDrawRect(
                                canvasSize.width.toFloat(),
                                canvasSize.height.toFloat()
                            )
                            val normX = (offset.x - box.left) / box.width
                            val normY = (offset.y - box.top) / box.height
                            if (normX in 0f..1f && normY in 0f..1f) {
                                val hit = Anatomy2dLayoutSpec.hitTest(
                                    viewSide = viewSide,
                                    normX = normX,
                                    normY = normY,
                                    renderStates = currentStates,
                                    sideFilter = currentSideFilter,
                                    layerFilter = currentLayerFilter
                                )
                                currentOnSelect(hit?.muscleId)
                            } else {
                                currentOnSelect(null)
                            }
                        }
                    }
            ) {
                val figureRect = computeFigureDrawRect(size.width, size.height)
                drawBodySilhouette(
                    rect = figureRect,
                    fillColor = silhouetteFill,
                    strokeColor = outlineColor
                )

                // Draw superficial first, intermediate on top so deeper targets remain clickable/visible
                val orderedRegions = regions.sortedBy {
                    if (it.depthLayer == MuscleDepthLayer.INTERMEDIATE) 1 else 0
                }
                orderedRegions.forEach { region ->
                    val appearance = AnatomyVisualStyleResolver.resolveNodeAppearance(
                        node = region.toAnatomyManifestNode(),
                        renderStates = renderStates,
                        bilateralBands = bilateralBands,
                        sideFilter = sideFilter,
                        layerFilter = layerFilter,
                        isolateSelected = isolateSelected,
                        selectedMuscleId = selectedMuscleId,
                        heatmapColors = heatmapColors,
                        selectionHighlightColor = selectionHighlight,
                        isDark = isDark
                    )
                    if (!appearance.isVisible) return@forEach

                    val left = figureRect.left + region.normLeft * figureRect.width
                    val top = figureRect.top + region.normTop * figureRect.height
                    val w = (region.normRight - region.normLeft) * figureRect.width
                    val h = (region.normBottom - region.normTop) * figureRect.height
                    val radius = (minOf(w, h) * region.cornerRadiusRatio).coerceAtLeast(2f)

                    drawRoundRect(
                        color = appearance.color.copy(alpha = appearance.alpha),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(radius, radius)
                    )

                    val borderStrokeColor = if (appearance.isSelected) {
                        selectionHighlight
                    } else {
                        outlineColor.copy(alpha = (appearance.alpha * 0.85f).coerceIn(0.15f, 0.9f))
                    }
                    drawRoundRect(
                        color = borderStrokeColor,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = if (appearance.isSelected) 3.5f else 1.2f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftEdgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = KyneticTheme.extended.secondaryText
            )
            Text(
                text = rightEdgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = KyneticTheme.extended.secondaryText
            )
        }
    }
}

private fun computeFigureDrawRect(width: Float, height: Float): Rect {
    val targetAspect = 0.54f
    val currentAspect = if (height > 0f) width / height else targetAspect
    return if (currentAspect > targetAspect) {
        val drawHeight = height
        val drawWidth = drawHeight * targetAspect
        val left = (width - drawWidth) / 2f
        Rect(left, 0f, left + drawWidth, drawHeight)
    } else {
        val drawWidth = width
        val drawHeight = drawWidth / targetAspect
        val top = (height - drawHeight) / 2f
        Rect(0f, top, drawWidth, top + drawHeight)
    }
}

private fun DrawScope.drawBodySilhouette(
    rect: Rect,
    fillColor: Color,
    strokeColor: Color
) {
    fun x(norm: Float) = rect.left + norm * rect.width
    fun y(norm: Float) = rect.top + norm * rect.height

    // Head + neck
    drawOval(
        color = fillColor,
        topLeft = Offset(x(0.415f), y(0.025f)),
        size = Size(rect.width * 0.17f, rect.height * 0.098f)
    )
    drawOval(
        color = strokeColor,
        topLeft = Offset(x(0.415f), y(0.025f)),
        size = Size(rect.width * 0.17f, rect.height * 0.098f),
        style = Stroke(width = 1.5f)
    )
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(x(0.45f), y(0.116f)),
        size = Size(rect.width * 0.10f, rect.height * 0.045f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Torso & pelvis base
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(x(0.32f), y(0.16f)),
        size = Size(rect.width * 0.36f, rect.height * 0.36f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    // Left & Right arms silhouette
    listOf(0.165f, 0.725f).forEach { leftNorm ->
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(x(leftNorm), y(0.19f)),
            size = Size(rect.width * 0.11f, rect.height * 0.34f),
            cornerRadius = CornerRadius(18f, 18f)
        )
    }
    // Left & Right legs silhouette
    listOf(0.32f, 0.515f).forEach { leftNorm ->
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(x(leftNorm), y(0.50f)),
            size = Size(rect.width * 0.165f, rect.height * 0.44f),
            cornerRadius = CornerRadius(20f, 20f)
        )
    }

    // Subtle anatomical midline
    val midX = x(0.5f)
    if (abs(rect.height) > 0f) {
        drawLine(
            color = strokeColor.copy(alpha = 0.5f),
            start = Offset(midX, y(0.16f)),
            end = Offset(midX, y(0.51f)),
            strokeWidth = 1f
        )
    }
}
