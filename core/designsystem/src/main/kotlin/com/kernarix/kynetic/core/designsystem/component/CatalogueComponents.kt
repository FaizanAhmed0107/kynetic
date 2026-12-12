package com.kernarix.kynetic.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.ContributionLevel

@Composable
fun KyneticTagChip(
    label: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val backgroundColor = if (emphasized) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        KyneticTheme.extended.elevatedSurface
    }
    val borderColor = if (emphasized) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        KyneticTheme.extended.hairlineBorder
    }
    val textColor = if (emphasized) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MuscleContributionBadge(
    level: ContributionLevel,
    modifier: Modifier = Modifier
) {
    val heatmap = KyneticTheme.extended.heatmap
    val (label, dotColor) = when (level) {
        ContributionLevel.PRIME_MOVER -> "Prime mover" to heatmap.veryHigh
        ContributionLevel.STRONG_SYNERGIST -> "Strong synergist" to heatmap.high
        ContributionLevel.MODERATE_CONTRIBUTOR -> "Moderate" to heatmap.moderate
        ContributionLevel.STABILIZER -> "Stabilizer" to heatmap.low
        ContributionLevel.NONE -> "Unmapped" to heatmap.none
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseSummaryCard(
    name: String,
    aliases: List<String>,
    primeMoverLabels: List<String>,
    secondaryContributorCount: Int,
    equipmentNames: List<String>,
    movementPatternNames: List<String>,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCustom: Boolean = false,
    hasOverride: Boolean = false,
    isArchived: Boolean = false,
    userTags: List<String> = emptyList()
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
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
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (aliases.isNotEmpty()) {
                        Text(
                            text = aliases.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.semantics {
                        contentDescription = if (isFavorite) {
                            "Remove $name from favorites"
                        } else {
                            "Add $name to favorites"
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            KyneticTheme.extended.secondaryText
                        }
                    )
                }
            }

            if (isCustom || hasOverride || isArchived) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCustom) {
                        KyneticTagChip(label = "Custom", emphasized = true)
                    }
                    if (hasOverride) {
                        KyneticTagChip(label = "Modified", emphasized = true)
                    }
                    if (isArchived) {
                        KyneticTagChip(label = "Archived")
                    }
                }
            }

            if (primeMoverLabels.isNotEmpty() || secondaryContributorCount > 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    primeMoverLabels.forEach { muscleLabel ->
                        KyneticTagChip(label = muscleLabel, emphasized = true)
                    }
                    if (secondaryContributorCount > 0) {
                        KyneticTagChip(label = "+$secondaryContributorCount secondary")
                    }
                }
            }

            val metaTags = equipmentNames + movementPatternNames + userTags.map { "#$it" }
            if (metaTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    metaTags.forEach { tag ->
                        KyneticTagChip(label = tag)
                    }
                }
            }
        }
    }
}
