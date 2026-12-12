package com.kernarix.kynetic.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration2To3Test {

    private val testDbName = "kynetic-migration-2-3-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        KyneticDatabase::class.java
    )

    @Test
    fun migrate2To3PreservesCatalogueAndSupportsMultiSegmentWorkouts() = runTest {
        helper.createDatabase(testDbName, 2).apply {
            execSQL(
                """
                INSERT INTO catalogue_metadata (
                    id, catalogue_version, checksum, exercise_count, muscle_count, last_seeded_epoch_millis
                ) VALUES ('active_catalogue', '1.0.0-pilot', 'pilot-v1-001', 26, 44, 1700000000000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO user_exercise_state (
                    exercise_id, is_favorite, user_notes, last_performed_epoch_millis
                ) VALUES ('barbell_bench_press', 1, 'Touch mid sternum', NULL)
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            3,
            true,
            DatabaseMigrations.MIGRATION_2_3
        )
        migratedDb.close()

        val roomDb = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            KyneticDatabase::class.java,
            testDbName
        )
            .addMigrations(DatabaseMigrations.MIGRATION_1_2, DatabaseMigrations.MIGRATION_2_3)
            .build()

        try {
            assertEquals("1.0.0-pilot", roomDb.catalogueMetadataDao().getMetadata()?.catalogueVersion)
            assertEquals(true, roomDb.exerciseDao().getUserExerciseState("barbell_bench_press")?.isFavorite)

            val workoutDao = roomDb.workoutDao()
            workoutDao.upsertSession(
                WorkoutSessionEntity(
                    id = "session_1",
                    name = "Push Day",
                    startedAtEpochMillis = 1700000100000L,
                    endedAtEpochMillis = null,
                    localDateIso = "2026-12-11",
                    timezoneId = "UTC",
                    status = "IN_PROGRESS",
                    notes = "",
                    templateId = null
                )
            )
            workoutDao.upsertEntry(
                WorkoutExerciseEntryEntity(
                    id = "entry_1",
                    workoutSessionId = "session_1",
                    exerciseId = "barbell_bench_press",
                    exerciseNameSnapshot = "Barbell Bench Press",
                    position = 0,
                    variantId = null,
                    variantNameSnapshot = null,
                    setupNotes = "",
                    restTargetSeconds = 120,
                    notes = "",
                    mappingRevisionSnapshot = 1,
                    isBodyweight = false,
                    isTimed = false
                )
            )
            workoutDao.upsertSet(
                PerformedSetEntity(
                    id = "set_1",
                    workoutExerciseEntryId = "entry_1",
                    setNumber = 1,
                    setType = "DROP",
                    isCompleted = true,
                    rpe = 9.0,
                    rir = 1,
                    isFailure = false,
                    restSecondsAfter = 90,
                    notes = "",
                    completedAtEpochMillis = 1700000200000L
                )
            )
            workoutDao.upsertSegments(
                listOf(
                    SetSegmentEntity(
                        id = "seg_1",
                        performedSetId = "set_1",
                        segmentIndex = 0,
                        loadKg = 80.0,
                        loadKind = "EXTERNAL_LOAD",
                        reps = 8,
                        durationSeconds = null,
                        distanceMeters = null,
                        assistanceKg = null,
                        side = "BOTH",
                        notes = ""
                    ),
                    SetSegmentEntity(
                        id = "seg_2",
                        performedSetId = "set_1",
                        segmentIndex = 1,
                        loadKg = 60.0,
                        loadKind = "EXTERNAL_LOAD",
                        reps = 6,
                        durationSeconds = null,
                        distanceMeters = null,
                        assistanceKg = null,
                        side = "BOTH",
                        notes = ""
                    )
                )
            )

            val active = workoutDao.observeActiveSession().first()
            assertEquals("Push Day", active?.session?.name)
            assertEquals(1, active?.entries?.size)
            assertEquals(2, active?.entries?.first()?.sets?.first()?.segments?.size)
        } finally {
            roomDb.close()
        }
    }
}
