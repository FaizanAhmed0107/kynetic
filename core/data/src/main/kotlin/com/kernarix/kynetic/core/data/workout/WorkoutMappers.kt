package com.kernarix.kynetic.core.data.workout

import com.kernarix.kynetic.core.database.entity.CompletedEntryWithSessionTime
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.PerformedSetWithSegments
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryWithSets
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionWithEntries
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus

fun WorkoutSessionWithEntries.toDomain(): WorkoutSession = WorkoutSession(
    id = session.id,
    name = session.name,
    startedAtEpochMillis = session.startedAtEpochMillis,
    endedAtEpochMillis = session.endedAtEpochMillis,
    localDateIso = session.localDateIso,
    timezoneId = session.timezoneId,
    status = parseSessionStatus(session.status),
    notes = session.notes,
    templateId = session.templateId,
    entries = entries
        .sortedBy { it.entry.position }
        .map { it.toDomain() }
)

fun WorkoutExerciseEntryWithSets.toDomain(): WorkoutExerciseEntry = entry.toDomain(
    sets = sets
        .sortedBy { it.set.setNumber }
        .map { it.toDomain() }
)

fun WorkoutExerciseEntryEntity.toDomain(
    sets: List<PerformedSet> = emptyList()
): WorkoutExerciseEntry = WorkoutExerciseEntry(
    id = id,
    workoutSessionId = workoutSessionId,
    exerciseId = exerciseId,
    exerciseNameSnapshot = exerciseNameSnapshot,
    position = position,
    variantId = variantId,
    variantNameSnapshot = variantNameSnapshot,
    setupNotes = setupNotes,
    restTargetSeconds = restTargetSeconds,
    notes = notes,
    mappingRevisionSnapshot = mappingRevisionSnapshot,
    isBodyweight = isBodyweight,
    isTimed = isTimed,
    sets = sets
)

fun PerformedSetWithSegments.toDomain(): PerformedSet = set.toDomain(
    segments = segments
        .sortedBy { it.segmentIndex }
        .map { it.toDomain() }
)

fun PerformedSetEntity.toDomain(
    segments: List<SetSegment> = emptyList()
): PerformedSet = PerformedSet(
    id = id,
    workoutExerciseEntryId = workoutExerciseEntryId,
    setNumber = setNumber,
    setType = parseSetType(setType),
    isCompleted = isCompleted,
    rpe = rpe,
    rir = rir,
    isFailure = isFailure,
    restSecondsAfter = restSecondsAfter,
    notes = notes,
    completedAtEpochMillis = completedAtEpochMillis,
    segments = segments
)

fun SetSegmentEntity.toDomain(): SetSegment = SetSegment(
    id = id,
    performedSetId = performedSetId,
    segmentIndex = segmentIndex,
    loadKg = loadKg,
    loadKind = parseLoadKind(loadKind),
    reps = reps,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    assistanceKg = assistanceKg,
    side = parseExecutionSide(side),
    notes = notes
)

fun CompletedEntryWithSessionTime.toPreviousPerformance(): PreviousExercisePerformance? {
    val completedSets = sets
        .sortedBy { it.set.setNumber }
        .map { it.toDomain() }
        .filter { it.isCompleted }
    if (completedSets.isEmpty()) return null
    return PreviousExercisePerformance(
        exerciseId = entry.exerciseId,
        variantId = entry.variantId,
        performedAtEpochMillis = sessionStartedAtEpochMillis,
        sets = completedSets
    )
}

fun resolveMappingRevisionSnapshot(
    exercise: ExerciseWithRelations,
    variantId: String?,
    customMappings: List<com.kernarix.kynetic.core.database.entity.CustomMappingEntity> = emptyList()
): Int {
    val relevantMappingRevs = exercise.mappings
        .filter { it.variantId == null || it.variantId == variantId }
        .map { it.revision }
    val customMappingRevs = customMappings
        .filter { it.variantId == null || it.variantId == variantId }
        .map { it.revision }
    val variantRev = variantId?.let { id ->
        exercise.variants.firstOrNull { it.id == id }?.revision
    }
    return (listOfNotNull(exercise.exercise.revision, variantRev) + relevantMappingRevs + customMappingRevs).maxOrNull() ?: 1
}

fun parseSessionStatus(raw: String): WorkoutSessionStatus =
    WorkoutSessionStatus.entries.firstOrNull { it.name == raw.uppercase() }
        ?: WorkoutSessionStatus.IN_PROGRESS

fun parseSetType(raw: String): SetType =
    SetType.entries.firstOrNull { it.name == raw.uppercase() } ?: SetType.WORKING

fun parseLoadKind(raw: String): LoadKind =
    LoadKind.entries.firstOrNull { it.name == raw.uppercase() } ?: LoadKind.EXTERNAL_LOAD

fun parseExecutionSide(raw: String): ExecutionSide =
    ExecutionSide.entries.firstOrNull { it.name == raw.uppercase() } ?: ExecutionSide.BOTH
