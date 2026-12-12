package com.kernarix.kynetic.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WeightUnit
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SetEntryRow(
    set: PerformedSet,
    weightUnit: WeightUnit,
    formatWeightDisplay: (Double) -> String,
    parseDisplayWeightToKg: (Double) -> Double,
    stepIncrementLabel: String,
    onStepWeight: (segment: SetSegment, deltaSteps: Int) -> Unit,
    onUpdateSegment: (
        segmentId: String,
        loadKg: Double?,
        loadKind: LoadKind,
        reps: Int?,
        durationSeconds: Int?,
        assistanceKg: Double?,
        side: ExecutionSide,
        notes: String
    ) -> Unit,
    onAddDropSegment: () -> Unit,
    onRemoveSegment: (segmentId: String) -> Unit,
    onMoveSegment: (segmentId: String, moveUp: Boolean) -> Unit,
    onUpdateSet: (
        setType: SetType,
        isCompleted: Boolean,
        rpe: Double?,
        rir: Int?,
        isFailure: Boolean,
        notes: String
    ) -> Unit,
    onDuplicateSet: () -> Unit,
    onDeleteSet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var detailsExpanded by rememberSaveable(set.id) { mutableStateOf(false) }
    var showSetTypeMenu by remember { mutableStateOf(false) }

    val borderColor = if (set.isCompleted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        KyneticTheme.extended.hairlineBorder
    }

    val containerColor = if (set.isCompleted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
    } else {
        KyneticTheme.extended.elevatedSurface.copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row: Set number, SetType chip, optional RPE summary, details toggle, completion button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#${set.setNumber}",
                        style = KyneticNumericTextStyles.metricMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Box {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showSetTypeMenu = true },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = setTypeLabel(set.setType),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (set.setType == SetType.WARMUP) {
                                        KyneticTheme.extended.secondaryText
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ExpandMore,
                                    contentDescription = "Change set type",
                                    modifier = Modifier.size(14.dp),
                                    tint = KyneticTheme.extended.secondaryText
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSetTypeMenu,
                            onDismissRequest = { showSetTypeMenu = false }
                        ) {
                            SetType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(setTypeLabel(type)) },
                                    onClick = {
                                        showSetTypeMenu = false
                                        onUpdateSet(
                                            type,
                                            set.isCompleted,
                                            set.rpe,
                                            set.rir,
                                            set.isFailure,
                                            set.notes
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (set.segments.size > 1) {
                        KyneticTagChip(
                            label = "${set.segments.size} segments",
                            emphasized = true
                        )
                    }

                    val setRpe = set.rpe
                    val setRir = set.rir
                    if (setRpe != null) {
                        Text(
                            text = "RPE ${formatDecimal(setRpe)}",
                            style = KyneticNumericTextStyles.metricSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                    } else if (setRir != null) {
                        Text(
                            text = "RIR $setRir",
                            style = KyneticNumericTextStyles.metricSmall,
                            color = KyneticTheme.extended.secondaryText
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { detailsExpanded = !detailsExpanded },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics {
                                contentDescription = if (detailsExpanded) {
                                    "Hide set ${set.setNumber} effort and actions"
                                } else {
                                    "Show set ${set.setNumber} effort and actions"
                                }
                            }
                    ) {
                        Icon(
                            imageVector = if (detailsExpanded) {
                                Icons.Outlined.ExpandLess
                            } else {
                                Icons.Outlined.ExpandMore
                            },
                            contentDescription = null,
                            tint = KyneticTheme.extended.secondaryText
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                role = Role.Checkbox,
                                onClick = {
                                    onUpdateSet(
                                        set.setType,
                                        !set.isCompleted,
                                        set.rpe,
                                        set.rir,
                                        set.isFailure,
                                        set.notes
                                    )
                                }
                            )
                            .semantics {
                                contentDescription = if (set.isCompleted) {
                                    "Mark set ${set.setNumber} incomplete"
                                } else {
                                    "Complete set ${set.setNumber}"
                                }
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = if (set.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (set.isCompleted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                KyneticTheme.extended.hairlineBorder
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = if (set.isCompleted) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    KyneticTheme.extended.secondaryText
                                }
                            )
                        }
                    }
                }
            }

            // Nested segment list inside this single logical set
            set.segments.forEachIndexed { index, segment ->
                if (index > 0) {
                    HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)
                }
                SetSegmentEditor(
                    segment = segment,
                    totalSegments = set.segments.size,
                    weightUnit = weightUnit,
                    formatWeightDisplay = formatWeightDisplay,
                    parseDisplayWeightToKg = parseDisplayWeightToKg,
                    stepIncrementLabel = stepIncrementLabel,
                    onStepWeight = { delta -> onStepWeight(segment, delta) },
                    onUpdateSegment = { loadKg, loadKind, reps, durationSeconds, assistanceKg, side ->
                        onUpdateSegment(
                            segment.id,
                            loadKg,
                            loadKind,
                            reps,
                            durationSeconds,
                            assistanceKg,
                            side,
                            segment.notes
                        )
                    },
                    onMoveUp = { onMoveSegment(segment.id, true) },
                    onMoveDown = { onMoveSegment(segment.id, false) },
                    onRemove = { onRemoveSegment(segment.id) }
                )
            }

            // Action row distinguishing adding a nested drop segment from adding a new set
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onAddDropSegment,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Add drop segment")
                }

                if (set.isFailure) {
                    KyneticTagChip(label = "To failure", emphasized = true)
                }
            }

            // Optional RPE/RIR & set actions (collapsed by default)
            AnimatedVisibility(visible = detailsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)

                    var rpeText by remember(set.id, set.rpe) {
                        mutableStateOf(set.rpe?.let(::formatDecimal).orEmpty())
                    }
                    var rirText by remember(set.id, set.rir) {
                        mutableStateOf(set.rir?.toString().orEmpty())
                    }
                    var notesText by remember(set.id, set.notes) {
                        mutableStateOf(set.notes)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rpeText,
                            onValueChange = { input ->
                                rpeText = input
                                val parsed = input.toDoubleOrNull()
                                if (input.isBlank()) {
                                    onUpdateSet(set.setType, set.isCompleted, null, set.rir, set.isFailure, notesText)
                                } else if (parsed != null && parsed in 1.0..10.0) {
                                    onUpdateSet(set.setType, set.isCompleted, parsed, set.rir, set.isFailure, notesText)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("RPE (1–10)") },
                            textStyle = KyneticNumericTextStyles.metricSmall,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = rirText,
                            onValueChange = { input ->
                                rirText = input
                                val parsed = input.toIntOrNull()
                                if (input.isBlank()) {
                                    onUpdateSet(set.setType, set.isCompleted, set.rpe, null, set.isFailure, notesText)
                                } else if (parsed != null && parsed in 0..10) {
                                    onUpdateSet(set.setType, set.isCompleted, set.rpe, parsed, set.isFailure, notesText)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("RIR (0–10)") },
                            textStyle = KyneticNumericTextStyles.metricSmall,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = set.isFailure,
                            onClick = {
                                onUpdateSet(
                                    set.setType,
                                    set.isCompleted,
                                    set.rpe,
                                    set.rir,
                                    !set.isFailure,
                                    notesText
                                )
                            },
                            label = { Text("Failure") }
                        )
                        OutlinedButton(
                            onClick = onDuplicateSet,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Duplicate set")
                        }
                        OutlinedButton(
                            onClick = onDeleteSet,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { input ->
                            notesText = input
                            onUpdateSet(set.setType, set.isCompleted, set.rpe, set.rir, set.isFailure, input)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Set note (optional)") }
                    )
                }
            }
        }
    }
}

@Composable
fun SetSegmentEditor(
    segment: SetSegment,
    totalSegments: Int,
    weightUnit: WeightUnit,
    formatWeightDisplay: (Double) -> String,
    parseDisplayWeightToKg: (Double) -> Double,
    stepIncrementLabel: String,
    onStepWeight: (deltaSteps: Int) -> Unit,
    onUpdateSegment: (
        loadKg: Double?,
        loadKind: LoadKind,
        reps: Int?,
        durationSeconds: Int?,
        assistanceKg: Double?,
        side: ExecutionSide
    ) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var loadText by remember(segment.id) {
        mutableStateOf(segment.loadKg?.let(formatWeightDisplay).orEmpty())
    }
    var repsText by remember(segment.id) {
        mutableStateOf(segment.reps?.toString().orEmpty())
    }
    var durationText by remember(segment.id) {
        mutableStateOf(segment.durationSeconds?.toString().orEmpty())
    }
    var assistanceText by remember(segment.id) {
        mutableStateOf(segment.assistanceKg?.let(formatWeightDisplay).orEmpty())
    }
    var showLoadKindMenu by remember { mutableStateOf(false) }

    LaunchedEffect(segment.loadKg, weightUnit) {
        val currentLoadKg = segment.loadKg
        val formatted = currentLoadKg?.let(formatWeightDisplay).orEmpty()
        val parsedExisting = loadText.toDoubleOrNull()?.let(parseDisplayWeightToKg)
        val differsSignificantly = currentLoadKg != null &&
            (parsedExisting == null || kotlin.math.abs(parsedExisting - currentLoadKg) > 0.05)
        if (currentLoadKg == null && loadText.isNotEmpty() && parsedExisting != null) {
            loadText = ""
        } else if (differsSignificantly) {
            loadText = formatted
        }
    }

    LaunchedEffect(segment.reps) {
        val target = segment.reps?.toString().orEmpty()
        if (repsText.toIntOrNull() != segment.reps) {
            repsText = target
        }
    }

    LaunchedEffect(segment.durationSeconds) {
        val target = segment.durationSeconds?.toString().orEmpty()
        if (durationText.toIntOrNull() != segment.durationSeconds) {
            durationText = target
        }
    }

    LaunchedEffect(segment.assistanceKg, weightUnit) {
        val currentAssistanceKg = segment.assistanceKg
        val formatted = currentAssistanceKg?.let(formatWeightDisplay).orEmpty()
        val parsedExisting = assistanceText.toDoubleOrNull()?.let(parseDisplayWeightToKg)
        if (currentAssistanceKg != null && (parsedExisting == null || kotlin.math.abs(parsedExisting - currentAssistanceKg) > 0.05)) {
            assistanceText = formatted
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (totalSegments > 1 || segment.loadKind != LoadKind.EXTERNAL_LOAD) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (totalSegments > 1) {
                        Text(
                            text = "SEG ${segment.segmentIndex + 1}",
                            style = KyneticNumericTextStyles.metricSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box(
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { showLoadKindMenu = true },
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = loadKindLabel(segment.loadKind),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KyneticTheme.extended.secondaryText
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showLoadKindMenu,
                            onDismissRequest = { showLoadKindMenu = false }
                        ) {
                            LoadKind.entries.forEach { kind ->
                                DropdownMenuItem(
                                    text = { Text(loadKindLabel(kind)) },
                                    onClick = {
                                        showLoadKindMenu = false
                                        val nextLoad = if (kind == LoadKind.EXTERNAL_LOAD || kind == LoadKind.BODYWEIGHT) {
                                            segment.loadKg
                                        } else {
                                            null
                                        }
                                        val nextAssist = if (kind == LoadKind.ASSISTED) segment.assistanceKg else null
                                        onUpdateSegment(
                                            nextLoad,
                                            kind,
                                            segment.reps,
                                            segment.durationSeconds,
                                            nextAssist,
                                            segment.side
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                if (totalSegments > 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = segment.segmentIndex > 0,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowUpward,
                                contentDescription = "Move segment up",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = segment.segmentIndex < totalSegments - 1,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDownward,
                                contentDescription = "Move segment down",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remove segment ${segment.segmentIndex + 1}",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Primary gym-floor numeric row: Load stepper + Load field + Reps / Duration
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (segment.loadKind) {
                LoadKind.EXTERNAL_LOAD, LoadKind.BODYWEIGHT -> {
                    val unitLabel = weightUnit.name.lowercase()
                    val fieldLabel = if (segment.loadKind == LoadKind.BODYWEIGHT) "+Load ($unitLabel)" else "Load ($unitLabel)"

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = { onStepWeight(-1) })
                            .semantics { contentDescription = "Decrease load by $stepIncrementLabel" },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = loadText,
                        onValueChange = { input ->
                            loadText = input
                            if (input.isBlank()) {
                                onUpdateSegment(
                                    null,
                                    segment.loadKind,
                                    segment.reps,
                                    segment.durationSeconds,
                                    segment.assistanceKg,
                                    segment.side
                                )
                            } else {
                                val parsed = input.toDoubleOrNull()
                                if (parsed != null && parsed >= 0.0) {
                                    onUpdateSegment(
                                        parseDisplayWeightToKg(parsed),
                                        segment.loadKind,
                                        segment.reps,
                                        segment.durationSeconds,
                                        segment.assistanceKg,
                                        segment.side
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1.1f),
                        singleLine = true,
                        label = { Text(fieldLabel) },
                        placeholder = {
                            if (segment.loadKind == LoadKind.BODYWEIGHT) Text("BW") else Text("0")
                        },
                        textStyle = KyneticNumericTextStyles.metricMedium.copy(textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = { onStepWeight(1) })
                            .semantics { contentDescription = "Increase load by $stepIncrementLabel" },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                LoadKind.ASSISTED -> {
                    OutlinedTextField(
                        value = assistanceText,
                        onValueChange = { input ->
                            assistanceText = input
                            if (input.isBlank()) {
                                onUpdateSegment(null, segment.loadKind, segment.reps, segment.durationSeconds, null, segment.side)
                            } else {
                                val parsed = input.toDoubleOrNull()
                                if (parsed != null && parsed >= 0.0) {
                                    onUpdateSegment(
                                        null,
                                        segment.loadKind,
                                        segment.reps,
                                        segment.durationSeconds,
                                        parseDisplayWeightToKg(parsed),
                                        segment.side
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1.3f),
                        singleLine = true,
                        label = { Text("Assist (${weightUnit.name.lowercase()})") },
                        textStyle = KyneticNumericTextStyles.metricMedium.copy(textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                LoadKind.NO_LOAD -> {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { input ->
                            durationText = input
                            if (input.isBlank()) {
                                onUpdateSegment(null, segment.loadKind, segment.reps, null, null, segment.side)
                            } else {
                                val parsed = input.toIntOrNull()
                                if (parsed != null && parsed >= 0) {
                                    onUpdateSegment(null, segment.loadKind, segment.reps, parsed, null, segment.side)
                                }
                            }
                        },
                        modifier = Modifier.weight(1.3f),
                        singleLine = true,
                        label = { Text("Sec") },
                        textStyle = KyneticNumericTextStyles.metricMedium.copy(textAlign = TextAlign.End),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            OutlinedTextField(
                value = repsText,
                onValueChange = { input ->
                    repsText = input
                    if (input.isBlank()) {
                        onUpdateSegment(
                            segment.loadKg,
                            segment.loadKind,
                            null,
                            segment.durationSeconds,
                            segment.assistanceKg,
                            segment.side
                        )
                    } else {
                        val parsed = input.toIntOrNull()
                        if (parsed != null && parsed >= 0) {
                            onUpdateSegment(
                                segment.loadKg,
                                segment.loadKind,
                                parsed,
                                segment.durationSeconds,
                                segment.assistanceKg,
                                segment.side
                            )
                        }
                    }
                },
                modifier = Modifier.weight(0.85f),
                singleLine = true,
                label = { Text("Reps") },
                textStyle = KyneticNumericTextStyles.metricMedium.copy(textAlign = TextAlign.End),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        // Compact link to switch LoadKind inline even on single-segment sets
        if (totalSegments == 1 && segment.loadKind == LoadKind.EXTERNAL_LOAD) {
            Box(
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "Load mode: ${loadKindLabel(segment.loadKind)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = KyneticTheme.extended.secondaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { showLoadKindMenu = true }
                        .padding(horizontal = 4.dp, vertical = 14.dp)
                )
                DropdownMenu(
                    expanded = showLoadKindMenu,
                    onDismissRequest = { showLoadKindMenu = false }
                ) {
                    LoadKind.entries.forEach { kind ->
                        DropdownMenuItem(
                            text = { Text(loadKindLabel(kind)) },
                            onClick = {
                                showLoadKindMenu = false
                                onUpdateSegment(
                                    if (kind == LoadKind.EXTERNAL_LOAD || kind == LoadKind.BODYWEIGHT) segment.loadKg else null,
                                    kind,
                                    segment.reps,
                                    segment.durationSeconds,
                                    if (kind == LoadKind.ASSISTED) segment.assistanceKg else null,
                                    segment.side
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RestTimerBar(
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    onTogglePause: () -> Unit,
    onAdjustSeconds: (Int) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = KyneticTheme.extended.elevatedSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (remainingSeconds == 0) "REST COMPLETE" else "REST TIMER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formatClockSeconds(remainingSeconds),
                        style = KyneticNumericTextStyles.metricLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isRunning) "Pause rest timer" else "Resume rest timer"
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss rest timer"
                        )
                    }
                }
            }

            val progress = if (totalSeconds > 0) {
                (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(KyneticTheme.extended.hairlineBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(onClick = { onAdjustSeconds(-15) }) {
                    Text("-15s")
                }
                TextButton(onClick = { onAdjustSeconds(15) }) {
                    Text("+15s")
                }
                listOf(60, 90, 120, 180).forEach { preset ->
                    FilterChip(
                        selected = totalSeconds == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text("${preset}s") }
                    )
                }
            }
        }
    }
}

fun formatClockSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

private fun setTypeLabel(type: SetType): String = when (type) {
    SetType.WARMUP -> "Warm-up"
    SetType.WORKING -> "Working"
    SetType.DROP -> "Drop set"
    SetType.REST_PAUSE -> "Rest-pause"
    SetType.CLUSTER -> "Cluster"
    SetType.FAILURE -> "Failure"
    SetType.ASSISTED -> "Assisted"
    SetType.BODYWEIGHT -> "Bodyweight"
    SetType.TIMED -> "Timed"
    SetType.OTHER -> "Other"
}

private fun loadKindLabel(kind: LoadKind): String = when (kind) {
    LoadKind.EXTERNAL_LOAD -> "External"
    LoadKind.BODYWEIGHT -> "Bodyweight"
    LoadKind.ASSISTED -> "Assisted"
    LoadKind.NO_LOAD -> "Timed / No load"
}

private fun formatDecimal(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
