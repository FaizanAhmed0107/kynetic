package com.kernarix.kynetic.core.data.catalogue

import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseAliasEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.MuscleEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.UserExerciseOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueOverrideAndMappingMergeTest {

    private val pecMuscle = MuscleEntity(
        id = "pec_sternal",
        parentId = null,
        bodyRegionId = "upper_body",
        muscleGroupId = "chest",
        name = "Pectoralis Major (Sternal)",
        commonName = "Mid Chest",
        anatomicalLevel = "region",
        sideMode = "bilateral",
        depthLayer = "superficial",
        description = "",
        functionTags = emptyList(),
        isVisibleIn3D = true,
        meshNodeIds = listOf("muscle.pec_sternal.left"),
        source = "pilot",
        confidenceNotes = "",
        revision = 1
    ).toDomain()

    private val deltMuscle = MuscleEntity(
        id = "deltoid_anterior",
        parentId = null,
        bodyRegionId = "upper_body",
        muscleGroupId = "shoulders",
        name = "Anterior Deltoid",
        commonName = "Front Delt",
        anatomicalLevel = "head",
        sideMode = "bilateral",
        depthLayer = "superficial",
        description = "",
        functionTags = emptyList(),
        isVisibleIn3D = true,
        meshNodeIds = listOf("muscle.deltoid_anterior.left"),
        source = "pilot",
        confidenceNotes = "",
        revision = 1
    ).toDomain()

    private val musclesById = mapOf(
        pecMuscle.id to pecMuscle,
        deltMuscle.id to deltMuscle
    )

    private val builtInRow = ExerciseWithRelations(
        exercise = ExerciseEntity(
            id = "barbell_bench_press",
            slug = "barbell-bench-press",
            name = "Barbell Bench Press",
            description = "Original description",
            instructions = listOf("Original step 1"),
            formMistakes = emptyList(),
            safetyNotes = emptyList(),
            difficulty = "intermediate",
            unilateralMode = "bilateral",
            isBodyweight = false,
            isTimed = false,
            isCustom = false,
            source = "pilot",
            revision = 1,
            isArchived = false
        ),
        aliases = listOf(ExerciseAliasEntity("barbell_bench_press", "Flat Bench", "flat bench")),
        equipment = listOf(EquipmentEntity("barbell", "Barbell", "free_weights")),
        movementPatterns = emptyList(),
        categories = emptyList(),
        variants = emptyList(),
        mappings = listOf(
            ExerciseMuscleMappingEntity(
                id = "m_pec",
                exerciseId = "barbell_bench_press",
                variantId = null,
                muscleRegionId = "pec_sternal",
                contributionLevel = 4,
                role = "prime_mover",
                confidence = "high",
                rationale = "Built-in rationale",
                conditions = emptyList(),
                sourceIds = emptyList(),
                reviewStatus = "published",
                revision = 1
            )
        ),
        userState = UserExerciseStateEntity("barbell_bench_press", isFavorite = true)
    )

    @Test
    fun builtInOverrideAndCustomMappingSupersedeDefaultsNonDestructively() {
        val override = UserExerciseOverride(
            exerciseId = "barbell_bench_press",
            customName = "Competition Bench Press",
            customAliases = listOf("Comp Bench"),
            customDescription = "Custom description",
            customInstructions = listOf("Pause at chest"),
            customNotes = "Ring finger on ring"
        )
        val customMappings = listOf(
            CustomMappingEntity(
                id = "cmap_delt",
                exerciseId = "barbell_bench_press",
                variantId = null,
                muscleRegionId = "deltoid_anterior",
                contributionLevel = 4,
                role = "prime_mover",
                confidence = "high",
                rationale = "User shoulder focus",
                conditions = emptyList(),
                revision = 2,
                updatedAtEpochMillis = 2_000L
            )
        )
        val tags = listOf(
            UserTagEntity("t1", "barbell_bench_press", "Push A", "push a", 1_000L)
        )

        val detail = builtInRow.toDetail(
            musclesById = musclesById,
            sourcesById = emptyMap(),
            override = override,
            customMappings = customMappings,
            userTags = tags
        )

        assertEquals("Competition Bench Press", detail.exercise.name)
        assertEquals(listOf("Comp Bench"), detail.exercise.aliases)
        assertEquals("Custom description", detail.exercise.description)
        assertEquals(listOf("Pause at chest"), detail.exercise.instructions)
        assertTrue(detail.exercise.hasOverride)
        assertTrue(detail.hasCustomMappings)
        assertEquals(listOf("Push A"), detail.userTags)

        // Custom base mapping replaced built-in pec mapping with deltoid_anterior
        assertEquals(1, detail.baseContributions.size)
        assertEquals("deltoid_anterior", detail.baseContributions.first().muscle.id)
        assertEquals(ContributionLevel.PRIME_MOVER, detail.baseContributions.first().mapping.contributionLevel)

        // Original built-in row remains untouched if override/custom mapping are cleared
        val resetDetail = builtInRow.toDetail(musclesById = musclesById, sourcesById = emptyMap())
        assertEquals("Barbell Bench Press", resetDetail.exercise.name)
        assertEquals("pec_sternal", resetDetail.baseContributions.first().muscle.id)
    }

    @Test
    fun filterAndSortRespectsTagsCustomOnlyAndArchived() {
        val customRow = builtInRow.copy(
            exercise = builtInRow.exercise.copy(
                id = "custom_archived",
                slug = "custom-archived",
                name = "Archived Fly",
                isCustom = true,
                isArchived = true
            ),
            userState = null
        )
        val tagsByEx = mapOf(
            "barbell_bench_press" to listOf(UserTagEntity("t1", "barbell_bench_press", "Chest Day", "chest day", 1_000L))
        )

        val defaultList = filterAndSortExercises(
            rows = listOf(builtInRow, customRow),
            musclesById = musclesById,
            query = ExerciseSearchQuery(),
            userTagsByExerciseId = tagsByEx
        )
        assertEquals(listOf("barbell_bench_press"), defaultList.map { it.exercise.id })

        val taggedSearch = filterAndSortExercises(
            rows = listOf(builtInRow, customRow),
            musclesById = musclesById,
            query = ExerciseSearchQuery(tag = "Chest Day"),
            userTagsByExerciseId = tagsByEx
        )
        assertEquals(1, taggedSearch.size)

        val archivedIncluded = filterAndSortExercises(
            rows = listOf(builtInRow, customRow),
            musclesById = musclesById,
            query = ExerciseSearchQuery(customOnly = true, includeArchivedCustom = true),
            userTagsByExerciseId = tagsByEx
        )
        assertEquals(listOf("custom_archived"), archivedIncluded.map { it.exercise.id })
    }
}
