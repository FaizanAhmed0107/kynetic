package com.kernarix.kynetic.core.data.repository

import androidx.room.withTransaction
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.data.workout.resolveMappingRevisionSnapshot
import com.kernarix.kynetic.core.data.workout.toDomain
import com.kernarix.kynetic.core.data.workout.toPreviousPerformance
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.database.dao.CustomCatalogueDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.dao.WorkoutDao
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.domain.WorkoutSummaryCalculator
import com.kernarix.kynetic.core.domain.WorkoutValidation
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val database: KyneticDatabase,
    private val workoutDao: WorkoutDao,
    private val exerciseDao: ExerciseDao,
    private val customCatalogueDao: CustomCatalogueDao,
    private val timeProvider: TimeProvider,
    private val dispatcherProvider: DispatcherProvider
) : WorkoutRepository {

    override fun observeActiveSession(): Flow<WorkoutSession?> =
        workoutDao.observeActiveSession()
            .map { it?.toDomain() }
            .flowOn(dispatcherProvider.default)

    override fun observeSession(sessionId: String): Flow<WorkoutSession?> =
        workoutDao.observeSession(sessionId)
            .map { it?.toDomain() }
            .flowOn(dispatcherProvider.default)

    override fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionSummary>> =
        workoutDao.observeCompletedSessions(limit)
            .map { sessions -> sessions.map { WorkoutSummaryCalculator.summarize(it.toDomain()) } }
            .flowOn(dispatcherProvider.default)

    override fun observeCompletedSessionDetailsInRange(
        startLocalDateIso: String,
        endLocalDateIso: String
    ): Flow<List<WorkoutSession>> =
        workoutDao.observeCompletedSessionsInRange(startLocalDateIso, endLocalDateIso)
            .map { sessions -> sessions.map { it.toDomain() } }
            .flowOn(dispatcherProvider.default)

    override fun observeAllCompletedSessionDetails(): Flow<List<WorkoutSession>> =
        workoutDao.observeAllCompletedSessionsWithEntries()
            .map { sessions -> sessions.map { it.toDomain() } }
            .flowOn(dispatcherProvider.default)

    override fun observeRecentTrainingDates(sinceLocalDateIso: String): Flow<Set<String>> =
        workoutDao.observeCompletedTrainingDatesSince(sinceLocalDateIso)
            .map { it.toSet() }
            .flowOn(dispatcherProvider.default)

    override fun observeLatestPerformanceForExercises(
        exerciseIds: List<String>
    ): Flow<Map<String, PreviousExercisePerformance>> {
        val uniqueIds = exerciseIds.distinct()
        if (uniqueIds.isEmpty()) return flowOf(emptyMap())
        return workoutDao.observeCompletedEntriesForExercises(uniqueIds)
            .map { rows ->
                val result = linkedMapOf<String, PreviousExercisePerformance>()
                rows.forEach { row ->
                    if (row.entry.exerciseId !in result) {
                        val previous = row.toPreviousPerformance()
                        if (previous != null) {
                            result[row.entry.exerciseId] = previous
                        }
                    }
                }
                result
            }
            .flowOn(dispatcherProvider.default)
    }

    override suspend fun startOrResumeWorkout(name: String?): Result<WorkoutSession> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = workoutDao.getActiveSession()
                    if (existing != null) {
                        return@withTransaction existing.toDomain()
                    }
                    val now = timeProvider.nowEpochMillis()
                    val zoneId = timeProvider.zoneId()
                    val localDate = timeProvider.localDateIso(now, zoneId)
                    val newSession = WorkoutSessionEntity(
                        id = newId(),
                        name = name?.trim()?.takeIf { it.isNotEmpty() },
                        startedAtEpochMillis = now,
                        endedAtEpochMillis = null,
                        localDateIso = localDate,
                        timezoneId = zoneId,
                        status = WorkoutSessionStatus.IN_PROGRESS.name,
                        notes = "",
                        templateId = null
                    )
                    workoutDao.upsertSession(newSession)
                    checkNotNull(workoutDao.getSessionWithEntries(newSession.id)).toDomain()
                }
            }
        }

    override suspend fun updateSessionMetadata(
        sessionId: String,
        name: String?,
        notes: String
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val existing = checkNotNull(workoutDao.getSessionEntity(sessionId)) {
                    "Workout session not found."
                }
                workoutDao.upsertSession(
                    existing.copy(
                        name = name?.trim()?.takeIf { it.isNotEmpty() },
                        notes = notes
                    )
                )
            }
        }
    }

    override suspend fun finishWorkout(sessionId: String): Result<WorkoutSession> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = checkNotNull(workoutDao.getSessionWithEntries(sessionId)) {
                        "Workout session not found."
                    }
                    val now = timeProvider.nowEpochMillis()
                    val updatedSession = if (existing.session.status == WorkoutSessionStatus.COMPLETED.name) {
                        existing.session
                    } else {
                        existing.session.copy(
                            status = WorkoutSessionStatus.COMPLETED.name,
                            endedAtEpochMillis = existing.session.endedAtEpochMillis ?: now
                        )
                    }
                    workoutDao.upsertSession(updatedSession)

                    val finishedAt = updatedSession.endedAtEpochMillis ?: now
                    existing.entries
                        .map { it.entry.exerciseId }
                        .distinct()
                        .forEach { exerciseId ->
                            val currentState = exerciseDao.getUserExerciseState(exerciseId)
                            val updatedState = currentState?.copy(
                                lastPerformedEpochMillis = maxOf(
                                    currentState.lastPerformedEpochMillis ?: 0L,
                                    finishedAt
                                )
                            ) ?: UserExerciseStateEntity(
                                exerciseId = exerciseId,
                                lastPerformedEpochMillis = finishedAt
                            )
                            exerciseDao.upsertUserExerciseState(updatedState)
                        }

                    checkNotNull(workoutDao.getSessionWithEntries(sessionId)).toDomain()
                }
            }
        }

    override suspend fun abandonWorkout(sessionId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = checkNotNull(workoutDao.getSessionEntity(sessionId)) {
                        "Workout session not found."
                    }
                    workoutDao.upsertSession(
                        existing.copy(
                            status = WorkoutSessionStatus.ABANDONED.name,
                            endedAtEpochMillis = timeProvider.nowEpochMillis()
                        )
                    )
                }
            }
        }

    override suspend fun deleteWorkout(sessionId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    workoutDao.deleteSessionById(sessionId)
                }
            }
        }

    override suspend fun duplicateCompletedWorkoutAsActive(sessionId: String): Result<WorkoutSession> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    check(workoutDao.getActiveSession() == null) {
                        "Finish or abandon your active workout before starting a duplicated workout."
                    }
                    val source = checkNotNull(workoutDao.getSessionWithEntries(sessionId)) {
                        "Source workout session not found."
                    }
                    val now = timeProvider.nowEpochMillis()
                    val zoneId = timeProvider.zoneId()
                    val newSessionId = newId()
                    workoutDao.upsertSession(
                        WorkoutSessionEntity(
                            id = newSessionId,
                            name = source.session.name,
                            startedAtEpochMillis = now,
                            endedAtEpochMillis = null,
                            localDateIso = timeProvider.localDateIso(now, zoneId),
                            timezoneId = zoneId,
                            status = WorkoutSessionStatus.IN_PROGRESS.name,
                            notes = source.session.notes,
                            templateId = source.session.templateId
                        )
                    )

                    source.entries
                        .sortedBy { it.entry.position }
                        .forEachIndexed { entryIndex, entryWithSets ->
                            val newEntryId = newId()
                            workoutDao.upsertEntry(
                                entryWithSets.entry.copy(
                                    id = newEntryId,
                                    workoutSessionId = newSessionId,
                                    position = entryIndex
                                )
                            )
                            entryWithSets.sets
                                .sortedBy { it.set.setNumber }
                                .forEachIndexed { setIndex, setWithSegments ->
                                    val newSetId = newId()
                                    workoutDao.upsertSet(
                                        setWithSegments.set.copy(
                                            id = newSetId,
                                            workoutExerciseEntryId = newEntryId,
                                            setNumber = setIndex + 1,
                                            isCompleted = false,
                                            completedAtEpochMillis = null
                                        )
                                    )
                                    val copiedSegments = setWithSegments.segments
                                        .sortedBy { it.segmentIndex }
                                        .mapIndexed { segIndex, seg ->
                                            seg.copy(
                                                id = newId(),
                                                performedSetId = newSetId,
                                                segmentIndex = segIndex
                                            )
                                        }
                                    workoutDao.upsertSegments(copiedSegments)
                                }
                        }

                    checkNotNull(workoutDao.getSessionWithEntries(newSessionId)).toDomain()
                }
            }
        }

    override suspend fun addExerciseToSession(
        sessionId: String,
        exerciseId: String,
        variantId: String?
    ): Result<WorkoutExerciseEntry> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                checkNotNull(workoutDao.getSessionEntity(sessionId)) {
                    "Workout session not found."
                }
                val exercise = checkNotNull(exerciseDao.getExerciseWithRelations(exerciseId)) {
                    "Exercise '$exerciseId' not found."
                }
                val resolvedVariant = variantId?.let { vId ->
                    exercise.variants.firstOrNull { it.id == vId }
                }
                val override = customCatalogueDao.getOverride(exerciseId)
                val customMappings = customCatalogueDao.getCustomMappingsForExercise(exerciseId)
                val effectiveName = override?.customName?.takeIf { it.isNotBlank() } ?: exercise.exercise.name
                val nextPosition = workoutDao.getMaxEntryPosition(sessionId) + 1
                val entryId = newId()
                val entryEntity = WorkoutExerciseEntryEntity(
                    id = entryId,
                    workoutSessionId = sessionId,
                    exerciseId = exercise.exercise.id,
                    exerciseNameSnapshot = effectiveName,
                    position = nextPosition,
                    variantId = resolvedVariant?.id,
                    variantNameSnapshot = resolvedVariant?.name,
                    setupNotes = resolvedVariant?.setupNotes.orEmpty(),
                    restTargetSeconds = null,
                    notes = "",
                    mappingRevisionSnapshot = resolveMappingRevisionSnapshot(
                        exercise = exercise,
                        variantId = resolvedVariant?.id,
                        customMappings = customMappings
                    ),
                    isBodyweight = exercise.exercise.isBodyweight,
                    isTimed = exercise.exercise.isTimed
                )
                workoutDao.upsertEntry(entryEntity)

                // Seed initial Set #1 so logging takes one tap on the gym floor.
                val defaultSetType = WorkoutSummaryCalculator.resolveDefaultSetTypeForExercise(
                    isBodyweight = exercise.exercise.isBodyweight,
                    isTimed = exercise.exercise.isTimed,
                    segmentCount = 1,
                    requested = null
                )
                val setId = newId()
                val setEntity = PerformedSetEntity(
                    id = setId,
                    workoutExerciseEntryId = entryId,
                    setNumber = 1,
                    setType = defaultSetType.name,
                    isCompleted = false,
                    rpe = null,
                    rir = null,
                    isFailure = false,
                    restSecondsAfter = null,
                    notes = "",
                    completedAtEpochMillis = null
                )
                workoutDao.upsertSet(setEntity)

                val defaultLoadKind = defaultLoadKindFor(
                    isBodyweight = exercise.exercise.isBodyweight,
                    isTimed = exercise.exercise.isTimed
                )
                val segmentEntity = SetSegmentEntity(
                    id = newId(),
                    performedSetId = setId,
                    segmentIndex = 0,
                    loadKg = null,
                    loadKind = defaultLoadKind.name,
                    reps = if (exercise.exercise.isTimed) null else null,
                    durationSeconds = null,
                    distanceMeters = null,
                    assistanceKg = null,
                    side = ExecutionSide.BOTH.name,
                    notes = ""
                )
                workoutDao.upsertSegment(segmentEntity)

                entryEntity.toDomain(
                    sets = listOf(setEntity.toDomain(segments = listOf(segmentEntity.toDomain())))
                )
            }
        }
    }

    override suspend fun removeExerciseFromSession(entryId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = workoutDao.getEntryEntity(entryId) ?: return@withTransaction
                    workoutDao.deleteEntryById(entryId)
                    val remaining = workoutDao.getEntriesForSession(existing.workoutSessionId)
                    val reindexed = remaining.mapIndexed { index, entity ->
                        entity.copy(position = index)
                    }
                    workoutDao.upsertEntries(reindexed)
                }
            }
        }

    override suspend fun moveExerciseInSession(
        sessionId: String,
        entryId: String,
        moveUp: Boolean
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val entries = workoutDao.getEntriesForSession(sessionId).toMutableList()
                val index = entries.indexOfFirst { it.id == entryId }
                if (index == -1) return@withTransaction
                val targetIndex = if (moveUp) index - 1 else index + 1
                if (targetIndex !in entries.indices) return@withTransaction

                val item = entries.removeAt(index)
                entries.add(targetIndex, item)
                val reindexed = entries.mapIndexed { pos, entity -> entity.copy(position = pos) }
                workoutDao.upsertEntries(reindexed)
            }
        }
    }

    override suspend fun selectVariantForEntry(
        entryId: String,
        variantId: String?
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val entry = checkNotNull(workoutDao.getEntryEntity(entryId)) {
                    "Workout exercise entry not found."
                }
                val exercise = exerciseDao.getExerciseWithRelations(entry.exerciseId)
                val variant = variantId?.let { id ->
                    exercise?.variants?.firstOrNull { it.id == id }
                        ?: exerciseDao.getVariantById(id)
                }
                val customMappings = customCatalogueDao.getCustomMappingsForExercise(entry.exerciseId)
                val revision = if (exercise != null) {
                    resolveMappingRevisionSnapshot(exercise, variant?.id, customMappings)
                } else {
                    entry.mappingRevisionSnapshot
                }
                workoutDao.upsertEntry(
                    entry.copy(
                        variantId = variant?.id,
                        variantNameSnapshot = variant?.name,
                        setupNotes = variant?.setupNotes.orEmpty(),
                        mappingRevisionSnapshot = revision
                    )
                )
            }
        }
    }

    override suspend fun updateEntryNotes(entryId: String, notes: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val entry = checkNotNull(workoutDao.getEntryEntity(entryId)) {
                        "Workout exercise entry not found."
                    }
                    workoutDao.upsertEntry(entry.copy(notes = notes))
                }
            }
        }

    override suspend fun updateEntryRestTarget(
        entryId: String,
        restTargetSeconds: Int?
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            require(restTargetSeconds == null || restTargetSeconds >= 0) {
                "Rest target cannot be negative."
            }
            database.withTransaction {
                val entry = checkNotNull(workoutDao.getEntryEntity(entryId)) {
                    "Workout exercise entry not found."
                }
                workoutDao.upsertEntry(entry.copy(restTargetSeconds = restTargetSeconds))
            }
        }
    }

    override suspend fun addSetToEntry(
        entryId: String,
        setType: SetType?,
        copyLastSet: Boolean
    ): Result<PerformedSet> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val entry = checkNotNull(workoutDao.getEntryEntity(entryId)) {
                    "Workout exercise entry not found."
                }
                val existingSets = workoutDao.getSetsForEntry(entryId)
                val lastSet = existingSets.lastOrNull()
                val lastSegments = if (copyLastSet && lastSet != null) {
                    workoutDao.getSegmentsForSet(lastSet.id)
                } else {
                    emptyList()
                }
                val nextSetNumber = (existingSets.maxOfOrNull { it.setNumber } ?: 0) + 1
                val resolvedSetType = WorkoutSummaryCalculator.resolveDefaultSetTypeForExercise(
                    isBodyweight = entry.isBodyweight,
                    isTimed = entry.isTimed,
                    segmentCount = lastSegments.size.coerceAtLeast(1),
                    requested = setType ?: lastSet?.let {
                        val parsed = com.kernarix.kynetic.core.data.workout.parseSetType(it.setType)
                        if (parsed == SetType.WARMUP) SetType.WORKING else parsed
                    }
                )
                val newSetId = newId()
                val newSet = PerformedSetEntity(
                    id = newSetId,
                    workoutExerciseEntryId = entryId,
                    setNumber = nextSetNumber,
                    setType = resolvedSetType.name,
                    isCompleted = false,
                    rpe = null,
                    rir = null,
                    isFailure = false,
                    restSecondsAfter = null,
                    notes = "",
                    completedAtEpochMillis = null
                )
                workoutDao.upsertSet(newSet)

                val newSegments = if (lastSegments.isNotEmpty()) {
                    lastSegments.mapIndexed { idx, src ->
                        src.copy(
                            id = newId(),
                            performedSetId = newSetId,
                            segmentIndex = idx
                        )
                    }
                } else {
                    listOf(
                        SetSegmentEntity(
                            id = newId(),
                            performedSetId = newSetId,
                            segmentIndex = 0,
                            loadKg = null,
                            loadKind = defaultLoadKindFor(entry.isBodyweight, entry.isTimed).name,
                            reps = null,
                            durationSeconds = null,
                            distanceMeters = null,
                            assistanceKg = null,
                            side = ExecutionSide.BOTH.name,
                            notes = ""
                        )
                    )
                }
                workoutDao.upsertSegments(newSegments)
                newSet.toDomain(segments = newSegments.map { it.toDomain() })
            }
        }
    }

    override suspend fun duplicateSet(setId: String): Result<PerformedSet> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val sourceSet = checkNotNull(workoutDao.getSetEntity(setId)) {
                        "Set not found."
                    }
                    val sourceSegments = workoutDao.getSegmentsForSet(setId)
                    val nextSetNumber = workoutDao.getMaxSetNumber(sourceSet.workoutExerciseEntryId) + 1
                    val newSetId = newId()
                    val duplicatedSet = sourceSet.copy(
                        id = newSetId,
                        setNumber = nextSetNumber,
                        isCompleted = false,
                        completedAtEpochMillis = null
                    )
                    workoutDao.upsertSet(duplicatedSet)

                    val duplicatedSegments = sourceSegments.mapIndexed { idx, seg ->
                        seg.copy(
                            id = newId(),
                            performedSetId = newSetId,
                            segmentIndex = idx
                        )
                    }
                    workoutDao.upsertSegments(duplicatedSegments)
                    duplicatedSet.toDomain(segments = duplicatedSegments.map { it.toDomain() })
                }
            }
        }

    override suspend fun deleteSet(setId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = workoutDao.getSetEntity(setId) ?: return@withTransaction
                    workoutDao.deleteSetById(setId)
                    val remaining = workoutDao.getSetsForEntry(existing.workoutExerciseEntryId)
                    val renumbered = remaining.mapIndexed { index, setEntity ->
                        setEntity.copy(setNumber = index + 1)
                    }
                    workoutDao.upsertSets(renumbered)
                }
            }
        }

    override suspend fun updateSet(
        setId: String,
        setType: SetType,
        isCompleted: Boolean,
        rpe: Double?,
        rir: Int?,
        isFailure: Boolean,
        restSecondsAfter: Int?,
        notes: String
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            val validationError = WorkoutValidation.validateSetMetrics(rpe, rir, restSecondsAfter)
            require(validationError == null) { validationError ?: "Invalid set metrics." }

            database.withTransaction {
                val existing = checkNotNull(workoutDao.getSetEntity(setId)) {
                    "Set not found."
                }
                val completedAt = when {
                    isCompleted && existing.completedAtEpochMillis == null -> timeProvider.nowEpochMillis()
                    isCompleted -> existing.completedAtEpochMillis
                    else -> null
                }
                workoutDao.upsertSet(
                    existing.copy(
                        setType = setType.name,
                        isCompleted = isCompleted,
                        rpe = rpe,
                        rir = rir,
                        isFailure = isFailure,
                        restSecondsAfter = restSecondsAfter,
                        notes = notes,
                        completedAtEpochMillis = completedAt
                    )
                )
            }
        }
    }

    override suspend fun applyPreviousSetSuggestion(
        setId: String,
        sourceSet: PerformedSet
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val existing = checkNotNull(workoutDao.getSetEntity(setId)) {
                    "Set not found."
                }
                val resolvedType = if (sourceSet.segments.size > 1) SetType.DROP else sourceSet.setType
                workoutDao.upsertSet(
                    existing.copy(setType = resolvedType.name)
                )
                workoutDao.deleteSegmentsForSet(setId)
                val copiedSegments = sourceSet.segments.mapIndexed { index, seg ->
                    SetSegmentEntity(
                        id = newId(),
                        performedSetId = setId,
                        segmentIndex = index,
                        loadKg = seg.loadKg,
                        loadKind = seg.loadKind.name,
                        reps = seg.reps,
                        durationSeconds = seg.durationSeconds,
                        distanceMeters = seg.distanceMeters,
                        assistanceKg = seg.assistanceKg,
                        side = seg.side.name,
                        notes = seg.notes
                    )
                }
                workoutDao.upsertSegments(copiedSegments)
            }
        }
    }

    override suspend fun addSegmentToSet(
        setId: String,
        copyLastSegment: Boolean
    ): Result<SetSegment> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val setEntity = checkNotNull(workoutDao.getSetEntity(setId)) {
                    "Set not found."
                }
                val existingSegments = workoutDao.getSegmentsForSet(setId)
                val lastSegment = existingSegments.lastOrNull()
                val nextIndex = (existingSegments.maxOfOrNull { it.segmentIndex } ?: -1) + 1

                val suggestedDropLoad = lastSegment?.loadKg?.let { prevLoad ->
                    (prevLoad * 0.8).coerceAtLeast(0.0)
                }
                val newSegment = if (copyLastSegment && lastSegment != null) {
                    lastSegment.copy(
                        id = newId(),
                        segmentIndex = nextIndex,
                        loadKg = suggestedDropLoad
                    )
                } else {
                    SetSegmentEntity(
                        id = newId(),
                        performedSetId = setId,
                        segmentIndex = nextIndex,
                        loadKg = null,
                        loadKind = lastSegment?.loadKind ?: LoadKind.EXTERNAL_LOAD.name,
                        reps = null,
                        durationSeconds = null,
                        distanceMeters = null,
                        assistanceKg = null,
                        side = lastSegment?.side ?: ExecutionSide.BOTH.name,
                        notes = ""
                    )
                }
                workoutDao.upsertSegment(newSegment)

                // Promote ordinary set to DROP when adding a multi-segment drop.
                if (existingSegments.size + 1 > 1 && setEntity.setType == SetType.WORKING.name) {
                    workoutDao.upsertSet(setEntity.copy(setType = SetType.DROP.name))
                }
                newSegment.toDomain()
            }
        }
    }

    override suspend fun updateSegment(
        segmentId: String,
        loadKg: Double?,
        loadKind: LoadKind,
        reps: Int?,
        durationSeconds: Int?,
        distanceMeters: Double?,
        assistanceKg: Double?,
        side: ExecutionSide,
        notes: String
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            val validationError = WorkoutValidation.validateSegmentValues(
                loadKg = loadKg,
                reps = reps,
                durationSeconds = durationSeconds,
                distanceMeters = distanceMeters,
                assistanceKg = assistanceKg
            )
            require(validationError == null) { validationError ?: "Invalid segment values." }

            database.withTransaction {
                val existing = checkNotNull(workoutDao.getSegmentEntity(segmentId)) {
                    "Set segment not found."
                }
                workoutDao.upsertSegment(
                    existing.copy(
                        loadKg = loadKg,
                        loadKind = loadKind.name,
                        reps = reps,
                        durationSeconds = durationSeconds,
                        distanceMeters = distanceMeters,
                        assistanceKg = assistanceKg,
                        side = side.name,
                        notes = notes
                    )
                )
            }
        }
    }

    override suspend fun removeSegment(segmentId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = workoutDao.getSegmentEntity(segmentId) ?: return@withTransaction
                    val siblings = workoutDao.getSegmentsForSet(existing.performedSetId)
                    require(siblings.size > 1) {
                        "A set must contain at least one segment."
                    }
                    workoutDao.deleteSegmentById(segmentId)
                    val remaining = workoutDao.getSegmentsForSet(existing.performedSetId)
                    val reindexed = remaining.mapIndexed { index, segment ->
                        segment.copy(segmentIndex = index)
                    }
                    workoutDao.upsertSegments(reindexed)
                }
            }
        }

    override suspend fun moveSegment(
        setId: String,
        segmentId: String,
        moveUp: Boolean
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            database.withTransaction {
                val segments = workoutDao.getSegmentsForSet(setId).toMutableList()
                val index = segments.indexOfFirst { it.id == segmentId }
                if (index == -1) return@withTransaction
                val targetIndex = if (moveUp) index - 1 else index + 1
                if (targetIndex !in segments.indices) return@withTransaction

                val item = segments.removeAt(index)
                segments.add(targetIndex, item)
                val reindexed = segments.mapIndexed { idx, segment -> segment.copy(segmentIndex = idx) }
                workoutDao.upsertSegments(reindexed)
            }
        }
    }

    private fun defaultLoadKindFor(isBodyweight: Boolean, isTimed: Boolean): LoadKind = when {
        isBodyweight -> LoadKind.BODYWEIGHT
        isTimed -> LoadKind.NO_LOAD
        else -> LoadKind.EXTERNAL_LOAD
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
