package com.kernarix.kynetic.feature.workout

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.ConfirmActionDialog
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.ErrorState
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.MetricSummary
import com.kernarix.kynetic.core.designsystem.component.RestTimerBar
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.component.SetEntryRow
import com.kernarix.kynetic.core.designsystem.component.formatClockSeconds
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.domain.WeightDisplayConverter
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseVariant
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import kotlinx.coroutines.delay

@Composable
fun WorkoutRoute(
    onOpenExerciseDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutScreen(
        uiState = uiState,
        onStartWorkout = viewModel::onStartWorkout,
        onUpdateSessionMetadata = viewModel::onUpdateSessionMetadata,
        onPickerQueryChange = viewModel::onPickerQueryChange,
        onPickerMuscleGroupSelected = viewModel::onPickerMuscleGroupSelected,
        onPickerToggleFavoritesOnly = viewModel::onPickerToggleFavoritesOnly,
        onPickerClearFilters = viewModel::onPickerClearFilters,
        onAddExercise = viewModel::onAddExercise,
        onRemoveExercise = viewModel::onRemoveExercise,
        onMoveExercise = viewModel::onMoveExercise,
        onSelectVariant = viewModel::onSelectVariant,
        onUpdateEntryNotes = viewModel::onUpdateEntryNotes,
        onAddSet = viewModel::onAddSet,
        onDuplicateSet = viewModel::onDuplicateSet,
        onDeleteSet = viewModel::onDeleteSet,
        onUpdateSet = viewModel::onUpdateSet,
        onApplyPreviousSetSuggestion = viewModel::onApplyPreviousSetSuggestion,
        onAddDropSegment = viewModel::onAddDropSegment,
        onUpdateSegment = viewModel::onUpdateSegment,
        onStepSegmentWeight = viewModel::onStepSegmentWeight,
        onRemoveSegment = viewModel::onRemoveSegment,
        onMoveSegment = viewModel::onMoveSegment,
        onFinishWorkout = { viewModel.onFinishWorkout() },
        onAbandonWorkout = viewModel::onAbandonWorkout,
        onOpenRestTimer = viewModel::onOpenRestTimer,
        onToggleRestTimerPause = viewModel::onToggleRestTimerPause,
        onAdjustRestTimer = viewModel::onAdjustRestTimer,
        onSelectRestPreset = viewModel::onSelectRestPreset,
        onDismissRestTimer = viewModel::onDismissRestTimer,
        onDismissError = viewModel::onDismissError,
        onOpenExerciseDetail = onOpenExerciseDetail,
        onDoneEditing = onBack ?: {},
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    uiState: WorkoutUiState,
    onStartWorkout: (String?) -> Unit,
    onUpdateSessionMetadata: (String?, String) -> Unit,
    onPickerQueryChange: (String) -> Unit,
    onPickerMuscleGroupSelected: (String?) -> Unit,
    onPickerToggleFavoritesOnly: () -> Unit,
    onPickerClearFilters: () -> Unit,
    onAddExercise: (String) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onMoveExercise: (String, Boolean) -> Unit,
    onSelectVariant: (String, String?) -> Unit,
    onUpdateEntryNotes: (String, String) -> Unit,
    onAddSet: (String) -> Unit,
    onDuplicateSet: (String) -> Unit,
    onDeleteSet: (String) -> Unit,
    onUpdateSet: (
        entryRestTargetSeconds: Int?,
        previousSet: PerformedSet,
        setType: SetType,
        isCompleted: Boolean,
        rpe: Double?,
        rir: Int?,
        isFailure: Boolean,
        notes: String
    ) -> Unit,
    onApplyPreviousSetSuggestion: (String, PerformedSet) -> Unit,
    onAddDropSegment: (String) -> Unit,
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
    onStepSegmentWeight: (SetSegment, Int) -> Unit,
    onRemoveSegment: (String) -> Unit,
    onMoveSegment: (String, String, Boolean) -> Unit,
    onFinishWorkout: () -> Unit,
    onAbandonWorkout: () -> Unit,
    onOpenRestTimer: () -> Unit,
    onToggleRestTimerPause: () -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onSelectRestPreset: (Int) -> Unit,
    onDismissRestTimer: () -> Unit,
    onDismissError: () -> Unit,
    onOpenExerciseDetail: (String) -> Unit,
    onDoneEditing: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    var showAbandonDialog by rememberSaveable { mutableStateOf(false) }
    var pendingRemoveEntry by remember { mutableStateOf<WorkoutExerciseEntry?>(null) }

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
    if (session == null) {
        IdleWorkoutView(
            isEditMode = uiState.isEditMode,
            onStartWorkout = onStartWorkout,
            onDoneEditing = onDoneEditing,
            modifier = modifier
        )
        return
    }

    val unit = uiState.weightUnit
    val stepIncrementLabel = "${WeightDisplayConverter.formatWeight(WeightDisplayConverter.displayToKg(WeightDisplayConverter.stepIncrementDisplay(unit), unit), unit)} ${unit.name.lowercase()}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val error = uiState.errorMessage
        if (error != null) {
            Spacer(modifier = Modifier.height(4.dp))
            ErrorState(
                title = "Workout action failed",
                message = error,
                onRetry = onDismissError
            )
        }

        AnimatedVisibility(visible = uiState.restTimer.isVisible) {
            RestTimerBar(
                remainingSeconds = uiState.restTimer.remainingSeconds,
                totalSeconds = uiState.restTimer.totalSeconds,
                isRunning = uiState.restTimer.isRunning,
                onTogglePause = onToggleRestTimerPause,
                onAdjustSeconds = onAdjustRestTimer,
                onSelectPreset = onSelectRestPreset,
                onDismiss = onDismissRestTimer,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "session-header") {
                SessionHeaderCard(
                    session = session,
                    summary = uiState.summary,
                    weightUnit = unit,
                    isEditMode = uiState.isEditMode,
                    showRestTimerButton = !uiState.restTimer.isVisible && !uiState.isEditMode,
                    onUpdateSessionMetadata = onUpdateSessionMetadata,
                    onOpenRestTimer = onOpenRestTimer
                )
            }

            if (session.entries.isEmpty()) {
                item(key = "empty-entries") {
                    EmptyState(
                        title = "No exercises added yet",
                        description = "Add an exercise from the local library to start logging sets and drop segments.",
                        actionLabel = "Add Exercise",
                        onActionClick = { showExercisePicker = true }
                    )
                }
            } else {
                items(
                    items = session.entries,
                    key = { it.id }
                ) { entry ->
                    ExerciseEntryCard(
                        entry = entry,
                        totalEntries = session.entries.size,
                        weightUnit = unit,
                        stepIncrementLabel = stepIncrementLabel,
                        variants = uiState.variantsByExercise[entry.exerciseId].orEmpty(),
                        previousPerformance = uiState.previousPerformanceByExercise[entry.exerciseId],
                        onMoveUp = { onMoveExercise(entry.id, true) },
                        onMoveDown = { onMoveExercise(entry.id, false) },
                        onSelectVariant = { variantId -> onSelectVariant(entry.id, variantId) },
                        onUpdateEntryNotes = { notes -> onUpdateEntryNotes(entry.id, notes) },
                        onOpenExerciseDetail = { onOpenExerciseDetail(entry.exerciseId) },
                        onRequestRemoveEntry = { pendingRemoveEntry = entry },
                        onAddSet = { onAddSet(entry.id) },
                        onDuplicateSet = onDuplicateSet,
                        onDeleteSet = onDeleteSet,
                        onUpdateSet = { set, setType, isCompleted, rpe, rir, isFailure, notes ->
                            onUpdateSet(
                                entry.restTargetSeconds,
                                set,
                                setType,
                                isCompleted,
                                rpe,
                                rir,
                                isFailure,
                                notes
                            )
                        },
                        onApplyPreviousSetSuggestion = onApplyPreviousSetSuggestion,
                        onAddDropSegment = onAddDropSegment,
                        onUpdateSegment = onUpdateSegment,
                        onStepSegmentWeight = onStepSegmentWeight,
                        onRemoveSegment = onRemoveSegment,
                        onMoveSegment = onMoveSegment
                    )
                }
            }

            item(key = "session-actions") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showExercisePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Exercise")
                    }

                    if (!uiState.isEditMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showAbandonDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = "Abandon",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Button(
                                onClick = { showFinishDialog = true },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Finish Workout")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDoneEditing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Done Editing")
                        }
                    }
                }
            }
        }
    }

    if (showExercisePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExercisePicker = false },
            sheetState = sheetState
        ) {
            ExercisePickerSheetContent(
                uiState = uiState,
                onQueryChange = onPickerQueryChange,
                onMuscleGroupSelected = onPickerMuscleGroupSelected,
                onToggleFavoritesOnly = onPickerToggleFavoritesOnly,
                onClearFilters = onPickerClearFilters,
                onSelectExercise = { exerciseId ->
                    onAddExercise(exerciseId)
                    showExercisePicker = false
                }
            )
        }
    }

    val entryToDelete = pendingRemoveEntry
    if (entryToDelete != null) {
        ConfirmActionDialog(
            title = "Remove exercise?",
            message = "Remove ${entryToDelete.exerciseNameSnapshot} and its sets from this workout?",
            confirmLabel = "Remove",
            onConfirm = {
                onRemoveExercise(entryToDelete.id)
                pendingRemoveEntry = null
            },
            onDismiss = { pendingRemoveEntry = null }
        )
    }

    if (showFinishDialog) {
        val completedSets = uiState.summary?.completedSetCount ?: 0
        val totalSets = session.entries.sumOf { it.sets.size }
        val incompleteSets = (totalSets - completedSets).coerceAtLeast(0)
        val message = if (incompleteSets > 0) {
            "You have $completedSets completed sets and $incompleteSets uncompleted sets. Uncompleted sets do not count toward training exposure."
        } else {
            "Complete this workout with $completedSets logged sets across ${session.entries.size} exercises?"
        }
        ConfirmActionDialog(
            title = "Finish workout?",
            message = message,
            confirmLabel = "Finish",
            onConfirm = {
                showFinishDialog = false
                onFinishWorkout()
            },
            onDismiss = { showFinishDialog = false }
        )
    }

    if (showAbandonDialog) {
        ConfirmActionDialog(
            title = "Abandon active workout?",
            message = "This discards the active workout and its exercises without saving them to history or device storage.",
            confirmLabel = "Abandon",
            onConfirm = {
                showAbandonDialog = false
                onAbandonWorkout()
            },
            onDismiss = { showAbandonDialog = false }
        )
    }
}

@Composable
private fun IdleWorkoutView(
    isEditMode: Boolean,
    onStartWorkout: (String?) -> Unit,
    onDoneEditing: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isEditMode) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            EmptyState(
                title = "Workout not found",
                description = "This workout session could not be loaded.",
                actionLabel = "Go back",
                onActionClick = onDoneEditing
            )
        }
        return
    }

    var sessionTitle by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "New workout session")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Offline autosave enabled",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Every exercise, set, drop segment, and note is saved immediately to the local database so an interrupted session resumes intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                OutlinedTextField(
                    value = sessionTitle,
                    onValueChange = { sessionTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Workout name (optional)") },
                    placeholder = { Text("e.g., Upper A, Push, Lower") }
                )
                Button(
                    onClick = { onStartWorkout(sessionTitle.takeIf { it.isNotBlank() }) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Start Workout")
                }
            }
        }
    }
}

@Composable
private fun SessionHeaderCard(
    session: WorkoutSession,
    summary: WorkoutSessionSummary?,
    weightUnit: WeightUnit,
    isEditMode: Boolean,
    showRestTimerButton: Boolean,
    onUpdateSessionMetadata: (String?, String) -> Unit,
    onOpenRestTimer: () -> Unit
) {
    var nameDraft by remember(session.id) { mutableStateOf(session.name.orEmpty()) }
    var notesDraft by remember(session.id) { mutableStateOf(session.notes) }
    var notesExpanded by rememberSaveable(session.id) { mutableStateOf(false) }

    LaunchedEffect(session.name) {
        val incoming = session.name.orEmpty()
        if (incoming != nameDraft && nameDraft.trim() != incoming) {
            nameDraft = incoming
        }
    }

    LaunchedEffect(session.notes) {
        if (session.notes != notesDraft) {
            notesDraft = session.notes
        }
    }

    LaunchedEffect(nameDraft, notesDraft) {
        val currentName = session.name.orEmpty()
        if (nameDraft.trim() != currentName || notesDraft != session.notes) {
            delay(400L)
            onUpdateSessionMetadata(nameDraft, notesDraft)
        }
    }

    var nowMillis by remember(session.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.id, session.status) {
        if (session.status == WorkoutSessionStatus.IN_PROGRESS) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val elapsedSeconds = when {
        session.endedAtEpochMillis != null ->
            ((session.endedAtEpochMillis!! - session.startedAtEpochMillis) / 1000L).toInt().coerceAtLeast(0)
        else ->
            ((nowMillis - session.startedAtEpochMillis) / 1000L).toInt().coerceAtLeast(0)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KyneticTagChip(
                        label = if (isEditMode) "EDITING COMPLETED" else "IN PROGRESS",
                        emphasized = !isEditMode
                    )
                    Text(
                        text = session.localDateIso,
                        style = KyneticNumericTextStyles.metricSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
                Text(
                    text = formatDuration(elapsedSeconds),
                    style = KyneticNumericTextStyles.metricMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            OutlinedTextField(
                value = nameDraft,
                onValueChange = { nameDraft = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Workout name") },
                placeholder = { Text("Workout") }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricSummary(
                    label = "Sets done",
                    value = (summary?.completedSetCount ?: 0).toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricSummary(
                    label = "Volume (${weightUnit.name.lowercase()})",
                    value = WeightDisplayConverter.formatWeight(
                        summary?.externalVolumeKg ?: 0.0,
                        weightUnit
                    ),
                    modifier = Modifier.weight(1.2f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { notesExpanded = !notesExpanded },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (notesExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (notesDraft.isBlank()) "Session notes" else "Edit session notes")
                }

                if (showRestTimerButton) {
                    OutlinedButton(
                        onClick = onOpenRestTimer,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rest Timer")
                    }
                }
            }

            AnimatedVisibility(visible = notesExpanded) {
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    label = { Text("Session notes") }
                )
            }
        }
    }
}

@Composable
private fun ExerciseEntryCard(
    entry: WorkoutExerciseEntry,
    totalEntries: Int,
    weightUnit: WeightUnit,
    stepIncrementLabel: String,
    variants: List<ExerciseVariant>,
    previousPerformance: PreviousExercisePerformance?,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSelectVariant: (String?) -> Unit,
    onUpdateEntryNotes: (String) -> Unit,
    onOpenExerciseDetail: () -> Unit,
    onRequestRemoveEntry: () -> Unit,
    onAddSet: () -> Unit,
    onDuplicateSet: (String) -> Unit,
    onDeleteSet: (String) -> Unit,
    onUpdateSet: (
        set: PerformedSet,
        setType: SetType,
        isCompleted: Boolean,
        rpe: Double?,
        rir: Int?,
        isFailure: Boolean,
        notes: String
    ) -> Unit,
    onApplyPreviousSetSuggestion: (String, PerformedSet) -> Unit,
    onAddDropSegment: (String) -> Unit,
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
    onStepSegmentWeight: (SetSegment, Int) -> Unit,
    onRemoveSegment: (String) -> Unit,
    onMoveSegment: (String, String, Boolean) -> Unit
) {
    var showVariantMenu by remember { mutableStateOf(false) }
    var notesExpanded by rememberSaveable(entry.id) { mutableStateOf(false) }
    var notesDraft by remember(entry.id) { mutableStateOf(entry.notes) }

    LaunchedEffect(entry.notes) {
        if (entry.notes != notesDraft) {
            notesDraft = entry.notes
        }
    }

    LaunchedEffect(notesDraft) {
        if (notesDraft != entry.notes) {
            delay(400L)
            onUpdateEntryNotes(notesDraft)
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
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.exerciseNameSnapshot,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (variants.isNotEmpty() || entry.variantNameSnapshot != null) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = variants.isNotEmpty()) { showVariantMenu = true },
                                shape = RoundedCornerShape(6.dp),
                                color = KyneticTheme.extended.elevatedSurface,
                                border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.variantNameSnapshot ?: "Base form",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (variants.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.ExpandMore,
                                            contentDescription = "Select variant",
                                            modifier = Modifier.size(14.dp),
                                            tint = KyneticTheme.extended.secondaryText
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = showVariantMenu,
                                onDismissRequest = { showVariantMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Base form") },
                                    onClick = {
                                        showVariantMenu = false
                                        onSelectVariant(null)
                                    }
                                )
                                variants.forEach { variant ->
                                    DropdownMenuItem(
                                        text = { Text(variant.name) },
                                        onClick = {
                                            showVariantMenu = false
                                            onSelectVariant(variant.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (totalEntries > 1) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = entry.position > 0,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowUpward,
                                contentDescription = "Move ${entry.exerciseNameSnapshot} up",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = entry.position < totalEntries - 1,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDownward,
                                contentDescription = "Move ${entry.exerciseNameSnapshot} down",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenExerciseDetail,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Open ${entry.exerciseNameSnapshot} details",
                            modifier = Modifier.size(18.dp),
                            tint = KyneticTheme.extended.secondaryText
                        )
                    }
                    IconButton(
                        onClick = onRequestRemoveEntry,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove ${entry.exerciseNameSnapshot}",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (entry.setupNotes.isNotBlank()) {
                Text(
                    text = entry.setupNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }

            if (previousPerformance != null && previousPerformance.sets.isNotEmpty()) {
                val targetSetIndex = entry.sets.indexOfFirst { !it.isCompleted }
                val targetSet = targetSetIndex.takeIf { it >= 0 }?.let { entry.sets[it] }
                val suggestedPrevSet = if (targetSetIndex >= 0) {
                    previousPerformance.sets.getOrNull(targetSetIndex)
                        ?: previousPerformance.sets.lastOrNull()
                } else {
                    null
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = KyneticTheme.extended.elevatedSurface.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "PREVIOUS PERFORMANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                            Text(
                                text = formatPreviousSummary(previousPerformance.sets, weightUnit),
                                style = KyneticNumericTextStyles.metricSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (targetSet != null && suggestedPrevSet != null) {
                            TextButton(
                                onClick = { onApplyPreviousSetSuggestion(targetSet.id, suggestedPrevSet) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Fill #${targetSet.setNumber}")
                            }
                        }
                    }
                }
            }

            entry.sets.forEach { set ->
                SetEntryRow(
                    set = set,
                    weightUnit = weightUnit,
                    formatWeightDisplay = { kg -> WeightDisplayConverter.formatWeight(kg, weightUnit) },
                    parseDisplayWeightToKg = { display -> WeightDisplayConverter.displayToKg(display, weightUnit) },
                    stepIncrementLabel = stepIncrementLabel,
                    onStepWeight = onStepSegmentWeight,
                    onUpdateSegment = onUpdateSegment,
                    onAddDropSegment = { onAddDropSegment(set.id) },
                    onRemoveSegment = onRemoveSegment,
                    onMoveSegment = { segmentId, moveUp -> onMoveSegment(set.id, segmentId, moveUp) },
                    onUpdateSet = { setType, isCompleted, rpe, rir, isFailure, notes ->
                        onUpdateSet(set, setType, isCompleted, rpe, rir, isFailure, notes)
                    },
                    onDuplicateSet = { onDuplicateSet(set.id) },
                    onDeleteSet = { onDeleteSet(set.id) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onAddSet,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add set")
                }

                TextButton(
                    onClick = { notesExpanded = !notesExpanded },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(if (notesDraft.isBlank()) "Entry note" else "Edit note")
                }
            }

            AnimatedVisibility(visible = notesExpanded) {
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Exercise note (optional)") }
                )
            }
        }
    }
}

@Composable
private fun ExercisePickerSheetContent(
    uiState: WorkoutUiState,
    onQueryChange: (String) -> Unit,
    onMuscleGroupSelected: (String?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onSelectExercise: (String) -> Unit
) {
    var pickerSearchText by rememberSaveable { mutableStateOf(uiState.pickerQuery.query) }
    val clearPickerFilters = {
        pickerSearchText = ""
        onClearFilters()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(
            title = "Add exercise (${uiState.pickerExercises.size})",
            trailing = if (pickerSearchText.isNotEmpty() ||
                uiState.pickerQuery.muscleGroupId != null ||
                uiState.pickerQuery.favoritesOnly
            ) {
                {
                    TextButton(onClick = clearPickerFilters) {
                        Text("Clear")
                    }
                }
            } else {
                null
            }
        )

        OutlinedTextField(
            value = pickerSearchText,
            onValueChange = { updated ->
                pickerSearchText = updated
                onQueryChange(updated)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search name, muscle, or equipment...") },
            leadingIcon = {
                Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
            },
            trailingIcon = {
                if (pickerSearchText.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            pickerSearchText = ""
                            onQueryChange("")
                        }
                    ) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.pickerQuery.favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Favorites") }
                )
            }
            items(
                items = uiState.pickerFilterOptions.muscleGroups,
                key = { it.id }
            ) { group ->
                FilterChip(
                    selected = uiState.pickerQuery.muscleGroupId == group.id,
                    onClick = { onMuscleGroupSelected(group.id) },
                    label = { Text(group.name) }
                )
            }
        }

        if (uiState.pickerExercises.isEmpty()) {
            EmptyState(
                title = "No matching exercises",
                description = "Adjust search text or clear active filters.",
                actionLabel = "Clear filters",
                onActionClick = clearPickerFilters
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = uiState.pickerExercises,
                    key = { it.exercise.id }
                ) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectExercise(item.exercise.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.exercise.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val subtitleParts = item.primeMoverLabels + item.equipmentNames
                                if (subtitleParts.isNotEmpty()) {
                                    Text(
                                        text = subtitleParts.joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KyneticTheme.extended.secondaryText
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add ${item.exercise.name}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatPreviousSummary(sets: List<PerformedSet>, weightUnit: WeightUnit): String {
    val unitSuffix = weightUnit.name.lowercase()
    return sets.take(4).joinToString("  |  ") { set ->
        set.segments.joinToString(" -> ") { seg ->
            val loadStr = when (seg.loadKind) {
                LoadKind.EXTERNAL_LOAD -> seg.loadKg?.let { "${WeightDisplayConverter.formatWeight(it, weightUnit)}$unitSuffix" } ?: "—"
                LoadKind.BODYWEIGHT -> seg.loadKg?.let { "BW+${WeightDisplayConverter.formatWeight(it, weightUnit)}" } ?: "BW"
                LoadKind.ASSISTED -> seg.assistanceKg?.let { "-${WeightDisplayConverter.formatWeight(it, weightUnit)}$unitSuffix" } ?: "Assist"
                LoadKind.NO_LOAD -> seg.durationSeconds?.let { "${it}s" } ?: "Timed"
            }
            val repsStr = seg.reps?.let { "×$it" }.orEmpty()
            "$loadStr$repsStr"
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        formatClockSeconds(totalSeconds)
    }
}
