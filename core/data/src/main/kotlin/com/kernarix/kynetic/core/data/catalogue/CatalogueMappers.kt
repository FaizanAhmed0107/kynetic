package com.kernarix.kynetic.core.data.catalogue

import com.kernarix.kynetic.core.database.entity.BodyRegionEntity
import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryEntity
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.MappingSourceEntity
import com.kernarix.kynetic.core.database.entity.MovementPatternEntity
import com.kernarix.kynetic.core.database.entity.MuscleEntity
import com.kernarix.kynetic.core.database.entity.MuscleGroupEntity
import com.kernarix.kynetic.core.dataio.catalogue.MuscleDto
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.BodyRegion
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.Equipment
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseCategory
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.ExerciseSortOrder
import com.kernarix.kynetic.core.model.ExerciseVariant
import com.kernarix.kynetic.core.model.MappingSource
import com.kernarix.kynetic.core.model.MovementPattern
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleGroup
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.UnilateralMode

fun BodyRegionEntity.toDomain(): BodyRegion = BodyRegion(
    id = id,
    name = name,
    sortOrder = sortOrder
)

fun MuscleGroupEntity.toDomain(): MuscleGroup = MuscleGroup(
    id = id,
    bodyRegionId = bodyRegionId,
    name = name,
    sortOrder = sortOrder
)

fun MuscleEntity.toDomain(): Muscle = Muscle(
    id = id,
    parentId = parentId,
    bodyRegionId = bodyRegionId,
    muscleGroupId = muscleGroupId,
    name = name,
    commonName = commonName,
    anatomicalLevel = when (anatomicalLevel.lowercase()) {
        "group" -> AnatomicalLevel.GROUP
        "muscle" -> AnatomicalLevel.MUSCLE
        "head" -> AnatomicalLevel.HEAD
        else -> AnatomicalLevel.REGION
    },
    sideMode = when (sideMode.lowercase()) {
        "bilateral" -> MuscleSideMode.BILATERAL
        "left_right_specific" -> MuscleSideMode.LEFT_RIGHT_SPECIFIC
        else -> MuscleSideMode.MIDLINE
    },
    depthLayer = when (depthLayer.lowercase()) {
        "superficial" -> MuscleDepthLayer.SUPERFICIAL
        "intermediate" -> MuscleDepthLayer.INTERMEDIATE
        else -> MuscleDepthLayer.DEEP
    },
    description = description,
    functionTags = functionTags,
    isVisibleIn3D = isVisibleIn3D,
    meshNodeIds = meshNodeIds,
    source = source,
    confidenceNotes = confidenceNotes,
    revision = revision
)

fun EquipmentEntity.toDomain(): Equipment = Equipment(
    id = id,
    name = name,
    category = category
)

fun MovementPatternEntity.toDomain(): MovementPattern = MovementPattern(
    id = id,
    name = name,
    description = description
)

fun ExerciseCategoryEntity.toDomain(): ExerciseCategory = ExerciseCategory(
    id = id,
    name = name
)

fun MappingSourceEntity.toDomain(): MappingSource = MappingSource(
    id = id,
    title = title,
    authorOrOrg = authorOrOrg,
    url = url,
    accessDate = accessDate,
    licenseNote = licenseNote
)

fun ExerciseVariantEntity.toDomain(): ExerciseVariant = ExerciseVariant(
    id = id,
    exerciseId = exerciseId,
    name = name,
    setupNotes = setupNotes,
    revision = revision
)

fun ExerciseMuscleMappingEntity.toDomain(): ExerciseMuscleMapping = ExerciseMuscleMapping(
    id = id,
    exerciseId = exerciseId,
    variantId = variantId,
    muscleRegionId = muscleRegionId,
    contributionLevel = ContributionLevel.fromLevel(contributionLevel),
    role = role,
    confidence = when (confidence.lowercase()) {
        "high" -> ConfidenceLevel.HIGH
        "medium" -> ConfidenceLevel.MEDIUM
        else -> ConfidenceLevel.LOW
    },
    rationale = rationale,
    conditions = conditions,
    sourceIds = sourceIds,
    reviewStatus = when (reviewStatus.lowercase()) {
        "published" -> ReviewStatus.PUBLISHED
        "reviewed" -> ReviewStatus.REVIEWED
        else -> ReviewStatus.DRAFT
    },
    revision = revision
)

fun ExerciseWithRelations.toDomainExercise(): Exercise = Exercise(
    id = exercise.id,
    slug = exercise.slug,
    name = exercise.name,
    aliases = aliases.map { it.alias }.sorted(),
    description = exercise.description,
    instructions = exercise.instructions,
    formMistakes = exercise.formMistakes,
    safetyNotes = exercise.safetyNotes,
    equipmentIds = equipment.map { it.id },
    movementPatternIds = movementPatterns.map { it.id },
    categoryIds = categories.map { it.id },
    difficulty = when (exercise.difficulty?.lowercase()) {
        "beginner" -> ExerciseDifficulty.BEGINNER
        "intermediate" -> ExerciseDifficulty.INTERMEDIATE
        "advanced" -> ExerciseDifficulty.ADVANCED
        else -> null
    },
    unilateralMode = when (exercise.unilateralMode.lowercase()) {
        "bilateral" -> UnilateralMode.BILATERAL
        "unilateral" -> UnilateralMode.UNILATERAL
        "alternating" -> UnilateralMode.ALTERNATING
        else -> UnilateralMode.EITHER
    },
    isBodyweight = exercise.isBodyweight,
    isTimed = exercise.isTimed,
    isCustom = exercise.isCustom,
    source = exercise.source,
    revision = exercise.revision,
    isArchived = exercise.isArchived
)

fun resolveEffectiveContributions(
    baseMappings: List<ExerciseMuscleMapping>,
    variantOverrides: List<ExerciseMuscleMapping>,
    musclesById: Map<String, Muscle>
): List<ExerciseMuscleContribution> {
    val merged = linkedMapOf<String, Pair<ExerciseMuscleMapping, Boolean>>()
    baseMappings
        .filter { it.contributionLevel != ContributionLevel.NONE }
        .forEach { mapping ->
            merged[mapping.muscleRegionId] = mapping to false
        }
    variantOverrides.forEach { overrideMapping ->
        if (overrideMapping.contributionLevel == ContributionLevel.NONE) {
            merged.remove(overrideMapping.muscleRegionId)
        } else {
            merged[overrideMapping.muscleRegionId] = overrideMapping to true
        }
    }
    return merged.values.mapNotNull { (mapping, isOverride) ->
        val muscle = musclesById[mapping.muscleRegionId] ?: return@mapNotNull null
        ExerciseMuscleContribution(
            muscle = muscle,
            mapping = mapping,
            isVariantOverride = isOverride
        )
    }.sortedWith(
        compareByDescending<ExerciseMuscleContribution> { it.mapping.contributionLevel.level }
            .thenBy { it.muscle.commonName ?: it.muscle.name }
    )
}

fun ExerciseWithRelations.toDetail(
    musclesById: Map<String, Muscle>,
    sourcesById: Map<String, MappingSource>
): ExerciseDetail {
    val domainMappings = mappings
        .map { it.toDomain() }
        .filter { it.reviewStatus == ReviewStatus.PUBLISHED || it.reviewStatus == ReviewStatus.REVIEWED }
    val baseMappings = domainMappings.filter { it.variantId == null }
    val baseContributions = resolveEffectiveContributions(
        baseMappings = baseMappings,
        variantOverrides = emptyList(),
        musclesById = musclesById
    )
    val domainVariants = variants.map { it.toDomain() }.sortedBy { it.name }
    val variantContributions = domainVariants.associate { variant ->
        val overrides = domainMappings.filter { it.variantId == variant.id }
        variant.id to resolveEffectiveContributions(
            baseMappings = baseMappings,
            variantOverrides = overrides,
            musclesById = musclesById
        )
    }
    return ExerciseDetail(
        exercise = toDomainExercise(),
        equipment = equipment.map { it.toDomain() }.sortedBy { it.name },
        movementPatterns = movementPatterns.map { it.toDomain() }.sortedBy { it.name },
        categories = categories.map { it.toDomain() }.sortedBy { it.name },
        variants = domainVariants,
        baseContributions = baseContributions,
        variantContributions = variantContributions,
        sourcesById = sourcesById,
        isFavorite = userState?.isFavorite == true,
        userNotes = userState?.userNotes.orEmpty()
    )
}

fun filterAndSortExercises(
    rows: List<ExerciseWithRelations>,
    musclesById: Map<String, Muscle>,
    query: ExerciseSearchQuery
): List<ExerciseListItem> {
    val normalizedQuery = query.query.trim().lowercase()

    return rows.mapNotNull { row ->
        val activeMappings = row.mappings
            .map { it.toDomain() }
            .filter { it.contributionLevel != ContributionLevel.NONE }
        val contributedMuscles = activeMappings.mapNotNull { musclesById[it.muscleRegionId] }

        if (query.favoritesOnly && row.userState?.isFavorite != true) return@mapNotNull null
        if (query.equipmentId != null && row.equipment.none { it.id == query.equipmentId }) return@mapNotNull null
        if (query.movementPatternId != null && row.movementPatterns.none { it.id == query.movementPatternId }) return@mapNotNull null
        if (query.categoryId != null && row.categories.none { it.id == query.categoryId }) return@mapNotNull null
        if (query.difficulty != null) {
            val domainDifficulty = row.toDomainExercise().difficulty
            if (domainDifficulty != query.difficulty) return@mapNotNull null
        }
        if (query.muscleId != null && contributedMuscles.none { it.id == query.muscleId }) return@mapNotNull null
        if (query.muscleGroupId != null && contributedMuscles.none { it.muscleGroupId == query.muscleGroupId }) return@mapNotNull null

        if (normalizedQuery.isNotEmpty()) {
            val matches = buildList {
                add(row.exercise.name)
                add(row.exercise.slug)
                row.aliases.forEach { add(it.alias) }
                row.equipment.forEach { add(it.name) }
                row.movementPatterns.forEach { add(it.name) }
                contributedMuscles.forEach { muscle ->
                    add(muscle.name)
                    muscle.commonName?.let { add(it) }
                }
            }.any { candidate -> candidate.lowercase().contains(normalizedQuery) }
            if (!matches) return@mapNotNull null
        }

        val baseMappings = activeMappings.filter { it.variantId == null }
        val primeMovers = baseMappings
            .filter { it.contributionLevel == ContributionLevel.PRIME_MOVER }
            .mapNotNull { m -> musclesById[m.muscleRegionId]?.let { it.commonName ?: it.name } }
            .distinct()
            .sorted()
        val secondaryCount = baseMappings
            .filter {
                it.contributionLevel == ContributionLevel.STRONG_SYNERGIST ||
                    it.contributionLevel == ContributionLevel.MODERATE_CONTRIBUTOR ||
                    it.contributionLevel == ContributionLevel.STABILIZER
            }
            .map { it.muscleRegionId }
            .distinct()
            .size

        ExerciseListItem(
            exercise = row.toDomainExercise(),
            primeMoverLabels = primeMovers,
            secondaryContributorCount = secondaryCount,
            equipmentNames = row.equipment.map { it.name }.sorted(),
            movementPatternNames = row.movementPatterns.map { it.name }.sorted(),
            isFavorite = row.userState?.isFavorite == true,
            lastPerformedEpochMillis = row.userState?.lastPerformedEpochMillis
        )
    }.let { items ->
        when (query.sortOrder) {
            ExerciseSortOrder.ALPHABETICAL -> items.sortedBy { it.exercise.name.lowercase() }
            ExerciseSortOrder.RECENTLY_USED -> items.sortedWith(
                compareByDescending<ExerciseListItem> { it.lastPerformedEpochMillis ?: Long.MIN_VALUE }
                    .thenBy { it.exercise.name.lowercase() }
            )
        }
    }
}

fun sortMusclesTopologically(muscles: List<MuscleDto>): List<MuscleDto> {
    val byId = muscles.associateBy { it.id }
    val visited = mutableSetOf<String>()
    val result = mutableListOf<MuscleDto>()

    fun visit(muscle: MuscleDto) {
        if (!visited.add(muscle.id)) return
        val parent = muscle.parentId?.let { byId[it] }
        if (parent != null) visit(parent)
        result += muscle
    }

    muscles.forEach(::visit)
    return result
}
