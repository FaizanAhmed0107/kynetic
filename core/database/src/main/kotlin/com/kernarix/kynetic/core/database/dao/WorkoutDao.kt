package com.kernarix.kynetic.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.kernarix.kynetic.core.database.entity.CompletedEntryWithSessionTime
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionWithEntries
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query(
        """
        SELECT * FROM workout_session
        WHERE status = 'IN_PROGRESS'
        ORDER BY started_at_epoch_millis DESC
        LIMIT 1
        """
    )
    fun observeActiveSession(): Flow<WorkoutSessionWithEntries?>

    @Transaction
    @Query("SELECT * FROM workout_session WHERE id = :sessionId LIMIT 1")
    fun observeSession(sessionId: String): Flow<WorkoutSessionWithEntries?>

    @Transaction
    @Query(
        """
        SELECT * FROM workout_session
        WHERE status = 'COMPLETED'
        ORDER BY started_at_epoch_millis DESC
        LIMIT :limit
        """
    )
    fun observeCompletedSessions(limit: Int): Flow<List<WorkoutSessionWithEntries>>

    @Transaction
    @Query(
        """
        SELECT * FROM workout_session
        WHERE status = 'COMPLETED'
          AND local_date_iso >= :startLocalDateIso
          AND local_date_iso <= :endLocalDateIso
        ORDER BY started_at_epoch_millis DESC
        """
    )
    fun observeCompletedSessionsInRange(
        startLocalDateIso: String,
        endLocalDateIso: String
    ): Flow<List<WorkoutSessionWithEntries>>

    @Transaction
    @Query(
        """
        SELECT * FROM workout_session
        WHERE status = 'COMPLETED'
        ORDER BY started_at_epoch_millis DESC
        """
    )
    fun observeAllCompletedSessionsWithEntries(): Flow<List<WorkoutSessionWithEntries>>

    @Transaction
    @Query("SELECT * FROM workout_session ORDER BY started_at_epoch_millis DESC")
    suspend fun getAllSessionsWithEntries(): List<WorkoutSessionWithEntries>

    @Query("SELECT id FROM workout_session")
    suspend fun getAllSessionIds(): List<String>

    @Query(
        """
        SELECT DISTINCT local_date_iso FROM workout_session
        WHERE status = 'COMPLETED' AND local_date_iso >= :sinceLocalDateIso
        """
    )
    fun observeCompletedTrainingDatesSince(sinceLocalDateIso: String): Flow<List<String>>

    @Transaction
    @Query(
        """
        SELECT e.*, s.started_at_epoch_millis AS session_started_at
        FROM workout_exercise_entry e
        INNER JOIN workout_session s ON s.id = e.workout_session_id
        WHERE s.status = 'COMPLETED' AND e.exercise_id IN (:exerciseIds)
        ORDER BY s.started_at_epoch_millis DESC
        """
    )
    fun observeCompletedEntriesForExercises(
        exerciseIds: List<String>
    ): Flow<List<CompletedEntryWithSessionTime>>

    @Transaction
    @Query(
        """
        SELECT * FROM workout_session
        WHERE status = 'IN_PROGRESS'
        ORDER BY started_at_epoch_millis DESC
        LIMIT 1
        """
    )
    suspend fun getActiveSession(): WorkoutSessionWithEntries?

    @Transaction
    @Query("SELECT * FROM workout_session WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionWithEntries(sessionId: String): WorkoutSessionWithEntries?

    @Query("SELECT * FROM workout_session WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionEntity(sessionId: String): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_exercise_entry WHERE id = :entryId LIMIT 1")
    suspend fun getEntryEntity(entryId: String): WorkoutExerciseEntryEntity?

    @Query("SELECT * FROM workout_exercise_entry WHERE workout_session_id = :sessionId ORDER BY position ASC")
    suspend fun getEntriesForSession(sessionId: String): List<WorkoutExerciseEntryEntity>

    @Query("SELECT COALESCE(MAX(position), -1) FROM workout_exercise_entry WHERE workout_session_id = :sessionId")
    suspend fun getMaxEntryPosition(sessionId: String): Int

    @Query("SELECT * FROM performed_set WHERE id = :setId LIMIT 1")
    suspend fun getSetEntity(setId: String): PerformedSetEntity?

    @Query("SELECT * FROM performed_set WHERE workout_exercise_entry_id = :entryId ORDER BY set_number ASC")
    suspend fun getSetsForEntry(entryId: String): List<PerformedSetEntity>

    @Query("SELECT COALESCE(MAX(set_number), 0) FROM performed_set WHERE workout_exercise_entry_id = :entryId")
    suspend fun getMaxSetNumber(entryId: String): Int

    @Query("SELECT * FROM set_segment WHERE id = :segmentId LIMIT 1")
    suspend fun getSegmentEntity(segmentId: String): SetSegmentEntity?

    @Query("SELECT * FROM set_segment WHERE performed_set_id = :setId ORDER BY segment_index ASC")
    suspend fun getSegmentsForSet(setId: String): List<SetSegmentEntity>

    @Query("SELECT COALESCE(MAX(segment_index), -1) FROM set_segment WHERE performed_set_id = :setId")
    suspend fun getMaxSegmentIndex(setId: String): Int

    @Upsert
    suspend fun upsertSession(session: WorkoutSessionEntity)

    @Upsert
    suspend fun upsertSessions(sessions: List<WorkoutSessionEntity>)

    @Query("DELETE FROM workout_session WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)

    @Query("DELETE FROM workout_session WHERE status = 'ABANDONED'")
    suspend fun deleteAbandonedSessions()

    @Query("DELETE FROM workout_session")
    suspend fun deleteAllSessions()

    @Upsert
    suspend fun upsertEntry(entry: WorkoutExerciseEntryEntity)

    @Upsert
    suspend fun upsertEntries(entries: List<WorkoutExerciseEntryEntity>)

    @Query("DELETE FROM workout_exercise_entry WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: String)

    @Upsert
    suspend fun upsertSet(set: PerformedSetEntity)

    @Upsert
    suspend fun upsertSets(sets: List<PerformedSetEntity>)

    @Query("DELETE FROM performed_set WHERE id = :setId")
    suspend fun deleteSetById(setId: String)

    @Upsert
    suspend fun upsertSegment(segment: SetSegmentEntity)

    @Upsert
    suspend fun upsertSegments(segments: List<SetSegmentEntity>)

    @Query("DELETE FROM set_segment WHERE id = :segmentId")
    suspend fun deleteSegmentById(segmentId: String)

    @Query("DELETE FROM set_segment WHERE performed_set_id = :setId")
    suspend fun deleteSegmentsForSet(setId: String)
}
