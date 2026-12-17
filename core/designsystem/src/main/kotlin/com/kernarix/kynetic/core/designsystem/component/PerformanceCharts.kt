package com.kernarix.kynetic.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val PositiveDarkColor = Color(0xFF34D399)
private val PositiveLightColor = Color(0xFF047857)

@Immutable
data class PerformanceChartPoint(
    val xLabel: String,
    val value: Double,
    val formattedValue: String,
    val detailTitle: String,
    val detailSubtitle: String,
    val percentVsBaseline: Double? = null
)

fun formatSignedPercent(percent: Double?, nullLabel: String = "—"): String {
    if (percent == null || !percent.isFinite()) return nullLabel
    val rounded = kotlin.math.round(percent * 10.0) / 10.0
    return when {
        rounded > 0.0 -> String.format(Locale.US, "+%.1f%%", rounded)
        rounded < 0.0 -> String.format(Locale.US, "%.1f%%", rounded)
        else -> "0.0%"
    }
}

@Composable
fun PercentDeltaBadge(
    percentChange: Double?,
    modifier: Modifier = Modifier,
    nullLabel: String = "—"
) {
    val isDark = KyneticTheme.extended.isDark
    val positiveColor = if (isDark) PositiveDarkColor else PositiveLightColor
    val negativeColor = MaterialTheme.colorScheme.error
    val neutralColor = KyneticTheme.extended.secondaryText

    val (textColor, bgColor, borderColor) = when {
        percentChange == null || !percentChange.isFinite() -> Triple(
            neutralColor,
            KyneticTheme.extended.elevatedSurface,
            KyneticTheme.extended.hairlineBorder
        )
        percentChange > 0.0 -> Triple(
            positiveColor,
            positiveColor.copy(alpha = 0.14f),
            positiveColor.copy(alpha = 0.40f)
        )
        percentChange < 0.0 -> Triple(
            negativeColor,
            negativeColor.copy(alpha = 0.13f),
            negativeColor.copy(alpha = 0.40f)
        )
        else -> Triple(
            neutralColor,
            KyneticTheme.extended.elevatedSurface,
            KyneticTheme.extended.hairlineBorder
        )
    }

    val prefix = when {
        percentChange == null || !percentChange.isFinite() -> ""
        percentChange > 0.0 -> "▲ "
        percentChange < 0.0 -> "▼ "
        else -> ""
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = prefix + formatSignedPercent(percentChange, nullLabel = nullLabel),
            style = KyneticNumericTextStyles.metricSmall,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun PerformanceLineChart(
    points: List<PerformanceChartPoint>,
    valueFormatter: (Double) -> String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val clampedSelected = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[clampedSelected]

    val peakIndex = remember(points) {
        points.indices.maxByOrNull { points[it].value } ?: points.lastIndex
    }

    val values = points.map { it.value }
    val rawMin = values.minOrNull() ?: 0.0
    val rawMax = values.maxOrNull() ?: 0.0
    val span = rawMax - rawMin
    val padding = if (span > 0.0) span * 0.16 else (abs(rawMax) * 0.15).coerceAtLeast(1.0)
    val axisMin = (rawMin - padding).coerceAtLeast(0.0)
    val axisMax = rawMax + padding
    val axisMid = (axisMin + axisMax) / 2.0

    val gridColor = KyneticTheme.extended.hairlineBorder
    val secondaryTextColor = KyneticTheme.extended.secondaryText
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Inspection bar for currently selected point
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = KyneticTheme.extended.elevatedSurface,
            border = BorderStroke(1.dp, gridColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedPoint.detailTitle,
                        style = KyneticNumericTextStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedPoint.detailSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPoint.formattedValue,
                        style = KyneticNumericTextStyles.metricMedium,
                        color = accentColor
                    )
                    if (selectedPoint.percentVsBaseline != null) {
                        PercentDeltaBadge(percentChange = selectedPoint.percentVsBaseline)
                    }
                }
            }
        }

        // Line + area canvas with Y-axis labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = valueFormatter(axisMax),
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = valueFormatter(axisMid),
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = valueFormatter(axisMin),
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("performance_line_chart_canvas")
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                selectedIndex = nearestPointIndex(
                                    tapX = offset.x,
                                    width = size.width.toFloat(),
                                    count = points.size,
                                    horizontalPadding = 12.dp.toPx()
                                )
                            }
                        }
                        .pointerInput(points) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                selectedIndex = nearestPointIndex(
                                    tapX = change.position.x,
                                    width = size.width.toFloat(),
                                    count = points.size,
                                    horizontalPadding = 12.dp.toPx()
                                )
                            }
                        }
                ) {
                    val hPad = 12.dp.toPx()
                    val vPad = 12.dp.toPx()
                    val plotW = (size.width - hPad * 2f).coerceAtLeast(1f)
                    val plotH = (size.height - vPad * 2f).coerceAtLeast(1f)

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = vPad + plotH * fraction
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (fraction == 1f) null else dashEffect
                        )
                    }

                    val range = (axisMax - axisMin).coerceAtLeast(0.0001)
                    val coords = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) {
                            hPad + plotW / 2f
                        } else {
                            hPad + (idx.toFloat() / (points.size - 1).toFloat()) * plotW
                        }
                        val normY = ((pt.value - axisMin) / range).toFloat().coerceIn(0f, 1f)
                        val y = vPad + plotH * (1f - normY)
                        Offset(x, y)
                    }

                    // Selected vertical hairline
                    val selCoord = coords[clampedSelected]
                    drawLine(
                        color = accentColor.copy(alpha = 0.45f),
                        start = Offset(selCoord.x, vPad),
                        end = Offset(selCoord.x, size.height - vPad),
                        strokeWidth = 1.dp.toPx()
                    )

                    if (coords.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(coords.last().x, size.height - vPad)
                            lineTo(coords.first().x, size.height - vPad)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.28f),
                                    accentColor.copy(alpha = 0.02f)
                                ),
                                startY = vPad,
                                endY = size.height - vPad
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Draw dots for data points
                    coords.forEachIndexed { idx, pt ->
                        val isSelected = idx == clampedSelected
                        val isPeak = idx == peakIndex && points.size > 1
                        if (isSelected) {
                            drawCircle(
                                color = accentColor.copy(alpha = 0.25f),
                                radius = 9.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = accentColor,
                                radius = 5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = surfaceColor,
                                radius = 2.2.dp.toPx(),
                                center = pt
                            )
                        } else {
                            drawCircle(
                                color = if (isPeak) accentColor else surfaceColor,
                                radius = if (isPeak) 4.dp.toPx() else 3.2.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = accentColor,
                                radius = if (isPeak) 4.dp.toPx() else 3.2.dp.toPx(),
                                center = pt,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // X-axis date range footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 56.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().xLabel,
                style = KyneticNumericTextStyles.metricSmall,
                color = secondaryTextColor
            )
            if (points.size >= 3) {
                Text(
                    text = points[points.size / 2].xLabel,
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor
                )
            }
            if (points.size >= 2) {
                Text(
                    text = points.last().xLabel,
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor
                )
            }
        }
    }
}

@Composable
fun PerformanceBarChart(
    points: List<PerformanceChartPoint>,
    valueFormatter: (Double) -> String,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    if (points.isEmpty()) return

    val defaultIndex = remember(points) {
        points.indexOfLast { it.value > 0.0 }.takeIf { it >= 0 } ?: points.lastIndex
    }
    var selectedIndex by remember(points) { mutableIntStateOf(defaultIndex) }
    val clampedSelected = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[clampedSelected]

    val maxVal = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val midVal = maxVal / 2.0

    val gridColor = KyneticTheme.extended.hairlineBorder
    val secondaryTextColor = KyneticTheme.extended.secondaryText

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = KyneticTheme.extended.elevatedSurface,
            border = BorderStroke(1.dp, gridColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedPoint.detailTitle,
                        style = KyneticNumericTextStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedPoint.detailSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = selectedPoint.formattedValue,
                    style = KyneticNumericTextStyles.metricMedium,
                    color = barColor
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = valueFormatter(maxVal),
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = valueFormatter(midVal),
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = "0",
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("performance_bar_chart_canvas")
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val slotWidth = size.width.toFloat() / points.size.coerceAtLeast(1)
                            selectedIndex = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                        }
                    }
            ) {
                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = topPad + plotH * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (fraction == 1f) null else dashEffect
                    )
                }

                val slotWidth = size.width / points.size.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.58f).coerceIn(6.dp.toPx(), 32.dp.toPx())
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                points.forEachIndexed { idx, pt ->
                    val isSelected = idx == clampedSelected
                    val centerX = idx * slotWidth + slotWidth / 2f
                    val left = centerX - barWidth / 2f
                    val norm = (pt.value / maxVal).toFloat().coerceIn(0f, 1f)
                    val barH = if (pt.value > 0.0) (norm * plotH).coerceAtLeast(4.dp.toPx()) else 2.dp.toPx()
                    val top = topPad + (plotH - barH)

                    val fill = when {
                        pt.value <= 0.0 -> gridColor
                        isSelected -> barColor
                        else -> barColor.copy(alpha = 0.45f)
                    }

                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barH),
                        cornerRadius = corner
                    )
                }
            }
        }

        // X-axis labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 56.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.size <= 7) {
                points.forEach { pt ->
                    Text(
                        text = pt.xLabel,
                        style = KyneticNumericTextStyles.metricSmall,
                        color = secondaryTextColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(
                    text = points.first().xLabel,
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor
                )
                Text(
                    text = points[points.size / 2].xLabel,
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor
                )
                Text(
                    text = points.last().xLabel,
                    style = KyneticNumericTextStyles.metricSmall,
                    color = secondaryTextColor
                )
            }
        }
    }
}

private fun nearestPointIndex(
    tapX: Float,
    width: Float,
    count: Int,
    horizontalPadding: Float
): Int {
    if (count <= 1) return 0
    val plotW = (width - horizontalPadding * 2f).coerceAtLeast(1f)
    val clampedX = (tapX - horizontalPadding).coerceIn(0f, plotW)
    val fraction = clampedX / plotW
    return (fraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
