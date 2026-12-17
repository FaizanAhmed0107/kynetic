package com.kernarix.kynetic.feature.performance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.PercentDeltaBadge
import com.kernarix.kynetic.core.designsystem.component.PerformanceBarChart
import com.kernarix.kynetic.core.designsystem.component.PerformanceChartPoint
import com.kernarix.kynetic.core.designsystem.component.PerformanceLineChart
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.component.formatSignedPercent
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.domain.PerformanceAnalyticsCalculator
import com.kernarix.kynetic.core.domain.WeightDisplayConverter
import com.kernarix.kynetic.core.model.ExerciseImprovementSummary
import com.kernarix.kynetic.core.model.ExerciseMetricProgress
import com.kernarix.kynetic.core.model.ExerciseProgressMetric
import com.kernarix.kynetic.core.model.MuscleProgressSummary
import com.kernarix.kynetic.core.model.PerformanceSummaryStats
import com.kernarix.kynetic.core.model.PerformanceTimeframe
import com.kernarix.kynetic.core.model.PerformanceTimelineBucket
import com.kernarix.kynetic.core.model.TrainingTrendMetric
import com.kernarix.kynetic.core.model.WeightUnit
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PerformanceRoute(
    onStartWorkoutClick: () -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    onOpenMusclesClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PerformanceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PerformanceScreen(
        uiState = uiState,
        onSelectTimeframe = viewModel::onSelectTimeframe,
        onSelectTrainingMetric = viewModel::onSelectTrainingMetric,
        onSelectExercise = viewModel::onSelectExercise,
        onSelectExerciseMetric = viewModel::onSelectExerciseMetric,
        onStartWorkoutClick = onStartWorkoutClick,
        onOpenExerciseDetail = onOpenExerciseDetail,
        onOpenMusclesClick = onOpenMusclesClick,
        modifier = modifier
    )
}

@Composable
fun PerformanceScreen(
    uiState: PerformanceUiState,
    onSelectTimeframe: (PerformanceTimeframe) -> Unit,
    onSelectTrainingMetric: (TrainingTrendMetric) -> Unit,
    onSelectExercise: (String) -> Unit,
    onSelectExerciseMetric: (ExerciseProgressMetric) -> Unit,
    onStartWorkoutClick: () -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    onOpenMusclesClick: () -> Unit,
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

    val report = uiState.report
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "timeframe-selector") {
            TimeframeSelectorCard(
                selectedTimeframe = uiState.selectedTimeframe,
                summary = report?.summary,
                onSelectTimeframe = onSelectTimeframe
            )
        }

        if (report == null || report.summary.totalCompletedSessionsAllTime == 0) {
            item(key = "empty-all-time") {
                EmptyState(
                    title = "No performance data yet",
                    description = "Complete at least one workout to track strength progression, workload graphs, and percentage improvements over time.",
                    actionLabel = "Start Workout",
                    onActionClick = onStartWorkoutClick
                )
            }
            return@LazyColumn
        }

        if (report.summary.sessionCount == 0) {
            item(key = "empty-window") {
                EmptyState(
                    title = "No workouts in this ${timeframeLabel(uiState.selectedTimeframe)} window",
                    description = "You have ${report.summary.totalCompletedSessionsAllTime} completed workouts recorded earlier. Switch to All Time or a wider window to inspect progression.",
                    actionLabel = "View All Time",
                    onActionClick = { onSelectTimeframe(PerformanceTimeframe.ALL_TIME) }
                )
            }
            return@LazyColumn
        }

        item(key = "kpi-grid") {
            PerformanceKpiGrid(
                summary = report.summary,
                weightUnit = uiState.weightUnit
            )
        }

        if (report.timelineBuckets.isNotEmpty()) {
            item(key = "workload-graph") {
                WorkloadTimelineCard(
                    buckets = report.timelineBuckets,
                    selectedMetric = uiState.selectedTrainingMetric,
                    weightUnit = uiState.weightUnit,
                    summary = report.summary,
                    onSelectMetric = onSelectTrainingMetric
                )
            }
        }

        val selectedExercise = uiState.selectedExercise
        if (selectedExercise != null) {
            item(key = "exercise-progression-card") {
                ExerciseProgressionGraphCard(
                    allExercises = report.exerciseImprovements,
                    selectedExercise = selectedExercise,
                    selectedMetric = uiState.selectedExerciseMetric,
                    weightUnit = uiState.weightUnit,
                    onSelectExercise = onSelectExercise,
                    onSelectMetric = onSelectExerciseMetric,
                    onOpenExerciseDetail = { onOpenExerciseDetail(selectedExercise.exerciseId) }
                )
            }
        }

        if (report.exerciseImprovements.isNotEmpty()) {
            item(key = "lift-improvements-header") {
                SectionHeader(
                    title = "Lift improvements",
                    trailing = {
                        Text(
                            text = "${report.exerciseImprovements.size} tracked",
                            style = KyneticNumericTextStyles.metricSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                )
            }

            val exerciseCardIndex = if (report.timelineBuckets.isNotEmpty()) 3 else 2
            items(
                items = report.exerciseImprovements,
                key = { "mover-${it.exerciseId}" }
            ) { improvement ->
                ExerciseImprovementRowCard(
                    item = improvement,
                    isSelected = improvement.exerciseId == selectedExercise?.exerciseId,
                    weightUnit = uiState.weightUnit,
                    onClick = {
                        onSelectExercise(improvement.exerciseId)
                        coroutineScope.launch {
                            listState.animateScrollToItem(index = exerciseCardIndex)
                        }
                    }
                )
            }
        }

        if (report.muscleProgress.isNotEmpty()) {
            item(key = "muscle-progress-card") {
                MuscleProgressSectionCard(
                    muscles = report.muscleProgress.take(8),
                    comparisonLabel = report.summary.comparisonLabel,
                    onOpenMusclesClick = onOpenMusclesClick
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeframeSelectorCard(
    selectedTimeframe: PerformanceTimeframe,
    summary: PerformanceSummaryStats?,
    onSelectTimeframe: (PerformanceTimeframe) -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TIMEFRAME",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
                if (summary != null) {
                    Text(
                        text = "${summary.currentRange.startLocalDateIso} → ${summary.currentRange.endLocalDateIso}",
                        style = KyneticNumericTextStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PerformanceTimeframe.SEVEN_DAYS to "7D",
                    PerformanceTimeframe.THIRTY_DAYS to "30D",
                    PerformanceTimeframe.NINETY_DAYS to "90D",
                    PerformanceTimeframe.ALL_TIME to "All Time"
                ).forEach { (timeframe, label) ->
                    FilterChip(
                        selected = selectedTimeframe == timeframe,
                        onClick = { onSelectTimeframe(timeframe) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PerformanceKpiGrid(
    summary: PerformanceSummaryStats,
    weightUnit: WeightUnit
) {
    val unitSuffix = weightUnit.name.lowercase()
    val volumeFormatted = WeightDisplayConverter.formatWeight(summary.externalVolumeKg, weightUnit)
    val volumeDelta = formatSignedWeightDelta(
        summary.externalVolumeKg - summary.previousExternalVolumeKg,
        weightUnit
    )
    val strengthValue = summary.avgStrengthPercentChange?.let {
        formatSignedPercent(it)
    } ?: "—"
    val strengthSubtitle = if (summary.strengthTrackedExerciseCount > 0) {
        "Avg gain · ${summary.strengthTrackedExerciseCount} lifts"
    } else {
        "Log 2+ sessions per lift"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Performance overview",
            trailing = {
                Text(
                    text = summary.comparisonLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PerformanceKpiCard(
                label = "Volume ($unitSuffix)",
                value = volumeFormatted,
                percentChange = summary.volumePercentChange,
                supportingText = if (summary.comparisonRange != null) {
                    "$volumeDelta ${summary.comparisonLabel}"
                } else {
                    "Completed external load"
                },
                modifier = Modifier.weight(1f)
            )
            PerformanceKpiCard(
                label = "Avg strength gain",
                value = strengthValue,
                percentChange = summary.avgStrengthPercentChange,
                supportingText = strengthSubtitle,
                showBadge = false,
                highlightPositive = (summary.avgStrengthPercentChange ?: 0.0) > 0.0,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PerformanceKpiCard(
                label = "Working sets",
                value = summary.workingSetCount.toString(),
                percentChange = summary.workingSetPercentChange,
                supportingText = "${summary.totalReps} total reps",
                modifier = Modifier.weight(1f)
            )
            PerformanceKpiCard(
                label = "Workouts",
                value = summary.sessionCount.toString(),
                percentChange = summary.sessionCountPercentChange,
                supportingText = "${summary.trainingDaysCount} active days",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PerformanceKpiCard(
    label: String,
    value: String,
    percentChange: Double?,
    supportingText: String,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true,
    highlightPositive: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = KyneticTheme.extended.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = KyneticNumericTextStyles.metricLarge,
                    color = if (highlightPositive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (showBadge) {
                    PercentDeltaBadge(percentChange = percentChange)
                }
            }
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = KyneticTheme.extended.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WorkloadTimelineCard(
    buckets: List<PerformanceTimelineBucket>,
    selectedMetric: TrainingTrendMetric,
    weightUnit: WeightUnit,
    summary: PerformanceSummaryStats,
    onSelectMetric: (TrainingTrendMetric) -> Unit
) {
    val unitSuffix = weightUnit.name.lowercase()
    val chartPoints = remember(buckets, selectedMetric, weightUnit) {
        buckets.map { bucket ->
            val rawValue = when (selectedMetric) {
                TrainingTrendMetric.VOLUME -> WeightDisplayConverter.kgToDisplay(bucket.externalVolumeKg, weightUnit)
                TrainingTrendMetric.WORKING_SETS -> bucket.workingSetCount.toDouble()
                TrainingTrendMetric.REPS -> bucket.totalReps.toDouble()
            }
            val formatted = when (selectedMetric) {
                TrainingTrendMetric.VOLUME -> "${WeightDisplayConverter.formatWeight(bucket.externalVolumeKg, weightUnit)} $unitSuffix"
                TrainingTrendMetric.WORKING_SETS -> "${bucket.workingSetCount} sets"
                TrainingTrendMetric.REPS -> "${bucket.totalReps} reps"
            }
            val rangeTitle = if (bucket.startDateIso == bucket.endDateIso) {
                bucket.startDateIso
            } else {
                "${bucket.startDateIso} → ${bucket.endDateIso}"
            }
            PerformanceChartPoint(
                xLabel = bucket.label,
                value = rawValue,
                formattedValue = formatted,
                detailTitle = rangeTitle,
                detailSubtitle = "${bucket.sessionCount} sessions · ${bucket.workingSetCount} sets · ${bucket.totalReps} reps"
            )
        }
    }

    val periodPct = when (selectedMetric) {
        TrainingTrendMetric.VOLUME -> summary.volumePercentChange
        TrainingTrendMetric.WORKING_SETS -> summary.workingSetPercentChange
        TrainingTrendMetric.REPS -> summary.totalRepsPercentChange
    }

    // Also compute first active bucket -> latest active bucket % inside the chart window
    val activeBuckets = chartPoints.filter { it.value > 0.0 }
    val windowPct = if (activeBuckets.size >= 2) {
        PerformanceAnalyticsCalculator.percentChange(
            activeBuckets.first().value,
            activeBuckets.last().value
        )
    } else {
        null
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WORKLOAD OVER TIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                    Text(
                        text = if (buckets.any { it.startDateIso != it.endDateIso }) {
                            "Weekly training output"
                        } else {
                            "Session-by-session output"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                PercentDeltaBadge(percentChange = periodPct ?: windowPct)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedMetric == TrainingTrendMetric.VOLUME,
                        onClick = { onSelectMetric(TrainingTrendMetric.VOLUME) },
                        label = { Text("Volume ($unitSuffix)") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedMetric == TrainingTrendMetric.WORKING_SETS,
                        onClick = { onSelectMetric(TrainingTrendMetric.WORKING_SETS) },
                        label = { Text("Working Sets") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedMetric == TrainingTrendMetric.REPS,
                        onClick = { onSelectMetric(TrainingTrendMetric.REPS) },
                        label = { Text("Reps") }
                    )
                }
            }

            PerformanceBarChart(
                points = chartPoints,
                valueFormatter = { v -> formatCompactAxisValue(v) }
            )
        }
    }
}

@Composable
private fun ExerciseProgressionGraphCard(
    allExercises: List<ExerciseImprovementSummary>,
    selectedExercise: ExerciseImprovementSummary,
    selectedMetric: ExerciseProgressMetric,
    weightUnit: WeightUnit,
    onSelectExercise: (String) -> Unit,
    onSelectMetric: (ExerciseProgressMetric) -> Unit,
    onOpenExerciseDetail: () -> Unit
) {
    val unitSuffix = weightUnit.name.lowercase()
    val progress = metricProgressFor(selectedExercise, selectedMetric)
    val availableMetrics = remember(selectedExercise) {
        buildList {
            if (selectedExercise.estimatedOneRmProgress.latestValue != null) {
                add(ExerciseProgressMetric.ESTIMATED_ONE_RM to "Est. 1RM")
            }
            if (selectedExercise.maxLoadProgress.latestValue != null) {
                add(ExerciseProgressMetric.MAX_LOAD to "Max Load")
            }
            if (selectedExercise.volumeProgress.latestValue != null) {
                add(ExerciseProgressMetric.SESSION_VOLUME to "Volume")
            }
            if (selectedExercise.repsProgress.latestValue != null) {
                add(ExerciseProgressMetric.TOTAL_REPS to "Reps")
            }
        }
    }

    val chartPoints = remember(selectedExercise, selectedMetric, weightUnit) {
        val rawPoints = selectedExercise.points.mapNotNull { pt ->
            val rawKgOrCount = when (selectedMetric) {
                ExerciseProgressMetric.ESTIMATED_ONE_RM -> pt.estimatedOneRmKg
                ExerciseProgressMetric.MAX_LOAD -> pt.maxLoadKg
                ExerciseProgressMetric.SESSION_VOLUME -> pt.externalVolumeKg.takeIf { it > 0.0 }
                ExerciseProgressMetric.TOTAL_REPS -> pt.totalReps.takeIf { it > 0 }?.toDouble()
            } ?: return@mapNotNull null

            val displayVal = when (selectedMetric) {
                ExerciseProgressMetric.ESTIMATED_ONE_RM,
                ExerciseProgressMetric.MAX_LOAD,
                ExerciseProgressMetric.SESSION_VOLUME -> WeightDisplayConverter.kgToDisplay(rawKgOrCount, weightUnit)
                ExerciseProgressMetric.TOTAL_REPS -> rawKgOrCount
            }

            Triple(pt, rawKgOrCount, displayVal)
        }
        val baselineVal = rawPoints.firstOrNull()?.second ?: 0.0
        rawPoints.map { (pt, rawVal, displayVal) ->
            val formatted = formatMetricValue(rawVal, selectedMetric, weightUnit)
            val pctVsBase = if (rawPoints.size >= 2 && rawVal != baselineVal) {
                PerformanceAnalyticsCalculator.percentChange(baselineVal, rawVal)
            } else if (rawPoints.size >= 2 && pt != rawPoints.first().first) {
                0.0
            } else {
                null
            }
            val subtitle = buildString {
                append("${pt.completedWorkingSets} sets")
                pt.bestRepsAtMaxLoad?.let { append(" · best $it reps") }
                pt.variantName?.let { append(" · $it") }
            }
            PerformanceChartPoint(
                xLabel = pt.localDateIso.takeLast(5).replace('-', '/'),
                value = displayVal,
                formattedValue = formatted,
                detailTitle = pt.localDateIso,
                detailSubtitle = subtitle,
                percentVsBaseline = pctVsBase
            )
        }
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EXERCISE PROGRESSION",
                        style = MaterialTheme.typography.labelSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                    Text(
                        text = selectedExercise.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onOpenExerciseDetail) {
                    Text("Open detail")
                }
            }

            // Exercise selector chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    items = allExercises,
                    key = { it.exerciseId }
                ) { ex ->
                    val pctText = ex.primaryPercentChange?.let { " (${formatSignedPercent(it)})" }.orEmpty()
                    FilterChip(
                        selected = ex.exerciseId == selectedExercise.exerciseId,
                        onClick = { onSelectExercise(ex.exerciseId) },
                        label = {
                            Text(
                                text = "${ex.exerciseName}$pctText",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            // Metric toggle chips
            if (availableMetrics.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableMetrics) { (metric, label) ->
                        FilterChip(
                            selected = selectedMetric == metric,
                            onClick = { onSelectMetric(metric) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Baseline -> Latest summary strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = KyneticTheme.extended.elevatedSurface,
                border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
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
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val baseStr = progress.baselineValue?.let { formatMetricValue(it, selectedMetric, weightUnit) } ?: "—"
                        val latestStr = progress.latestValue?.let { formatMetricValue(it, selectedMetric, weightUnit) } ?: "—"
                        Text(
                            text = if (chartPoints.size >= 2) {
                                "$baseStr → $latestStr"
                            } else {
                                "Latest: $latestStr"
                            },
                            style = KyneticNumericTextStyles.metricLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val bestStr = progress.bestValue?.let { formatMetricValue(it, selectedMetric, weightUnit) } ?: "—"
                        val deltaStr = progress.absoluteDelta?.let {
                            formatSignedMetricDelta(it, selectedMetric, weightUnit)
                        }
                        Text(
                            text = buildString {
                                append("Best $bestStr")
                                if (deltaStr != null) append(" · Net $deltaStr")
                                append(" · ${selectedExercise.sessionCount} sessions")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PercentDeltaBadge(percentChange = progress.percentChange)
                }
            }

            if (selectedExercise.hasMixedVariants) {
                Text(
                    text = "Variant note: Includes multiple setup variants ($unitSuffix). Compare matching variants for strict lift parity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KyneticTheme.extended.secondaryText
                )
            }

            if (chartPoints.isNotEmpty()) {
                PerformanceLineChart(
                    points = chartPoints,
                    valueFormatter = { v -> formatCompactAxisValue(v) }
                )
                if (chartPoints.size == 1) {
                    Text(
                        text = "Log 1 more session of ${selectedExercise.exerciseName} to graph % progression over time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseImprovementRowCard(
    item: ExerciseImprovementSummary,
    isSelected: Boolean,
    weightUnit: WeightUnit,
    onClick: () -> Unit
) {
    val primaryProgress = metricProgressFor(item, item.primaryMetric)
    val metricLabel = when (item.primaryMetric) {
        ExerciseProgressMetric.ESTIMATED_ONE_RM -> "Est. 1RM"
        ExerciseProgressMetric.MAX_LOAD -> "Max load"
        ExerciseProgressMetric.SESSION_VOLUME -> "Volume"
        ExerciseProgressMetric.TOTAL_REPS -> "Reps"
    }
    val baseStr = primaryProgress.baselineValue?.let { formatMetricValue(it, item.primaryMetric, weightUnit) } ?: "—"
    val latestStr = primaryProgress.latestValue?.let { formatMetricValue(it, item.primaryMetric, weightUnit) } ?: "—"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                KyneticTheme.extended.hairlineBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.sessionCount >= 2 && item.firstDateIso != null && item.latestDateIso != null) {
                        "$metricLabel: $baseStr → $latestStr · ${item.sessionCount} sessions"
                    } else {
                        "$metricLabel: $latestStr · ${item.sessionCount} session"
                    },
                    style = KyneticNumericTextStyles.metricSmall,
                    color = KyneticTheme.extended.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            PercentDeltaBadge(percentChange = item.primaryPercentChange)
        }
    }
}

@Composable
private fun MuscleProgressSectionCard(
    muscles: List<MuscleProgressSummary>,
    comparisonLabel: String,
    onOpenMusclesClick: () -> Unit
) {
    val maxScore = (muscles.maxOfOrNull { it.currentExposureScore } ?: 1.0).coerceAtLeast(1.0)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MUSCLE WORKLOAD PROGRESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                    Text(
                        text = "Top targeted muscles ($comparisonLabel)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(onClick = onOpenMusclesClick) {
                    Text("3D Map")
                }
            }

            muscles.forEachIndexed { idx, muscle ->
                if (idx > 0) {
                    HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = muscle.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${muscle.currentSetCount} sets · ${formatScore(muscle.currentExposureScore)} idx")
                                    if (muscle.previousExposureScore > 0.0) {
                                        append(" (prev ${formatScore(muscle.previousExposureScore)})")
                                    }
                                },
                                style = KyneticNumericTextStyles.metricSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val nullBadgeLabel = if (muscle.previousExposureScore <= 0.0 && muscle.currentExposureScore > 0.0) {
                            "New"
                        } else {
                            "—"
                        }
                        PercentDeltaBadge(
                            percentChange = muscle.percentChange,
                            nullLabel = nullBadgeLabel
                        )
                    }

                    val fillFraction = (muscle.currentExposureScore / maxScore).toFloat().coerceIn(0.03f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(KyneticTheme.extended.elevatedSurface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

private fun metricProgressFor(
    exercise: ExerciseImprovementSummary,
    metric: ExerciseProgressMetric
): ExerciseMetricProgress = when (metric) {
    ExerciseProgressMetric.ESTIMATED_ONE_RM -> exercise.estimatedOneRmProgress
    ExerciseProgressMetric.MAX_LOAD -> exercise.maxLoadProgress
    ExerciseProgressMetric.SESSION_VOLUME -> exercise.volumeProgress
    ExerciseProgressMetric.TOTAL_REPS -> exercise.repsProgress
}

private fun formatMetricValue(
    value: Double,
    metric: ExerciseProgressMetric,
    weightUnit: WeightUnit
): String = when (metric) {
    ExerciseProgressMetric.ESTIMATED_ONE_RM,
    ExerciseProgressMetric.MAX_LOAD,
    ExerciseProgressMetric.SESSION_VOLUME ->
        "${WeightDisplayConverter.formatWeight(value, weightUnit)} ${weightUnit.name.lowercase()}"
    ExerciseProgressMetric.TOTAL_REPS -> "${value.roundToInt()} reps"
}

private fun formatSignedMetricDelta(
    delta: Double,
    metric: ExerciseProgressMetric,
    weightUnit: WeightUnit
): String = when (metric) {
    ExerciseProgressMetric.ESTIMATED_ONE_RM,
    ExerciseProgressMetric.MAX_LOAD,
    ExerciseProgressMetric.SESSION_VOLUME -> formatSignedWeightDelta(delta, weightUnit)
    ExerciseProgressMetric.TOTAL_REPS -> {
        val rounded = delta.roundToInt()
        if (rounded > 0) "+$rounded reps" else "$rounded reps"
    }
}

private fun formatSignedWeightDelta(deltaKg: Double, weightUnit: WeightUnit): String {
    val unitSuffix = weightUnit.name.lowercase()
    val sign = if (deltaKg > 0.0) "+" else if (deltaKg < 0.0) "-" else ""
    val formattedAbs = WeightDisplayConverter.formatWeight(abs(deltaKg), weightUnit)
    return "$sign$formattedAbs $unitSuffix"
}

private fun formatCompactAxisValue(value: Double): String {
    val absVal = abs(value)
    return when {
        absVal >= 100_000.0 -> String.format(Locale.US, "%.0fk", value / 1000.0)
        absVal >= 1_000.0 -> String.format(Locale.US, "%.1fk", value / 1000.0)
        absVal >= 100.0 -> value.roundToInt().toString()
        absVal % 1.0 == 0.0 -> value.roundToInt().toString()
        else -> String.format(Locale.US, "%.1f", value)
    }
}

private fun formatScore(score: Double): String =
    if (score % 1.0 == 0.0) score.roundToInt().toString() else String.format(Locale.US, "%.1f", score)

private fun timeframeLabel(timeframe: PerformanceTimeframe): String = when (timeframe) {
    PerformanceTimeframe.SEVEN_DAYS -> "7-day"
    PerformanceTimeframe.THIRTY_DAYS -> "30-day"
    PerformanceTimeframe.NINETY_DAYS -> "90-day"
    PerformanceTimeframe.ALL_TIME -> "All-time"
}
