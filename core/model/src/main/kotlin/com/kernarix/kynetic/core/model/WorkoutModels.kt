package com.kernarix.kynetic.core.model

enum class WorkoutSessionStatus {
    IN_PROGRESS,
    COMPLETED,
    ABANDONED
}

enum class SetType {
    WARMUP,
    WORKING,
    DROP,
    REST_PAUSE,
    CLUSTER,
    FAILURE,
    ASSISTED,
    BODYWEIGHT,
    TIMED,
    OTHER
}

enum class LoadKind {
    EXTERNAL_LOAD,
    BODYWEIGHT,
    ASSISTED,
    NO_LOAD
}

enum class ExecutionSide {
    BOTH,
    LEFT,
    RIGHT,
    ALTERNATING,
    NOT_APPLICABLE
}

data class SetSegment(
    val id: String,
    val performedSetId: String,
    val segmentIndex: Int,
    val loadKg: Double?,
    val loadKind: LoadKind,
    val reps: Int?,
    val durationSeconds: Int? = null,
    val distanceMeters: Double? = null,
    val assistanceKg: Double? = null,
    val side: ExecutionSide = ExecutionSide.BOTH,
    val notes: String = ""
)

data class PerformedSet(
    val id: String,
    val workoutExerciseEntryId: String,
    val setNumber: Int,
    val setType: SetType,
    val isCompleted: Boolean,
    val rpe: Double? = null,
    val rir: Int? = null,
    val isFailure: Boolean = false,
    val restSecondsAfter: Int? = null,
    val notes: String = "",
    val completedAtEpochMillis: Long? = null,
    val segments: List<SetSegment>
)

data class WorkoutExerciseEntry(
    val id: String,
    val workoutSessionId: String,
    val exerciseId: String,
    val exerciseNameSnapshot: String,
    val position: Int,
    val variantId: String? = null,
    val variantNameSnapshot: String? = null,
    val setupNotes: String = "",
    val restTargetSeconds: Int? = null,
    val notes: String = "",
    val mappingRevisionSnapshot: Int = 1,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val sets: List<PerformedSet> = emptyList()
)

data class WorkoutSession(
    val id: String,
    val name: String?,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long?,
    val localDateIso: String,
    val timezoneId: String,
    val status: WorkoutSessionStatus,
    val notes: String = "",
    val templateId: String? = null,
    val entries: List<WorkoutExerciseEntry> = emptyList()
)

data class WorkoutSessionSummary(
    val id: String,
    val name: String,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long?,
    val localDateIso: String,
    val status: WorkoutSessionStatus,
    val exerciseCount: Int,
    val completedSetCount: Int,
    val totalSegmentCount: Int,
    val externalVolumeKg: Double
)

data class PreviousExercisePerformance(
    val exerciseId: String,
    val variantId: String?,
    val performedAtEpochMillis: Long,
    val sets: List<PerformedSet>
)
