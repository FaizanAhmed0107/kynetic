package com.kernarix.kynetic.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kernarix.kynetic.core.database.entity.BodyRegionEntity
import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEquipmentCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.MuscleEntity
import com.kernarix.kynetic.core.database.entity.MuscleGroupEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration1To2Test {

    private val testDbName = "kynetic-migration-test.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        KyneticDatabase::class.java
    )

    @Test
    fun migrate1To2PreservesMetadataAndSupportsCatalogueQueries() = runTest {
        helper.createDatabase(testDbName, 1).apply {
            execSQL(
                """
                INSERT INTO catalogue_metadata (
                    id, catalogue_version, checksum, exercise_count, muscle_count, last_seeded_epoch_millis
                ) VALUES ('active_catalogue', '0.1.0-phase0', 'phase0-bootstrap', 0, 0, 1700000000000)
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            2,
            true,
            DatabaseMigrations.MIGRATION_1_2
        )
        migratedDb.close()

        val roomDb = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            KyneticDatabase::class.java,
            testDbName
        )
            .addMigrations(DatabaseMigrations.MIGRATION_1_2)
            .build()

        try {
            val existingMetadata = roomDb.catalogueMetadataDao().getMetadata()
            assertEquals("0.1.0-phase0", existingMetadata?.catalogueVersion)

            roomDb.anatomyDao().upsertBodyRegions(
                listOf(BodyRegionEntity(id = "upper_push", name = "Upper Push", sortOrder = 1))
            )
            roomDb.anatomyDao().upsertMuscleGroups(
                listOf(MuscleGroupEntity(id = "chest", bodyRegionId = "upper_push", name = "Chest", sortOrder = 1))
            )
            roomDb.anatomyDao().upsertMuscles(
                listOf(
                    MuscleEntity(
                        id = "pec_clavicular",
                        parentId = null,
                        bodyRegionId = "upper_push",
                        muscleGroupId = "chest",
                        name = "Pectoralis Major (Clavicular)",
                        commonName = "Upper Chest",
                        anatomicalLevel = "head",
                        sideMode = "left_right_specific",
                        depthLayer = "superficial",
                        description = "Clavicular head",
                        functionTags = listOf("shoulder_flexion"),
                        isVisibleIn3D = true,
                        meshNodeIds = listOf("muscle.pec_clavicular.left"),
                        source = "Kynetic pilot",
                        confidenceNotes = "Superficial",
                        revision = 1
                    )
                )
            )
            roomDb.exerciseDao().upsertEquipment(
                listOf(EquipmentEntity(id = "barbell", name = "Barbell", category = "free_weight"))
            )
            roomDb.exerciseDao().upsertExercises(
                listOf(
                    ExerciseEntity(
                        id = "barbell_bench_press",
                        slug = "barbell-bench-press",
                        name = "Barbell Bench Press",
                        description = "Horizontal chest press.",
                        instructions = listOf("Press bar up."),
                        formMistakes = emptyList(),
                        safetyNotes = emptyList(),
                        difficulty = "intermediate",
                        unilateralMode = "bilateral",
                        isBodyweight = false,
                        isTimed = false,
                        isCustom = false,
                        source = "Kynetic pilot",
                        revision = 1,
                        isArchived = false
                    )
                )
            )
            roomDb.exerciseDao().insertEquipmentCrossRefs(
                listOf(ExerciseEquipmentCrossRef(exerciseId = "barbell_bench_press", equipmentId = "barbell"))
            )
            roomDb.exerciseDao().upsertMappings(
                listOf(
                    ExerciseMuscleMappingEntity(
                        id = "map_1",
                        exerciseId = "barbell_bench_press",
                        variantId = null,
                        muscleRegionId = "pec_clavicular",
                        contributionLevel = 4,
                        role = "prime_mover",
                        confidence = "high",
                        rationale = "Primary horizontal press contributor.",
                        conditions = emptyList(),
                        sourceIds = listOf("src_1"),
                        reviewStatus = "published",
                        revision = 1
                    )
                )
            )
            roomDb.exerciseDao().upsertUserExerciseState(
                UserExerciseStateEntity(
                    exerciseId = "barbell_bench_press",
                    isFavorite = true,
                    userNotes = "Pause at chest",
                    lastPerformedEpochMillis = 1700000100000L
                )
            )

            val exercises = roomDb.exerciseDao().observeActiveExercisesWithRelations().first()
            assertEquals(1, exercises.size)
            assertTrue(exercises.first().userState?.isFavorite == true)
            assertEquals("Pause at chest", exercises.first().userState?.userNotes)
        } finally {
            roomDb.close()
        }
    }
}
