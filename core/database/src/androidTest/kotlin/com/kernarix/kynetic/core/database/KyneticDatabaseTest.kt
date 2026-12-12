package com.kernarix.kynetic.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity
import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseOverrideEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KyneticDatabaseTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        KyneticDatabase::class.java
    )

    private lateinit var database: KyneticDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, KyneticDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun upsertAndObserveCatalogueMetadata() = runTest {
        val dao = database.catalogueMetadataDao()
        val metadata = CatalogueMetadataEntity(
            catalogueVersion = "1.0.0",
            checksum = "abc123",
            exerciseCount = 25,
            muscleCount = 42,
            lastSeededEpochMillis = 1_700_000_000_000L
        )
        dao.upsert(metadata)

        val observed = dao.observeMetadata().first()
        assertEquals("1.0.0", observed?.catalogueVersion)
        assertEquals(25, observed?.exerciseCount)
    }

    @Test
    fun customCatalogueTablesRoundTrip() = runTest {
        val customDao = database.customCatalogueDao()
        customDao.upsertOverride(
            UserExerciseOverrideEntity(
                exerciseId = "barbell_bench_press",
                customName = "Paused Bench",
                updatedAtEpochMillis = 1_765_000_000_000L
            )
        )
        customDao.upsertCustomMappings(
            listOf(
                CustomMappingEntity(
                    id = "cmap_1",
                    exerciseId = "barbell_bench_press",
                    variantId = null,
                    muscleRegionId = "pec_sternal",
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "HIGH",
                    rationale = "Test",
                    conditions = emptyList(),
                    revision = 1,
                    updatedAtEpochMillis = 1_765_000_000_000L
                )
            )
        )
        customDao.upsertUserTags(
            listOf(
                UserTagEntity(
                    id = "tag_1",
                    exerciseId = "barbell_bench_press",
                    tag = "Strength",
                    tagNormalized = "strength",
                    createdAtEpochMillis = 1_765_000_000_000L
                )
            )
        )

        assertEquals("Paused Bench", customDao.getOverride("barbell_bench_press")?.customName)
        assertEquals(1, customDao.getCustomMappingsForExercise("barbell_bench_press").size)
        assertEquals(1, customDao.getAllUserTags().size)
    }

    @Test
    fun migrateFromVersion1Through4PreservesDataAndSchema() {
        val dbName = "migration-test-db"
        migrationHelper.createDatabase(dbName, 1).apply {
            execSQL(
                """
                INSERT INTO catalogue_metadata (id, catalogue_version, checksum, exercise_count, muscle_count, last_seeded_epoch_millis)
                VALUES (1, '1.0.0', 'abc', 26, 44, 1000)
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            dbName,
            4,
            true,
            DatabaseMigrations.MIGRATION_1_2,
            DatabaseMigrations.MIGRATION_2_3,
            DatabaseMigrations.MIGRATION_3_4
        )
        migrated.query("SELECT catalogue_version, exercise_count FROM catalogue_metadata WHERE id = 1").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals("1.0.0", cursor.getString(0))
            assertEquals(26, cursor.getInt(1))
        }
        migrated.close()
    }

    @Test
    fun migrateFromVersion3To4PreservesWorkoutsSegmentsAndUserStates() {
        val dbName = "migration-v3-v4-db"
        migrationHelper.createDatabase(dbName, 3).apply {
            execSQL(
                """
                INSERT INTO catalogue_metadata (id, catalogue_version, checksum, exercise_count, muscle_count, last_seeded_epoch_millis)
                VALUES (1, '1.0.0-pilot', 'pilot-v1', 26, 44, 1000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO exercise (id, slug, name, description, instructions, form_mistakes, safety_notes, difficulty, unilateral_mode, is_bodyweight, is_timed, is_custom, source, revision, is_archived)
                VALUES ('barbell_bench_press', 'barbell-bench-press', 'Barbell Bench Press', 'Chest press', '[]', '[]', '[]', 'INTERMEDIATE', 'BILATERAL', 0, 0, 0, 'pilot', 1, 0)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO user_exercise_state (exercise_id, is_favorite, user_notes, last_performed_epoch_millis)
                VALUES ('barbell_bench_press', 1, 'Pinky on ring', 1765000000000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO workout_session (id, name, started_at_epoch_millis, ended_at_epoch_millis, local_date_iso, timezone_id, status, notes, template_id)
                VALUES ('sess_1', 'Push A', 1765000000000, 1765003600000, '2026-12-09', 'UTC', 'COMPLETED', 'Solid', NULL)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO workout_exercise_entry (id, workout_session_id, exercise_id, exercise_name_snapshot, position, variant_id, variant_name_snapshot, setup_notes, rest_target_seconds, notes, mapping_revision_snapshot, is_bodyweight, is_timed)
                VALUES ('entry_1', 'sess_1', 'barbell_bench_press', 'Barbell Bench Press', 0, NULL, NULL, '', 120, '', 1, 0, 0)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO performed_set (id, workout_exercise_entry_id, set_number, set_type, is_completed, rpe, rir, is_failure, rest_seconds_after, notes, completed_at_epoch_millis)
                VALUES ('set_1', 'entry_1', 1, 'DROP', 1, 9.0, 1, 0, 90, '', 1765001000000)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO set_segment (id, performed_set_id, segment_index, load_kg, load_kind, reps, duration_seconds, distance_meters, assistance_kg, side, notes)
                VALUES
                  ('seg_1', 'set_1', 0, 100.0, 'EXTERNAL_LOAD', 8, NULL, NULL, NULL, 'BILATERAL', ''),
                  ('seg_2', 'set_1', 1, 80.0, 'EXTERNAL_LOAD', 6, NULL, NULL, NULL, 'BILATERAL', '')
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            dbName,
            4,
            true,
            DatabaseMigrations.MIGRATION_3_4
        )
        migrated.query("SELECT name, status FROM workout_session WHERE id = 'sess_1'").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals("Push A", cursor.getString(0))
            assertEquals("COMPLETED", cursor.getString(1))
        }
        migrated.query("SELECT COUNT(*), SUM(load_kg * reps) FROM set_segment WHERE performed_set_id = 'set_1'").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
            assertEquals(1280.0, cursor.getDouble(1), 0.001)
        }
        migrated.query("SELECT is_favorite, user_notes FROM user_exercise_state WHERE exercise_id = 'barbell_bench_press'").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
            assertEquals("Pinky on ring", cursor.getString(1))
        }
        migrated.query("SELECT COUNT(*) FROM user_exercise_override").use { cursor ->
            assertEquals(true, cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        migrated.close()
    }
}
