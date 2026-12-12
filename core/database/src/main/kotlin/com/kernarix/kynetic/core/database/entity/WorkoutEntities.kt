package com.kernarix.kynetic.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "workout_session",
    indices = [
        Index(value = ["status"]),
        Index(value = ["local_date_iso"]),
        Index(value = ["started_at_epoch_millis"])
    ]
)
data class WorkoutSessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String?,
    @ColumnInfo(name = "started_at_epoch_millis")
    val startedAtEpochMillis: Long,
    @ColumnInfo(name = "ended_at_epoch_millis")
    val endedAtEpochMillis: Long?,
    @ColumnInfo(name = "local_date_iso")
    val localDateIso: String,
    @ColumnInfo(name = "timezone_id")
    val timezoneId: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "notes")
    val notes: String,
    @ColumnInfo(name = "template_id")
    val templateId: String? = null
)

@Entity(
    tableName = "workout_exercise_entry",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["workout_session_id"]),
        Index(value = ["exercise_id"])
    ]
)
data class WorkoutExerciseEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "workout_session_id")
    val workoutSessionId: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "exercise_name_snapshot")
    val exerciseNameSnapshot: String,
    @ColumnInfo(name = "position")
    val position: Int,
    @ColumnInfo(name = "variant_id")
    val variantId: String?,
    @ColumnInfo(name = "variant_name_snapshot")
    val variantNameSnapshot: String?,
    @ColumnInfo(name = "setup_notes")
    val setupNotes: String,
    @ColumnInfo(name = "rest_target_seconds")
    val restTargetSeconds: Int?,
    @ColumnInfo(name = "notes")
    val notes: String,
    @ColumnInfo(name = "mapping_revision_snapshot")
    val mappingRevisionSnapshot: Int,
    @ColumnInfo(name = "is_bodyweight")
    val isBodyweight: Boolean,
    @ColumnInfo(name = "is_timed")
    val isTimed: Boolean
)

@Entity(
    tableName = "performed_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_exercise_entry_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["workout_exercise_entry_id"])
    ]
)
data class PerformedSetEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "workout_exercise_entry_id")
    val workoutExerciseEntryId: String,
    @ColumnInfo(name = "set_number")
    val setNumber: Int,
    @ColumnInfo(name = "set_type")
    val setType: String,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,
    @ColumnInfo(name = "rpe")
    val rpe: Double?,
    @ColumnInfo(name = "rir")
    val rir: Int?,
    @ColumnInfo(name = "is_failure")
    val isFailure: Boolean,
    @ColumnInfo(name = "rest_seconds_after")
    val restSecondsAfter: Int?,
    @ColumnInfo(name = "notes")
    val notes: String,
    @ColumnInfo(name = "completed_at_epoch_millis")
    val completedAtEpochMillis: Long?
)

@Entity(
    tableName = "set_segment",
    foreignKeys = [
        ForeignKey(
            entity = PerformedSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["performed_set_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["performed_set_id"])
    ]
)
data class SetSegmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "performed_set_id")
    val performedSetId: String,
    @ColumnInfo(name = "segment_index")
    val segmentIndex: Int,
    @ColumnInfo(name = "load_kg")
    val loadKg: Double?,
    @ColumnInfo(name = "load_kind")
    val loadKind: String,
    @ColumnInfo(name = "reps")
    val reps: Int?,
    @ColumnInfo(name = "duration_seconds")
    val durationSeconds: Int?,
    @ColumnInfo(name = "distance_meters")
    val distanceMeters: Double?,
    @ColumnInfo(name = "assistance_kg")
    val assistanceKg: Double?,
    @ColumnInfo(name = "side")
    val side: String,
    @ColumnInfo(name = "notes")
    val notes: String
)

data class PerformedSetWithSegments(
    @Embedded val set: PerformedSetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "performed_set_id"
    )
    val segments: List<SetSegmentEntity>
)

data class WorkoutExerciseEntryWithSets(
    @Embedded val entry: WorkoutExerciseEntryEntity,
    @Relation(
        entity = PerformedSetEntity::class,
        parentColumn = "id",
        entityColumn = "workout_exercise_entry_id"
    )
    val sets: List<PerformedSetWithSegments>
)

data class CompletedEntryWithSessionTime(
    @Embedded val entry: WorkoutExerciseEntryEntity,
    @ColumnInfo(name = "session_started_at")
    val sessionStartedAtEpochMillis: Long,
    @Relation(
        entity = PerformedSetEntity::class,
        parentColumn = "id",
        entityColumn = "workout_exercise_entry_id"
    )
    val sets: List<PerformedSetWithSegments>
)

data class WorkoutSessionWithEntries(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        entity = WorkoutExerciseEntryEntity::class,
        parentColumn = "id",
        entityColumn = "workout_session_id"
    )
    val entries: List<WorkoutExerciseEntryWithSets>
)
