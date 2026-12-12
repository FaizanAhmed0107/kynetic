package com.kernarix.kynetic.feature.muscles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kernarix.kynetic.core.designsystem.component.ExposureBandBadge
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.MuscleContributionBadge
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.component.exposureBandLabel
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.DataAvailabilityState
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MuscleDetailSheet(
    item: MuscleMapListItem,
    onDismiss: () -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        text = item.muscle.commonName ?: item.muscle.name,
                        style = MaterialTheme.typography.headlineMedium,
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
                        text = "${item.muscleGroupName} · ${item.bodyRegionName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Close")
                }
            }

            // Estimated training exposure summary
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ESTIMATED TRAINING EXPOSURE",
                            style = MaterialTheme.typography.labelSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                        ExposureBandBadge(band = item.exposureBand)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SCORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", item.rawExposureScore),
                                style = KyneticNumericTextStyles.metricLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "weighted eq. sets",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SETS / SESSIONS",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                            Text(
                                text = "${item.contributingSetCount} / ${item.contributingSessionCount}",
                                style = KyneticNumericTextStyles.metricLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "contributing",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                    }

                    HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Left: ${String.format(Locale.US, "%.2f", item.leftExposureScore)} (${exposureBandLabel(item.leftExposureBand)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                        Text(
                            text = "Right: ${String.format(Locale.US, "%.2f", item.rightExposureScore)} (${exposureBandLabel(item.rightExposureBand)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }

                    val prevScore = item.previousExposureScore
                    val prevBand = item.previousExposureBand
                    if (prevScore != null && prevBand != null) {
                        val delta = item.rawExposureScore - prevScore
                        val sign = if (delta >= 0) "+" else ""
                        Text(
                            text = "Previous period: ${String.format(Locale.US, "%.2f", prevScore)} (${exposureBandLabel(prevBand)}) · Change: $sign${String.format(Locale.US, "%.2f", delta)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                }
            }

            // Explicit data-availability / depth / proxy disclosure
            val disclosureMessage = when (item.dataState) {
                DataAvailabilityState.NOT_SEPARATELY_VISUALIZED ->
                    "Not separately visualized on the superficial 3D mesh (${item.muscle.depthLayer.name.lowercase()} layer). Exposure is still calculated from your logged exercises and shown here."
                DataAvailabilityState.SHARED_PROXY_MESH ->
                    "Visualized using a shared proxy mesh region on the anatomy model."
                DataAvailabilityState.NOT_MAPPED ->
                    "No reviewed exercises in the current filter are mapped to this muscle."
                DataAvailabilityState.ZERO_LOGGED_EXPOSURE ->
                    "No completed sets targeted this muscle during the selected date range."
                DataAvailabilityState.AVAILABLE -> null
            }

            if (disclosureMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = KyneticTheme.extended.elevatedSurface,
                    border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!item.muscle.isVisibleIn3D) {
                                KyneticTagChip(label = "Not separately visualized in 3D", emphasized = true)
                            }
                            if (item.muscle.depthLayer != MuscleDepthLayer.SUPERFICIAL) {
                                KyneticTagChip(
                                    label = "${item.muscle.depthLayer.name.lowercase().replaceFirstChar(Char::uppercase)} layer"
                                )
                            }
                        }
                        Text(
                            text = disclosureMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Contributing exercises sorted by exposure
            SectionHeader(title = "Contributing exercises")
            if (item.contributingExercises.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                ) {
                    Text(
                        text = "No completed exercises contributed to this muscle in the selected period.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        item.contributingExercises.forEachIndexed { index, exerciseContrib ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    color = KyneticTheme.extended.hairlineBorder
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clickable { onOpenExerciseDetail(exerciseContrib.exerciseId) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exerciseContrib.exerciseName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val variantName = exerciseContrib.variantName
                                        if (variantName != null) {
                                            Text(
                                                text = "Variant: $variantName",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = KyneticTheme.extended.secondaryText
                                            )
                                        }
                                    }
                                    MuscleContributionBadge(level = exerciseContrib.contributionLevel)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val confidenceText = when (exerciseContrib.confidence) {
                                        ConfidenceLevel.HIGH -> "High confidence"
                                        ConfidenceLevel.MEDIUM -> "Medium confidence"
                                        ConfidenceLevel.LOW -> "Low confidence"
                                    }
                                    Text(
                                        text = "${exerciseContrib.contributingSetCount} sets · ${exerciseContrib.contributingSessionCount} sessions · $confidenceText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KyneticTheme.extended.secondaryText
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f", exerciseContrib.exposureScore),
                                        style = KyneticNumericTextStyles.metricSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Anatomical context & provenance caveat
            SectionHeader(title = "Anatomy & mapping notes")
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
                    Text(
                        text = item.muscle.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.muscle.confidenceNotes.isNotBlank()) {
                        Text(
                            text = "Mapping note: ${item.muscle.confidenceNotes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                    Text(
                        text = "Values represent estimated training exposure from logged sets and anatomical contribution weights, not direct EMG activation percentages.",
                        style = MaterialTheme.typography.labelSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
