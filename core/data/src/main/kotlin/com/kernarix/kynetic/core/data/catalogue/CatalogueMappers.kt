package com.kernarix.kynetic.core.data.catalogue

import com.kernarix.kynetic.core.database.entity.BodyRegionEntity
import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryEntity
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.MappingSourceEntity
import com.kernarix.kynetic.core.database.entity.MovementPatternEntity
import com.kernarix.kynetic.core.database.entity.MuscleEntity
import com.kernarix.kynetic.core.database.entity.MuscleGroupEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseOverrideEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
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
import com.kernarix.kynetic.core.model.UserExerciseOverride
import kotlinx.serialization.json.Json

private val CatalogueJson = Json {
    ignoreUnknownKeys = true
}

fun encodeNullableStringList(values: List<String>?): String? =
    values?.let { CatalogueJson.encodeToString(it) }

fun decodeNullableStringList(raw: String?): List<String>? =
    raw?.let {
        runCatching { CatalogueJson.decodeFromString<List<String>>(it) }.getOrNull()
    }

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
    confidence = parseConfidence(confidence),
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

fun CustomMappingEntity.toDomainMapping(): ExerciseMuscleMapping = ExerciseMuscleMapping(
    id = id,
    exerciseId = exerciseId,
    variantId = variantId,
    muscleRegionId = muscleRegionId,
    contributionLevel = ContributionLevel.fromLevel(contributionLevel),
    role = role,
    confidence = parseConfidence(confidence),
    rationale = rationale,
    conditions = conditions,
    sourceIds = emptyList(),
    reviewStatus = ReviewStatus.PUBLISHED,
    revision = revision
)

fun UserExerciseOverrideEntity.toDomain(): UserExerciseOverride = UserExerciseOverride(
    exerciseId = exerciseId,
    customName = customName,
    customAliases = decodeNullableStringList(customAliasesJson),
    customDescription = customDescription,
    customInstructions = decodeNullableStringList(customInstructionsJson),
    customNotes = customNotes,
    isArchivedOverride = isArchivedOverride,
    updatedAtEpochMillis = updatedAtEpochMillis
)

fun UserExerciseOverrideEntity.hasActiveChanges(): Boolean =
    customName != null ||
        customAliasesJson != null ||
        customDescription != null ||
        customInstructionsJson != null ||
        customNotes != null ||
        isArchivedOverride

fun mergeExerciseMappings(
    builtInMappings: List<ExerciseMuscleMapping>,
    customMappings: List<ExerciseMuscleMapping>
): List<ExerciseMuscleMapping> {
    if (customMappings.isEmpty()) return builtInMappings
    val customScopes = customMappings.map { it.variantId }.toSet()
    val keptBuiltIn = builtInMappings.filter { it.variantId !in customScopes }
    return keptBuiltIn + customMappings
}

fun mergeAllMappingsByExercise(
    builtInMappings: List<ExerciseMuscleMapping>,
    customMappings: List<ExerciseMuscleMapping>
): Map<String, List<ExerciseMuscleMapping>> {
    val builtInByEx = builtInMappings.groupBy { it.exerciseId }
    val customByEx = customMappings.groupBy { it.exerciseId }
    val allExerciseIds = builtInByEx.keys + customByEx.keys
    return allExerciseIds.associateWith { exId ->
        mergeExerciseMappings(
            builtInMappings = builtInByEx[exId].orEmpty(),
            customMappings = customByEx[exId].orEmpty()
        )
    }
}

fun ExerciseWithRelations.toDomainExercise(
    override: UserExerciseOverride? = null,
    userTags: List<String> = emptyList()
): Exercise {
    val effectiveName = override?.customName?.takeIf { it.isNotBlank() } ?: exercise.name
    val effectiveAliases = (override?.customAliases ?: aliases.map { it.alias }).sorted()
    val effectiveDescription = override?.customDescription ?: exercise.description
    val effectiveInstructions = override?.customInstructions ?: exercise.instructions
    val effectiveArchived = exercise.isArchived || (override?.isArchivedOverride == true)
    val hasOverride = override != null && (
        override.customName != null ||
            override.customAliases != null ||
            override.customDescription != null ||
            override.customInstructions != null ||
            override.customNotes != null ||
            override.isArchivedOverride
        )

    return Exercise(
        id = exercise.id,
        slug = exercise.slug,
        name = effectiveName,
        aliases = effectiveAliases,
        description = effectiveDescription,
        instructions = effectiveInstructions,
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
        isArchived = effectiveArchived,
        hasOverride = hasOverride,
        userTags = userTags.sorted()
    )
}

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
    sourcesById: Map<String, MappingSource>,
    override: UserExerciseOverride? = null,
    customMappings: List<CustomMappingEntity> = emptyList(),
    userTags: List<UserTagEntity> = emptyList()
): ExerciseDetail {
    val builtInMappings = mappings
        .map { it.toDomain() }
        .filter { it.reviewStatus == ReviewStatus.PUBLISHED || it.reviewStatus == ReviewStatus.REVIEWED }
    val domainCustomMappings = customMappings.map { it.toDomainMapping() }
    val effectiveMappings = mergeExerciseMappings(builtInMappings, domainCustomMappings)

    val baseMappings = effectiveMappings.filter { it.variantId == null }
    val baseContributions = resolveEffectiveContributions(
        baseMappings = baseMappings,
        variantOverrides = emptyList(),
        musclesById = musclesById
    )
    val domainVariants = variants.map { it.toDomain() }.sortedBy { it.name }
    val variantContributions = domainVariants.associate { variant ->
        val overrides = effectiveMappings.filter { it.variantId == variant.id }
        variant.id to resolveEffectiveContributions(
            baseMappings = baseMappings,
            variantOverrides = overrides,
            musclesById = musclesById
        )
    }
    val tagNames = userTags.map { it.tag }.distinct().sorted()

    return ExerciseDetail(
        exercise = toDomainExercise(override = override, userTags = tagNames),
        equipment = equipment.map { it.toDomain() }.sortedBy { it.name },
        movementPatterns = movementPatterns.map { it.toDomain() }.sortedBy { it.name },
        categories = categories.map { it.toDomain() }.sortedBy { it.name },
        variants = domainVariants,
        baseContributions = baseContributions,
        variantContributions = variantContributions,
        sourcesById = sourcesById,
        isFavorite = userState?.isFavorite == true,
        userNotes = userState?.userNotes.orEmpty(),
        override = override,
        hasCustomMappings = customMappings.isNotEmpty(),
        userTags = tagNames
    )
}

fun filterAndSortExercises(
    rows: List<ExerciseWithRelations>,
    musclesById: Map<String, Muscle>,
    query: ExerciseSearchQuery,
    overridesByExerciseId: Map<String, UserExerciseOverride> = emptyMap(),
    customMappingsByExerciseId: Map<String, List<CustomMappingEntity>> = emptyMap(),
    userTagsByExerciseId: Map<String, List<UserTagEntity>> = emptyMap()
): List<ExerciseListItem> {
    val normalizedQuery = query.query.trim().lowercase()
    val normalizedTagFilter = query.tag?.trim()?.lowercase()

    return rows.mapNotNull { row ->
        val override = overridesByExerciseId[row.exercise.id]
        val tags = userTagsByExerciseId[row.exercise.id].orEmpty().map { it.tag }
        val domainExercise = row.toDomainExercise(override = override, userTags = tags)

        if (!query.includeArchivedCustom && domainExercise.isArchived) return@mapNotNull null
        if (query.customOnly && !domainExercise.isCustom) return@mapNotNull null
        if (normalizedTagFilter != null && tags.none { it.trim().lowercase() == normalizedTagFilter }) {
            return@mapNotNull null
        }

        val effectiveMappings = mergeExerciseMappings(
            builtInMappings = row.mappings.map { it.toDomain() },
            customMappings = customMappingsByExerciseId[row.exercise.id].orEmpty().map { it.toDomainMapping() }
        ).filter { it.contributionLevel != ContributionLevel.NONE }

        val contributedMuscles = effectiveMappings.mapNotNull { musclesById[it.muscleRegionId] }

        if (query.favoritesOnly && row.userState?.isFavorite != true) return@mapNotNull null
        if (query.equipmentId != null && row.equipment.none { it.id == query.equipmentId }) return@mapNotNull null
        if (query.movementPatternId != null && row.movementPatterns.none { it.id == query.movementPatternId }) return@mapNotNull null
        if (query.categoryId != null && row.categories.none { it.id == query.categoryId }) return@mapNotNull null
        if (query.difficulty != null && domainExercise.difficulty != query.difficulty) return@mapNotNull null
        if (query.muscleId != null && contributedMuscles.none { it.id == query.muscleId }) return@mapNotNull null
        if (query.muscleGroupId != null && contributedMuscles.none { it.muscleGroupId == query.muscleGroupId }) return@mapNotNull null

        if (normalizedQuery.isNotEmpty()) {
            val matches = buildList {
                add(domainExercise.name)
                add(domainExercise.slug)
                domainExercise.aliases.forEach { add(it) }
                tags.forEach { add(it) }
                row.equipment.forEach { add(it.name) }
                row.movementPatterns.forEach { add(it.name) }
                contributedMuscles.forEach { muscle ->
                    add(muscle.name)
                    muscle.commonName?.let { add(it) }
                }
            }.any { candidate -> candidate.lowercase().contains(normalizedQuery) }
            if (!matches) return@mapNotNull null
        }

        val baseMappings = effectiveMappings.filter { it.variantId == null }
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
            exercise = domainExercise,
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

private fun parseConfidence(raw: String): ConfidenceLevel = when (raw.lowercase()) {
    "high" -> ConfidenceLevel.HIGH
    "medium" -> ConfidenceLevel.MEDIUM
    else -> ConfidenceLevel.LOW
}
