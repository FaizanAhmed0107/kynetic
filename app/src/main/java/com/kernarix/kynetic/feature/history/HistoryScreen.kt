package com.kernarix.kynetic.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.ConfirmActionDialog
import com.kernarix.kynetic.core.designsystem.component.DateRangeSelector
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.ErrorState
import com.kernarix.kynetic.core.designsystem.component.ExposureBandBadge
import com.kernarix.kynetic.core.designsystem.component.HeatmapLegend
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.MetricSummary
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.domain.WeightDisplayConverter
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExercisePersonalRecords
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.MuscleExposureSummary
import com.kernarix.kynetic.core.model.PeriodComparison
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSessionSummary

@Composable
fun HistoryRoute(
    onOpenSessionDetail: (String) -> Unit,
    onEditSession: (String) -> Unit,
    onDuplicatedToActive: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        uiState = uiState,
        onSelectPreset = viewModel::onSelectPreset,
        onSelectCustomRange = viewModel::onSelectCustomRange,
        onSelectSection = viewModel::onSelectSection,
        onSelectExerciseForTrend = viewModel::onSelectExerciseForTrend,
        onOpenSessionDetail = onOpenSessionDetail,
        onEditSession = onEditSession,
        onDuplicateSession = { sessionId ->
            viewModel.onDuplicateSession(sessionId, onDuplicatedToActive)
        },
        onDeleteSession = viewModel::onDeleteSession,
        onDismissError = viewModel::onDismissError,
        modifier = modifier
    )
}

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onSelectPreset: (DateRangePreset) -> Unit,
    onSelectCustomRange: (String, String) -> Unit,
    onSelectSection: (HistorySection) -> Unit,
    onSelectExerciseForTrend: (String) -> Unit,
    onOpenSessionDetail: (String) -> Unit,
    onEditSession: (String) -> Unit,
    onDuplicateSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteSession by remember { mutableStateOf<WorkoutSessionSummary?>(null) }

    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val error = uiState.errorMessage
        if (error != null) {
            item(key = "history-error") {
                ErrorState(
                    title = "History action failed",
                    message = error,
                    onRetry = onDismissError
                )
            }
        }

        item(key = "date-range-selector") {
            DateRangeSelector(
                selectedRange = uiState.selectedRange,
                onSelectPreset = onSelectPreset,
                onSelectCustomRange = onSelectCustomRange
            )
        }

        item(key = "section-tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = uiState.selectedSection == HistorySection.SESSIONS,
                        onClick = { onSelectSection(HistorySection.SESSIONS) },
                        label = { Text("Sessions & summary") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedSection == HistorySection.TRENDS,
                        onClick = { onSelectSection(HistorySection.TRENDS) },
                        label = { Text("Exercise trends") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.selectedSection == HistorySection.EXPOSURE,
                        onClick = { onSelectSection(HistorySection.EXPOSURE) },
                        label = { Text("Muscle exposure") }
                    )
                }
            }
        }

        when (uiState.selectedSection) {
            HistorySection.SESSIONS -> {
                val comparison = uiState.periodComparison
                if (comparison != null) {
                    item(key = "period-summary") {
                        PeriodSummaryCard(
                            comparison = comparison,
                            weightUnit = uiState.weightUnit
                        )
                    }
                }

                if (uiState.dateGroups.isEmpty()) {
                    item(key = "empty-sessions") {
                        EmptyState(
                            title = "No completed workouts in this range",
                            description = "Select a wider date range or complete an active workout to see session records and period comparisons."
                        )
                    }
                } else {
                    uiState.dateGroups.forEach { group ->
                        item(key = "date-header-${group.localDateIso}") {
                            SectionHeader(title = group.localDateIso)
                        }
                        items(
                            items = group.sessions,
                            key = { it.session.id }
                        ) { item ->
                            HistorySessionCard(
                                item = item,
                                weightUnit = uiState.weightUnit,
                                onOpenDetail = { onOpenSessionDetail(item.session.id) },
                                onEdit = { onEditSession(item.session.id) },
                                onDuplicate = { onDuplicateSession(item.session.id) },
                                onRequestDelete = { pendingDeleteSession = item.summary }
                            )
                        }
                    }
                }
            }

            HistorySection.TRENDS -> {
                if (uiState.exerciseRecords.isEmpty()) {
                    item(key = "empty-trends") {
                        EmptyState(
                            title = "No exercise history yet",
                            description = "Complete workouts with logged sets to track personal records and performance trends per exercise."
                        )
                    }
                } else {
                    item(key = "trend-exercise-picker") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = "Performed exercises")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(
                                    items = uiState.exerciseRecords,
                                    key = { it.exerciseId }
                                ) { record ->
                                    FilterChip(
                                        selected = uiState.selectedExerciseRecord?.exerciseId == record.exerciseId,
                                        onClick = { onSelectExerciseForTrend(record.exerciseId) },
                                        label = { Text(record.exerciseName) }
                                    )
                                }
                            }
                        }
                    }

                    val selectedRecord = uiState.selectedExerciseRecord
                    if (selectedRecord != null) {
                        item(key = "selected-record-${selectedRecord.exerciseId}") {
                            ExerciseRecordsPanel(
                                record = selectedRecord,
                                weightUnit = uiState.weightUnit
                            )
                        }
                    }
                }
            }

            HistorySection.EXPOSURE -> {
                val exposure = uiState.exposureSummary
                if (exposure != null) {
                    item(key = "exposure-legend") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val scaleLabel = when (exposure.scaleMode) {
                                HeatmapScaleMode.RELATIVE_TO_PERIOD -> "Relative to selected period"
                                HeatmapScaleMode.CONSISTENT_THRESHOLD -> "Consistent threshold scale"
                            }
                            HeatmapLegend(scaleLabel = scaleLabel)
                            Text(
                                text = buildString {
                                    append("Estimated training exposure derived from curated exercise mappings and ")
                                    append(exposure.totalContributingWorkingSets)
                                    append(" logged sets across ")
                                    append(exposure.totalCompletedSessions)
                                    append(" completed sessions. ")
                                    append(
                                        if (exposure.includeWarmups) {
                                            "Warm-ups included at ${exposure.warmupWeight}× weight."
                                        } else {
                                            "Warm-ups excluded."
                                        }
                                    )
                                    append(" Drop sets count as 1 logical set-equivalent.")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                    }

                    val workedMuscles = exposure.muscles.filter { it.rawExposureScore > 0.0 }
                    if (workedMuscles.isEmpty()) {
                        item(key = "empty-exposure") {
                            EmptyState(
                                title = "No recorded muscle exposure",
                                description = "No completed working sets contributed in the selected date range."
                            )
                        }
                    } else {
                        item(key = "worked-muscles-header") {
                            SectionHeader(title = "${workedMuscles.size} muscles with recorded exposure")
                        }
                        items(
                            items = workedMuscles,
                            key = { it.muscle.id }
                        ) { summary ->
                            MuscleExposureCard(summary = summary)
                        }
                    }
                }
            }
        }
    }

    val toDelete = pendingDeleteSession
    if (toDelete != null) {
        ConfirmActionDialog(
            title = "Delete completed workout?",
            message = "Permanently delete \"${toDelete.name}\" (${toDelete.localDateIso}) and all its sets from local history?",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDeleteSession = null
                onDeleteSession(toDelete.id)
            },
            onDismiss = { pendingDeleteSession = null }
        )
    }
}

@Composable
private fun PeriodSummaryCard(
    comparison: PeriodComparison,
    weightUnit: WeightUnit
) {
    val current = comparison.current
    val unitSuffix = weightUnit.name.lowercase()
    val volumeFormatted = WeightDisplayConverter.formatWeight(current.externalVolumeKg, weightUnit)
    val volumeDeltaFormatted = formatSignedWeightDelta(comparison.externalVolumeKgDelta, weightUnit)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Period summary",
            trailing = {
                Text(
                    text = "vs prior ${comparison.previous.range.startLocalDateIso}..${comparison.previous.range.endLocalDateIso}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummary(
                label = "Sessions",
                value = current.sessionCount.toString(),
                supportingText = "${formatSignedInt(comparison.sessionCountDelta)} · ${current.trainingDaysCount} active days",
                modifier = Modifier.weight(1f)
            )
            MetricSummary(
                label = "Working sets",
                value = current.workingSetCount.toString(),
                supportingText = "${formatSignedInt(comparison.workingSetDelta)} · ${current.totalReps} reps",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummary(
                label = "External volume ($unitSuffix)",
                value = volumeFormatted,
                supportingText = "$volumeDeltaFormatted vs prior period",
                modifier = Modifier.weight(1.2f)
            )
            MetricSummary(
                label = "Avg duration",
                value = current.averageSessionDurationSeconds?.let(::formatDurationMinutes) ?: "—",
                supportingText = current.averageRestSeconds?.let { "Avg rest ${it}s" } ?: "Rest unrecorded",
                modifier = Modifier.weight(1f)
            )
        }
        if (current.hasNonExternalSegments) {
            Text(
                text = "Note: Bodyweight, assisted, and timed work is counted in working sets/reps and excluded from external volume load.",
                style = MaterialTheme.typography.bodyMedium,
                color = KyneticTheme.extended.secondaryText
            )
        }
    }
}

@Composable
private fun HistorySessionCard(
    item: HistorySessionItem,
    weightUnit: WeightUnit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val summary = item.summary
    val volumeFormatted = WeightDisplayConverter.formatWeight(summary.externalVolumeKg, weightUnit)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenDetail),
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
                        text = summary.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val metaParts = buildList {
                        add("${summary.exerciseCount} exercises")
                        add("${summary.completedSetCount} sets")
                        if (summary.externalVolumeKg > 0.0) {
                            add("$volumeFormatted ${weightUnit.name.lowercase()}")
                        }
                        item.durationSeconds?.let { add(formatDurationMinutes(it)) }
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = KyneticNumericTextStyles.metricSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Session actions for ${summary.name}"
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            text = { Text("Edit workout") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            text = { Text("Duplicate as new workout") },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }

            if (item.session.entries.isNotEmpty()) {
                val exerciseListText = item.session.entries
                    .take(4)
                    .joinToString(" · ") { entry ->
                        val completedCount = entry.sets.count { it.isCompleted }
                        "${entry.exerciseNameSnapshot} ($completedCount)"
                    }
                Text(
                    text = exerciseListText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        }
    }
}

@Composable
private fun ExerciseRecordsPanel(
    record: ExercisePersonalRecords,
    weightUnit: WeightUnit
) {
    val unitSuffix = weightUnit.name.lowercase()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "${record.exerciseName} · ${record.sessionCount} sessions")

        if (record.hasMixedVariants) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "Variant note: Logged sessions include multiple variants. Compare loads across matching setups.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummary(
                label = "Max load ($unitSuffix)",
                value = record.maxLoadKg?.let { WeightDisplayConverter.formatWeight(it, weightUnit) } ?: "—",
                supportingText = listOfNotNull(
                    record.bestRepsAtMaxLoad?.let { "$it reps" },
                    record.maxLoadVariantName,
                    record.maxLoadDateIso
                ).joinToString(" · ").ifEmpty { "No external load logged" },
                modifier = Modifier.weight(1f)
            )
            MetricSummary(
                label = "Est. 1RM ($unitSuffix)",
                value = record.estimatedOneRmKg?.let { WeightDisplayConverter.formatWeight(it, weightUnit) } ?: "—",
                supportingText = record.estimatedOneRmDateIso?.let {
                    "Epley (≤12 reps) · $it"
                } ?: "Requires ≤12 rep external set",
                modifier = Modifier.weight(1f)
            )
        }

        MetricSummary(
            label = "Best single-set volume ($unitSuffix)",
            value = record.bestSetVolumeKg?.let { WeightDisplayConverter.formatWeight(it, weightUnit) } ?: "—",
            supportingText = record.bestSetVolumeDateIso ?: "—",
            modifier = Modifier.fillMaxWidth()
        )

        if (record.trendPoints.isNotEmpty()) {
            SectionHeader(title = "Session progression")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    record.trendPoints.asReversed().forEachIndexed { idx, point ->
                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = KyneticTheme.extended.hairlineBorder
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = point.localDateIso,
                                    style = KyneticNumericTextStyles.metricSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = buildString {
                                        append("${point.completedWorkingSets} sets")
                                        point.variantName?.let { append(" · $it") }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KyneticTheme.extended.secondaryText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val loadStr = point.maxLoadKg?.let {
                                    "${WeightDisplayConverter.formatWeight(it, weightUnit)} $unitSuffix"
                                } ?: "BW / Timed"
                                val repsStr = point.bestRepsAtMaxLoad?.let { " × $it" }.orEmpty()
                                Text(
                                    text = "$loadStr$repsStr",
                                    style = KyneticNumericTextStyles.metricMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (point.externalVolumeKg > 0.0) {
                                    Text(
                                        text = "Vol ${WeightDisplayConverter.formatWeight(point.externalVolumeKg, weightUnit)} $unitSuffix",
                                        style = KyneticNumericTextStyles.metricSmall,
                                        color = KyneticTheme.extended.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuscleExposureCard(summary: MuscleExposureSummary) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = summary.muscle.commonName ?: summary.muscle.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (summary.muscle.commonName != null) {
                        Text(
                            text = summary.muscle.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                ExposureBandBadge(band = summary.exposureBand)
            }

            Text(
                text = "Exposure index ${summary.rawExposureScore} · ${summary.contributingSetCount} sets · ${summary.contributingSessionCount} sessions",
                style = KyneticNumericTextStyles.metricSmall,
                color = KyneticTheme.extended.secondaryText
            )

            if (!summary.muscle.isVisibleIn3D) {
                KyneticTagChip(label = "Not separately visualized in 3D")
            }

            if (summary.contributingExercises.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    summary.contributingExercises.take(4).forEach { ex ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    append(ex.exerciseName)
                                    ex.variantName?.let { append(" ($it)") }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${contributionRoleLabel(ex.contributionLevel)} · ${ex.contributingSetCount}s",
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

private fun contributionRoleLabel(level: ContributionLevel): String = when (level) {
    ContributionLevel.PRIME_MOVER -> "Prime"
    ContributionLevel.STRONG_SYNERGIST -> "Strong"
    ContributionLevel.MODERATE_CONTRIBUTOR -> "Moderate"
    ContributionLevel.STABILIZER -> "Stabilizer"
    ContributionLevel.NONE -> "None"
}

private fun formatSignedInt(value: Int): String = when {
    value > 0 -> "+$value"
    else -> value.toString()
}

private fun formatSignedWeightDelta(deltaKg: Double, unit: WeightUnit): String {
    val prefix = if (deltaKg > 0.0) "+" else if (deltaKg < 0.0) "-" else ""
    val absFormatted = WeightDisplayConverter.formatWeight(kotlin.math.abs(deltaKg), unit)
    return "$prefix$absFormatted ${unit.name.lowercase()}"
}

private fun formatDurationMinutes(seconds: Int): String {
    val minutes = (seconds / 60).coerceAtLeast(1)
    return "${minutes}m"
}
