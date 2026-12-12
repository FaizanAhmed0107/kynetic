package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PreviousExercisePerformance
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun observeActiveSession(): Flow<WorkoutSession?>
    fun observeSession(sessionId: String): Flow<WorkoutSession?>
    fun observeCompletedSessions(limit: Int = 20): Flow<List<WorkoutSessionSummary>>
    fun observeCompletedSessionDetailsInRange(
        startLocalDateIso: String,
        endLocalDateIso: String
    ): Flow<List<WorkoutSession>>
    fun observeAllCompletedSessionDetails(): Flow<List<WorkoutSession>>
    fun observeRecentTrainingDates(sinceLocalDateIso: String): Flow<Set<String>>
    fun observeLatestPerformanceForExercises(
        exerciseIds: List<String>
    ): Flow<Map<String, PreviousExercisePerformance>>

    suspend fun startOrResumeWorkout(name: String? = null): Result<WorkoutSession>
    suspend fun updateSessionMetadata(
        sessionId: String,
        name: String?,
        notes: String
    ): Result<Unit>

    suspend fun finishWorkout(sessionId: String): Result<WorkoutSession>
    suspend fun abandonWorkout(sessionId: String): Result<Unit>
    suspend fun deleteWorkout(sessionId: String): Result<Unit>
    suspend fun duplicateCompletedWorkoutAsActive(sessionId: String): Result<WorkoutSession>

    suspend fun addExerciseToSession(
        sessionId: String,
        exerciseId: String,
        variantId: String? = null
    ): Result<WorkoutExerciseEntry>

    suspend fun removeExerciseFromSession(entryId: String): Result<Unit>
    suspend fun moveExerciseInSession(
        sessionId: String,
        entryId: String,
        moveUp: Boolean
    ): Result<Unit>

    suspend fun selectVariantForEntry(
        entryId: String,
        variantId: String?
    ): Result<Unit>

    suspend fun updateEntryNotes(entryId: String, notes: String): Result<Unit>
    suspend fun updateEntryRestTarget(entryId: String, restTargetSeconds: Int?): Result<Unit>

    suspend fun addSetToEntry(
        entryId: String,
        setType: SetType? = null,
        copyLastSet: Boolean = true
    ): Result<PerformedSet>

    suspend fun duplicateSet(setId: String): Result<PerformedSet>
    suspend fun deleteSet(setId: String): Result<Unit>
    suspend fun updateSet(
        setId: String,
        setType: SetType,
        isCompleted: Boolean,
        rpe: Double?,
        rir: Int?,
        isFailure: Boolean,
        restSecondsAfter: Int?,
        notes: String
    ): Result<Unit>

    suspend fun applyPreviousSetSuggestion(
        setId: String,
        sourceSet: PerformedSet
    ): Result<Unit>

    suspend fun addSegmentToSet(
        setId: String,
        copyLastSegment: Boolean = true
    ): Result<SetSegment>

    suspend fun updateSegment(
        segmentId: String,
        loadKg: Double?,
        loadKind: LoadKind,
        reps: Int?,
        durationSeconds: Int?,
        distanceMeters: Double?,
        assistanceKg: Double?,
        side: ExecutionSide,
        notes: String
    ): Result<Unit>

    suspend fun removeSegment(segmentId: String): Result<Unit>
    suspend fun moveSegment(
        setId: String,
        segmentId: String,
        moveUp: Boolean
    ): Result<Unit>
}
