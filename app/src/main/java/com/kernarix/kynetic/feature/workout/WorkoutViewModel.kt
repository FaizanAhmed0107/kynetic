package com.kernarix.kynetic.feature.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WeightDisplayConverter
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.domain.WorkoutSummaryCalculator
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.ExerciseVariant
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import com.kernarix.kynetic.navigation.KyneticRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RestTimerUiState(
    val isVisible: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 90,
    val isRunning: Boolean = false
)

data class WorkoutUiState(
    val isLoading: Boolean = true,
    val isEditMode: Boolean = false,
    val session: WorkoutSession? = null,
    val summary: WorkoutSessionSummary? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val previousPerformanceByExercise: Map<String, PreviousExercisePerformance> = emptyMap(),
    val variantsByExercise: Map<String, List<ExerciseVariant>> = emptyMap(),
    val pickerQuery: ExerciseSearchQuery = ExerciseSearchQuery(),
    val pickerExercises: List<ExerciseListItem> = emptyList(),
    val pickerFilterOptions: ExerciseFilterOptions = ExerciseFilterOptions(),
    val restTimer: RestTimerUiState = RestTimerUiState(),
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class WorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val catalogueSeeder: CatalogueSeeder
) : ViewModel() {

    private val editSessionId: String? = runCatching {
        savedStateHandle.toRoute<KyneticRoute.WorkoutSessionEdit>().sessionId
    }.getOrNull()

    private val pickerQueryState = MutableStateFlow(ExerciseSearchQuery())
    private val restTimerState = MutableStateFlow(RestTimerUiState())
    private val errorState = MutableStateFlow<String?>(null)
    private var restTimerJob: Job? = null

    private val sessionFlow: Flow<WorkoutSession?> = if (editSessionId != null) {
        workoutRepository.observeSession(editSessionId)
    } else {
        workoutRepository.observeActiveSession()
    }

    private val entryExerciseIdsFlow: Flow<List<String>> = sessionFlow
        .map { session -> session?.entries?.map { it.exerciseId }?.distinct().orEmpty() }
        .distinctUntilChanged()

    private val previousPerformanceFlow: Flow<Map<String, PreviousExercisePerformance>> =
        entryExerciseIdsFlow.flatMapLatest { exerciseIds ->
            workoutRepository.observeLatestPerformanceForExercises(exerciseIds)
        }

    private val variantsByExerciseFlow: Flow<Map<String, List<ExerciseVariant>>> =
        entryExerciseIdsFlow.flatMapLatest { exerciseIds ->
            if (exerciseIds.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(
                    exerciseIds.map { id ->
                        exerciseRepository.observeExerciseDetail(id).map { detail ->
                            id to detail?.variants.orEmpty()
                        }
                    }
                ) { pairs ->
                    pairs.toMap()
                }
            }
        }

    private val effectivePickerQueryFlow = combine(
        pickerQueryState
            .map { it.query }
            .distinctUntilChanged()
            .debounce { text -> if (text.isEmpty()) 0L else 120L },
        pickerQueryState
            .map { it.copy(query = "") }
            .distinctUntilChanged()
    ) { text, filters ->
        filters.copy(query = text)
    }.distinctUntilChanged()

    private val pickerStateFlow = combine(
        effectivePickerQueryFlow.flatMapLatest { query ->
            exerciseRepository.observeExercises(query).map { items -> query to items }
        },
        exerciseRepository.observeFilterOptions()
    ) { (query, items), options ->
        Triple(query, items, options)
    }

    private val sessionMetaFlow = combine(
        sessionFlow,
        userPreferencesRepository.preferences,
        previousPerformanceFlow,
        variantsByExerciseFlow
    ) { session, prefs, prevPerf, variants ->
        SessionBundle(
            session = session,
            weightUnit = prefs.weightUnit,
            previousPerformance = prevPerf,
            variantsByExercise = variants
        )
    }

    val uiState: StateFlow<WorkoutUiState> = combine(
        sessionMetaFlow,
        pickerStateFlow,
        restTimerState,
        errorState
    ) { bundle, picker, timer, error ->
        val session = bundle.session
        WorkoutUiState(
            isLoading = false,
            isEditMode = editSessionId != null || session?.status == WorkoutSessionStatus.COMPLETED,
            session = session,
            summary = session?.let(WorkoutSummaryCalculator::summarize),
            weightUnit = bundle.weightUnit,
            previousPerformanceByExercise = bundle.previousPerformance,
            variantsByExercise = bundle.variantsByExercise,
            pickerQuery = picker.first,
            pickerExercises = picker.second,
            pickerFilterOptions = picker.third,
            restTimer = timer,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutUiState(isEditMode = editSessionId != null)
    )

    init {
        viewModelScope.launch {
            catalogueSeeder.seedIfNeeded().onFailure { throwable ->
                errorState.value = throwable.message ?: "Unable to prepare built-in exercise catalogue."
            }
        }
    }

    fun onStartWorkout(name: String? = null) {
        viewModelScope.launch {
            workoutRepository.startOrResumeWorkout(name).onFailure(::recordFailure)
        }
    }

    fun onUpdateSessionMetadata(name: String?, notes: String) {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            workoutRepository.updateSessionMetadata(sessionId, name, notes).onFailure(::recordFailure)
        }
    }

    fun onPickerQueryChange(text: String) {
        pickerQueryState.update { it.copy(query = text) }
    }

    fun onPickerMuscleGroupSelected(muscleGroupId: String?) {
        pickerQueryState.update { current ->
            val next = if (current.muscleGroupId == muscleGroupId) null else muscleGroupId
            current.copy(muscleGroupId = next)
        }
    }

    fun onPickerToggleFavoritesOnly() {
        pickerQueryState.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun onPickerClearFilters() {
        pickerQueryState.value = ExerciseSearchQuery()
    }

    fun onAddExercise(exerciseId: String, variantId: String? = null) {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            workoutRepository.addExerciseToSession(sessionId, exerciseId, variantId)
                .onFailure(::recordFailure)
        }
    }

    fun onRemoveExercise(entryId: String) {
        viewModelScope.launch {
            workoutRepository.removeExerciseFromSession(entryId).onFailure(::recordFailure)
        }
    }

    fun onMoveExercise(entryId: String, moveUp: Boolean) {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            workoutRepository.moveExerciseInSession(sessionId, entryId, moveUp)
                .onFailure(::recordFailure)
        }
    }

    fun onSelectVariant(entryId: String, variantId: String?) {
        viewModelScope.launch {
            workoutRepository.selectVariantForEntry(entryId, variantId).onFailure(::recordFailure)
        }
    }

    fun onUpdateEntryNotes(entryId: String, notes: String) {
        viewModelScope.launch {
            workoutRepository.updateEntryNotes(entryId, notes).onFailure(::recordFailure)
        }
    }

    fun onAddSet(entryId: String) {
        viewModelScope.launch {
            workoutRepository.addSetToEntry(entryId = entryId, copyLastSet = true)
                .onFailure(::recordFailure)
        }
    }

    fun onDuplicateSet(setId: String) {
        viewModelScope.launch {
            workoutRepository.duplicateSet(setId).onFailure(::recordFailure)
        }
    }

    fun onDeleteSet(setId: String) {
        viewModelScope.launch {
            workoutRepository.deleteSet(setId).onFailure(::recordFailure)
        }
    }

    fun onUpdateSet(
        entryRestTargetSeconds: Int?,
        previousSet: PerformedSet,
        setType: SetType,
        isCompleted: Boolean,
        rpe: Double?,
        rir: Int?,
        isFailure: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            workoutRepository.updateSet(
                setId = previousSet.id,
                setType = setType,
                isCompleted = isCompleted,
                rpe = rpe,
                rir = rir,
                isFailure = isFailure,
                restSecondsAfter = previousSet.restSecondsAfter,
                notes = notes
            ).onSuccess {
                if (!previousSet.isCompleted && isCompleted && !uiState.value.isEditMode) {
                    startRestTimer(entryRestTargetSeconds ?: restTimerState.value.totalSeconds)
                }
            }.onFailure(::recordFailure)
        }
    }

    fun onApplyPreviousSetSuggestion(setId: String, sourceSet: PerformedSet) {
        viewModelScope.launch {
            workoutRepository.applyPreviousSetSuggestion(setId, sourceSet)
                .onFailure(::recordFailure)
        }
    }

    fun onAddDropSegment(setId: String) {
        viewModelScope.launch {
            workoutRepository.addSegmentToSet(setId = setId, copyLastSegment = true)
                .onFailure(::recordFailure)
        }
    }

    fun onUpdateSegment(
        segmentId: String,
        loadKg: Double?,
        loadKind: LoadKind,
        reps: Int?,
        durationSeconds: Int?,
        assistanceKg: Double?,
        side: ExecutionSide,
        notes: String
    ) {
        viewModelScope.launch {
            workoutRepository.updateSegment(
                segmentId = segmentId,
                loadKg = loadKg,
                loadKind = loadKind,
                reps = reps,
                durationSeconds = durationSeconds,
                distanceMeters = null,
                assistanceKg = assistanceKg,
                side = side,
                notes = notes
            ).onFailure(::recordFailure)
        }
    }

    fun onStepSegmentWeight(segment: SetSegment, deltaSteps: Int) {
        val unit = uiState.value.weightUnit
        val nextLoadKg = WeightDisplayConverter.stepWeightKg(segment.loadKg, deltaSteps, unit)
        onUpdateSegment(
            segmentId = segment.id,
            loadKg = nextLoadKg,
            loadKind = segment.loadKind,
            reps = segment.reps,
            durationSeconds = segment.durationSeconds,
            assistanceKg = segment.assistanceKg,
            side = segment.side,
            notes = segment.notes
        )
    }

    fun onRemoveSegment(segmentId: String) {
        viewModelScope.launch {
            workoutRepository.removeSegment(segmentId).onFailure(::recordFailure)
        }
    }

    fun onMoveSegment(setId: String, segmentId: String, moveUp: Boolean) {
        viewModelScope.launch {
            workoutRepository.moveSegment(setId, segmentId, moveUp).onFailure(::recordFailure)
        }
    }

    fun onFinishWorkout(onFinished: () -> Unit = {}) {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            workoutRepository.finishWorkout(sessionId)
                .onSuccess {
                    onDismissRestTimer()
                    onFinished()
                }
                .onFailure(::recordFailure)
        }
    }

    fun onAbandonWorkout() {
        val sessionId = uiState.value.session?.id ?: return
        viewModelScope.launch {
            workoutRepository.abandonWorkout(sessionId)
                .onSuccess {
                    onDismissRestTimer()
                }
                .onFailure(::recordFailure)
        }
    }

    fun onOpenRestTimer(seconds: Int? = null) {
        val target = (seconds ?: restTimerState.value.totalSeconds).coerceIn(15, 600)
        startRestTimer(target)
    }

    fun onToggleRestTimerPause() {
        val current = restTimerState.value
        if (!current.isVisible) return
        if (current.isRunning) {
            restTimerJob?.cancel()
            restTimerState.update { it.copy(isRunning = false) }
        } else {
            val startFrom = if (current.remainingSeconds > 0) current.remainingSeconds else current.totalSeconds
            startRestTimer(startFrom, totalOverride = current.totalSeconds)
        }
    }

    fun onAdjustRestTimer(deltaSeconds: Int) {
        val current = restTimerState.value
        if (!current.isVisible) return
        val nextRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(0, 600)
        val nextTotal = maxOf(current.totalSeconds, nextRemaining).coerceAtLeast(15)
        restTimerState.update {
            it.copy(
                remainingSeconds = nextRemaining,
                totalSeconds = nextTotal,
                isRunning = it.isRunning && nextRemaining > 0
            )
        }
        if (nextRemaining == 0) {
            restTimerJob?.cancel()
        } else if (current.isRunning && restTimerJob?.isActive != true) {
            launchTimerTicker()
        }
    }

    fun onSelectRestPreset(seconds: Int) {
        startRestTimer(seconds)
    }

    fun onDismissRestTimer() {
        restTimerJob?.cancel()
        restTimerState.update { it.copy(isVisible = false, isRunning = false) }
    }

    fun onDismissError() {
        errorState.value = null
    }

    private fun startRestTimer(seconds: Int, totalOverride: Int = seconds) {
        val safeTotal = totalOverride.coerceIn(15, 600)
        val safeRemaining = seconds.coerceIn(1, 600)
        restTimerState.value = RestTimerUiState(
            isVisible = true,
            totalSeconds = safeTotal,
            remainingSeconds = safeRemaining,
            isRunning = true
        )
        launchTimerTicker()
    }

    private fun launchTimerTicker() {
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            while (true) {
                val current = restTimerState.value
                if (!current.isVisible || !current.isRunning || current.remainingSeconds <= 0) {
                    break
                }
                delay(1_000L)
                val afterDelay = restTimerState.value
                if (!afterDelay.isVisible || !afterDelay.isRunning) {
                    break
                }
                val nextRemaining = (afterDelay.remainingSeconds - 1).coerceAtLeast(0)
                restTimerState.update {
                    it.copy(
                        remainingSeconds = nextRemaining,
                        isRunning = nextRemaining > 0
                    )
                }
                if (nextRemaining == 0) break
            }
        }
    }

    private fun recordFailure(throwable: Throwable) {
        errorState.value = throwable.message ?: "Unable to save workout update."
    }

    override fun onCleared() {
        restTimerJob?.cancel()
        super.onCleared()
    }

    private data class SessionBundle(
        val session: WorkoutSession?,
        val weightUnit: WeightUnit,
        val previousPerformance: Map<String, PreviousExercisePerformance>,
        val variantsByExercise: Map<String, List<ExerciseVariant>>
    )
}
