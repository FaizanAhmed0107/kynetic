package com.kernarix.kynetic.core.data.catalogue

import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseAliasEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.MovementPatternEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.dataio.catalogue.MuscleDto
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.ExerciseSortOrder
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.ReviewStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueMappersTest {

    private val pecSternal = Muscle(
        id = "pec_sternal",
        parentId = null,
        bodyRegionId = "upper_push",
        muscleGroupId = "chest",
        name = "Pectoralis Major (Sternal)",
        commonName = "Mid Chest",
        anatomicalLevel = AnatomicalLevel.HEAD,
        sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
        depthLayer = MuscleDepthLayer.SUPERFICIAL,
        description = "Sternal head",
        functionTags = listOf("horizontal_adduction"),
        isVisibleIn3D = true,
        meshNodeIds = listOf("muscle.pec_sternal.left"),
        source = "pilot",
        confidenceNotes = "High",
        revision = 1
    )

    private val tricepsLateral = Muscle(
        id = "triceps_lateral_head",
        parentId = null,
        bodyRegionId = "upper_push",
        muscleGroupId = "triceps",
        name = "Triceps Brachii (Lateral Head)",
        commonName = "Outer Triceps",
        anatomicalLevel = AnatomicalLevel.HEAD,
        sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
        depthLayer = MuscleDepthLayer.SUPERFICIAL,
        description = "Lateral head",
        functionTags = listOf("elbow_extension"),
        isVisibleIn3D = true,
        meshNodeIds = listOf("muscle.triceps_lateral_head.left"),
        source = "pilot",
        confidenceNotes = "High",
        revision = 1
    )

    private val lats = Muscle(
        id = "latissimus_dorsi",
        parentId = null,
        bodyRegionId = "upper_pull",
        muscleGroupId = "back",
        name = "Latissimus Dorsi",
        commonName = "Lats",
        anatomicalLevel = AnatomicalLevel.MUSCLE,
        sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
        depthLayer = MuscleDepthLayer.SUPERFICIAL,
        description = "Lats",
        functionTags = listOf("shoulder_adduction"),
        isVisibleIn3D = true,
        meshNodeIds = listOf("muscle.latissimus_dorsi.left"),
        source = "pilot",
        confidenceNotes = "High",
        revision = 1
    )

    private val musclesById = mapOf(
        pecSternal.id to pecSternal,
        tricepsLateral.id to tricepsLateral,
        lats.id to lats
    )

    @Test
    fun resolveEffectiveContributionsMergesBaseAndVariantOverrides() {
        val base = listOf(
            ExerciseMuscleMapping(
                id = "m1",
                exerciseId = "bench",
                variantId = null,
                muscleRegionId = pecSternal.id,
                contributionLevel = ContributionLevel.PRIME_MOVER,
                role = "prime_mover",
                confidence = ConfidenceLevel.HIGH,
                rationale = "Primary",
                conditions = emptyList(),
                sourceIds = listOf("src_1"),
                reviewStatus = ReviewStatus.PUBLISHED,
                revision = 1
            ),
            ExerciseMuscleMapping(
                id = "m2",
                exerciseId = "bench",
                variantId = null,
                muscleRegionId = tricepsLateral.id,
                contributionLevel = ContributionLevel.MODERATE_CONTRIBUTOR,
                role = "moderate_contributor",
                confidence = ConfidenceLevel.MEDIUM,
                rationale = "Assists lockout",
                conditions = emptyList(),
                sourceIds = listOf("src_1"),
                reviewStatus = ReviewStatus.PUBLISHED,
                revision = 1
            )
        )
        val closeGripOverrides = listOf(
            ExerciseMuscleMapping(
                id = "m3",
                exerciseId = "bench",
                variantId = "close_grip",
                muscleRegionId = tricepsLateral.id,
                contributionLevel = ContributionLevel.PRIME_MOVER,
                role = "prime_mover",
                confidence = ConfidenceLevel.HIGH,
                rationale = "Narrow grip shifts demand to triceps",
                conditions = emptyList(),
                sourceIds = listOf("src_1"),
                reviewStatus = ReviewStatus.PUBLISHED,
                revision = 1
            ),
            ExerciseMuscleMapping(
                id = "m4",
                exerciseId = "bench",
                variantId = "close_grip",
                muscleRegionId = pecSternal.id,
                contributionLevel = ContributionLevel.STRONG_SYNERGIST,
                role = "strong_synergist",
                confidence = ConfidenceLevel.MEDIUM,
                rationale = "Still strong synergist",
                conditions = emptyList(),
                sourceIds = listOf("src_1"),
                reviewStatus = ReviewStatus.PUBLISHED,
                revision = 1
            )
        )

        val resolved = resolveEffectiveContributions(base, closeGripOverrides, musclesById)

        assertEquals(2, resolved.size)
        assertEquals(tricepsLateral.id, resolved[0].muscle.id)
        assertEquals(ContributionLevel.PRIME_MOVER, resolved[0].mapping.contributionLevel)
        assertTrue(resolved[0].isVariantOverride)

        assertEquals(pecSternal.id, resolved[1].muscle.id)
        assertEquals(ContributionLevel.STRONG_SYNERGIST, resolved[1].mapping.contributionLevel)
        assertTrue(resolved[1].isVariantOverride)

        val baseResolved = resolveEffectiveContributions(base, emptyList(), musclesById)
        assertEquals(pecSternal.id, baseResolved[0].muscle.id)
        assertFalse(baseResolved[0].isVariantOverride)
    }

    @Test
    fun filterAndSortExercisesMatchesAliasesEquipmentMusclesAndSortsRecentlyUsed() {
        val benchRow = ExerciseWithRelations(
            exercise = ExerciseEntity(
                id = "bench",
                slug = "barbell-bench-press",
                name = "Barbell Bench Press",
                description = "Flat press",
                instructions = listOf("Press"),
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
            aliases = listOf(
                ExerciseAliasEntity("bench", "Flat Bench", "flat bench")
            ),
            equipment = listOf(EquipmentEntity("barbell", "Barbell", "free_weight")),
            movementPatterns = listOf(MovementPatternEntity("horizontal_push", "Horizontal Push", "")),
            categories = emptyList(),
            variants = listOf(ExerciseVariantEntity("close_grip", "bench", "Close Grip", "Hands in", 1)),
            mappings = listOf(
                ExerciseMuscleMappingEntity(
                    id = "map1",
                    exerciseId = "bench",
                    variantId = null,
                    muscleRegionId = pecSternal.id,
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "high",
                    rationale = "Primary",
                    conditions = emptyList(),
                    sourceIds = listOf("src"),
                    reviewStatus = "published",
                    revision = 1
                )
            ),
            userState = UserExerciseStateEntity("bench", isFavorite = true, userNotes = "", lastPerformedEpochMillis = 500L)
        )

        val pulldownRow = ExerciseWithRelations(
            exercise = ExerciseEntity(
                id = "pulldown",
                slug = "lat-pulldown",
                name = "Lat Pulldown",
                description = "Vertical pull",
                instructions = listOf("Pull"),
                formMistakes = emptyList(),
                safetyNotes = emptyList(),
                difficulty = "beginner",
                unilateralMode = "bilateral",
                isBodyweight = false,
                isTimed = false,
                isCustom = false,
                source = "pilot",
                revision = 1,
                isArchived = false
            ),
            aliases = listOf(
                ExerciseAliasEntity("pulldown", "Wide-Grip Pulldown", "wide-grip pulldown")
            ),
            equipment = listOf(EquipmentEntity("cable", "Cable Machine", "cable")),
            movementPatterns = listOf(MovementPatternEntity("vertical_pull", "Vertical Pull", "")),
            categories = emptyList(),
            variants = emptyList(),
            mappings = listOf(
                ExerciseMuscleMappingEntity(
                    id = "map2",
                    exerciseId = "pulldown",
                    variantId = null,
                    muscleRegionId = lats.id,
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "high",
                    rationale = "Primary",
                    conditions = emptyList(),
                    sourceIds = listOf("src"),
                    reviewStatus = "published",
                    revision = 1
                )
            ),
            userState = UserExerciseStateEntity("pulldown", isFavorite = false, userNotes = "", lastPerformedEpochMillis = 900L)
        )

        val rows = listOf(pulldownRow, benchRow)

        // Alias search
        val aliasMatches = filterAndSortExercises(rows, musclesById, ExerciseSearchQuery(query = "flat bench"))
        assertEquals(listOf("bench"), aliasMatches.map { it.exercise.id })

        // Muscle common name search
        val muscleMatches = filterAndSortExercises(rows, musclesById, ExerciseSearchQuery(query = "lats"))
        assertEquals(listOf("pulldown"), muscleMatches.map { it.exercise.id })

        // Favorites filter
        val favMatches = filterAndSortExercises(rows, musclesById, ExerciseSearchQuery(favoritesOnly = true))
        assertEquals(listOf("bench"), favMatches.map { it.exercise.id })

        // Sort recently used
        val recentOrder = filterAndSortExercises(rows, musclesById, ExerciseSearchQuery(sortOrder = ExerciseSortOrder.RECENTLY_USED))
        assertEquals(listOf("pulldown", "bench"), recentOrder.map { it.exercise.id })
    }

    @Test
    fun sortMusclesTopologicallyPlacesParentsBeforeChildren() {
        val child = MuscleDto(
            id = "child_head",
            parentId = "parent_group",
            bodyRegionId = "r1",
            muscleGroupId = "g1",
            name = "Child",
            anatomicalLevel = "head",
            sideMode = "bilateral",
            depthLayer = "superficial",
            description = "",
            functionTags = emptyList(),
            isVisibleIn3D = false,
            meshNodeIds = emptyList(),
            source = "pilot",
            confidenceNotes = "",
            revision = 1
        )
        val parent = child.copy(id = "parent_group", parentId = null, anatomicalLevel = "muscle")

        val sorted = sortMusclesTopologically(listOf(child, parent))
        assertEquals(listOf("parent_group", "child_head"), sorted.map { it.id })
    }
}
