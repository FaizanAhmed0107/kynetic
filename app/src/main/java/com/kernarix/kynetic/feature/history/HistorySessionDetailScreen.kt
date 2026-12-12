package com.kernarix.kynetic.feature.history

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.ConfirmActionDialog
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.ErrorState
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.MetricSummary
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.domain.WeightDisplayConverter
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry

@Composable
fun HistorySessionDetailRoute(
    onEditSession: (String) -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    onDuplicatedToActive: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistorySessionDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistorySessionDetailScreen(
        uiState = uiState,
        onEditSession = onEditSession,
        onOpenExerciseDetail = onOpenExerciseDetail,
        onDuplicateSession = { viewModel.onDuplicateSession(onDuplicatedToActive) },
        onDeleteSession = { viewModel.onDeleteSession(onDeleted) },
        onDismissError = viewModel::onDismissError,
        onBack = onDeleted,
        modifier = modifier
    )
}

@Composable
fun HistorySessionDetailScreen(
    uiState: HistorySessionDetailUiState,
    onEditSession: (String) -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    onDuplicateSession: () -> Unit,
    onDeleteSession: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val session = uiState.session
    val summary = uiState.summary
    if (session == null || summary == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            EmptyState(
                title = "Workout not found",
                description = "This completed workout may have been deleted.",
                actionLabel = "Back to history",
                onActionClick = onBack
            )
        }
        return
    }

    val unit = uiState.weightUnit
    val unitSuffix = unit.name.lowercase()
    val durationMinutes = session.endedAtEpochMillis?.let { ended ->
        val diff = ((ended - session.startedAtEpochMillis) / 60_000L).toInt()
        if (diff > 0) "${diff}m" else null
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
            item(key = "detail-error") {
                ErrorState(
                    title = "Action failed",
                    message = error,
                    onRetry = onDismissError
                )
            }
        }

        item(key = "detail-header") {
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
                            text = summary.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        KyneticTagChip(label = session.localDateIso)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricSummary(
                            label = "Sets · Segments",
                            value = "${summary.completedSetCount} · ${summary.totalSegmentCount}",
                            supportingText = durationMinutes?.let { "Duration $it" } ?: "Duration unrecorded",
                            modifier = Modifier.weight(1f)
                        )
                        MetricSummary(
                            label = "Volume ($unitSuffix)",
                            value = WeightDisplayConverter.formatWeight(summary.externalVolumeKg, unit),
                            supportingText = "${summary.exerciseCount} exercises",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (session.notes.isNotBlank()) {
                        Text(
                            text = session.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }

                    if (uiState.hasNonExternalSegments) {
                        Text(
                            text = "Bodyweight, assisted, and timed segments are excluded from external volume load.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                }
            }
        }

        item(key = "detail-actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onEditSession(session.id) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = onDuplicateSession,
                        modifier = Modifier
                            .weight(1.2f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Duplicate")
                    }
                }
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete workout", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item(key = "entries-header") {
            SectionHeader(title = "Performed exercises")
        }

        items(
            items = session.entries,
            key = { it.id }
        ) { entry ->
            HistoryEntryBreakdownCard(
                entry = entry,
                weightUnit = unit,
                onOpenExerciseDetail = { onOpenExerciseDetail(entry.exerciseId) }
            )
        }
    }

    if (showDeleteDialog) {
        ConfirmActionDialog(
            title = "Delete completed workout?",
            message = "Permanently remove \"${summary.name}\" (${session.localDateIso}) from workout history?",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteDialog = false
                onDeleteSession()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun HistoryEntryBreakdownCard(
    entry: WorkoutExerciseEntry,
    weightUnit: WeightUnit,
    onOpenExerciseDetail: () -> Unit
) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.exerciseNameSnapshot,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    entry.variantNameSnapshot?.let { variant ->
                        Text(
                            text = variant,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenExerciseDetail,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Open ${entry.exerciseNameSnapshot} details"
                    )
                }
            }

            if (entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }

            entry.sets.forEachIndexed { idx, set ->
                if (idx > 0) {
                    HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)
                }
                HistorySetBreakdownRow(set = set, weightUnit = weightUnit)
            }
        }
    }
}

@Composable
private fun HistorySetBreakdownRow(
    set: PerformedSet,
    weightUnit: WeightUnit
) {
    val unitSuffix = weightUnit.name.lowercase()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${set.setNumber}",
                    style = KyneticNumericTextStyles.metricSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                KyneticTagChip(
                    label = if (set.setType == SetType.DROP) "Drop (${set.segments.size} seg)" else set.setType.name,
                    emphasized = set.isCompleted
                )
            }
            val meta = buildList {
                if (!set.isCompleted) add("Uncompleted")
                set.rpe?.let { add("RPE $it") }
                set.rir?.let { add("RIR $it") }
                if (set.isFailure) add("Failure")
            }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        }

        set.segments.forEach { seg ->
            val segText = buildString {
                if (set.segments.size > 1) {
                    append("Seg ${seg.segmentIndex + 1}: ")
                }
                when (seg.loadKind) {
                    LoadKind.EXTERNAL_LOAD -> {
                        val loadStr = seg.loadKg?.let { "${WeightDisplayConverter.formatWeight(it, weightUnit)} $unitSuffix" } ?: "—"
                        append(loadStr)
                    }
                    LoadKind.BODYWEIGHT -> {
                        append(
                            seg.loadKg?.let {
                                "BW + ${WeightDisplayConverter.formatWeight(it, weightUnit)} $unitSuffix"
                            } ?: "Bodyweight"
                        )
                    }
                    LoadKind.ASSISTED -> {
                        append(
                            seg.assistanceKg?.let {
                                "Assisted -${WeightDisplayConverter.formatWeight(it, weightUnit)} $unitSuffix"
                            } ?: "Assisted"
                        )
                    }
                    LoadKind.NO_LOAD -> {
                        append(seg.durationSeconds?.let { "${it}s" } ?: "Timed")
                    }
                }
                seg.reps?.let { append(" × $it reps") }
            }
            Text(
                text = segText,
                style = KyneticNumericTextStyles.metricMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
