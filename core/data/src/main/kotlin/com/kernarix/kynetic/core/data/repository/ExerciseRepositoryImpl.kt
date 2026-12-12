package com.kernarix.kynetic.core.data.repository

import androidx.room.withTransaction
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.data.catalogue.encodeNullableStringList
import com.kernarix.kynetic.core.data.catalogue.filterAndSortExercises
import com.kernarix.kynetic.core.data.catalogue.toDetail
import com.kernarix.kynetic.core.data.catalogue.toDomain
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.CustomCatalogueDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseAliasEntity
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEquipmentCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMovementPatternCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseOverrideEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.UserExerciseOverride
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val database: KyneticDatabase,
    private val exerciseDao: ExerciseDao,
    private val anatomyDao: AnatomyDao,
    private val customCatalogueDao: CustomCatalogueDao,
    private val timeProvider: TimeProvider,
    private val dispatcherProvider: DispatcherProvider
) : ExerciseRepository {

    override fun observeExercises(query: ExerciseSearchQuery): Flow<List<ExerciseListItem>> =
        combine(
            exerciseDao.observeAllExercisesWithRelations(),
            anatomyDao.observeMuscles(),
            customCatalogueDao.observeOverrides(),
            customCatalogueDao.observeCustomMappings(),
            customCatalogueDao.observeUserTags()
        ) { exerciseRows, muscleRows, overrides, customMappings, userTags ->
            val musclesById = muscleRows.associate { it.id to it.toDomain() }
            val overridesByExerciseId = overrides.associate { it.exerciseId to it.toDomain() }
            val customMappingsByExerciseId = customMappings.groupBy { it.exerciseId }
            val userTagsByExerciseId = userTags.groupBy { it.exerciseId }

            filterAndSortExercises(
                rows = exerciseRows,
                musclesById = musclesById,
                query = query,
                overridesByExerciseId = overridesByExerciseId,
                customMappingsByExerciseId = customMappingsByExerciseId,
                userTagsByExerciseId = userTagsByExerciseId
            )
        }.flowOn(dispatcherProvider.default)

    override fun observeExerciseDetail(exerciseId: String): Flow<ExerciseDetail?> =
        combine(
            combine(
                exerciseDao.observeExerciseWithRelations(exerciseId),
                anatomyDao.observeMuscles(),
                exerciseDao.observeMappingSources()
            ) { exerciseRow, muscleRows, sourceRows ->
                Triple(exerciseRow, muscleRows, sourceRows)
            },
            combine(
                customCatalogueDao.observeOverride(exerciseId),
                customCatalogueDao.observeCustomMappingsForExercise(exerciseId),
                customCatalogueDao.observeUserTagsForExercise(exerciseId)
            ) { overrideEntity, customMappings, userTags ->
                Triple(overrideEntity, customMappings, userTags)
            }
        ) { (exerciseRow, muscleRows, sourceRows), (overrideEntity, customMappings, userTags) ->
            exerciseRow?.let { row ->
                val musclesById = muscleRows.associate { it.id to it.toDomain() }
                val sourcesById = sourceRows.associate { it.id to it.toDomain() }
                row.toDetail(
                    musclesById = musclesById,
                    sourcesById = sourcesById,
                    override = overrideEntity?.toDomain(),
                    customMappings = customMappings,
                    userTags = userTags
                )
            }
        }.flowOn(dispatcherProvider.default)

    override fun observeFilterOptions(): Flow<ExerciseFilterOptions> =
        combine(
            anatomyDao.observeMuscleGroups(),
            exerciseDao.observeEquipment(),
            exerciseDao.observeMovementPatterns(),
            exerciseDao.observeCategories(),
            customCatalogueDao.observeUserTags()
        ) { groups, equipment, patterns, categories, userTags ->
            ExerciseFilterOptions(
                muscleGroups = groups.map { it.toDomain() },
                equipment = equipment.map { it.toDomain() },
                movementPatterns = patterns.map { it.toDomain() },
                categories = categories.map { it.toDomain() },
                userTags = userTags.map { it.tag }.distinct().sortedBy { it.lowercase() }
            )
        }.flowOn(dispatcherProvider.default)

    override suspend fun toggleFavorite(exerciseId: String) {
        withContext(dispatcherProvider.io) {
            val existing = exerciseDao.getUserExerciseState(exerciseId)
            val updated = existing?.copy(isFavorite = !existing.isFavorite)
                ?: UserExerciseStateEntity(exerciseId = exerciseId, isFavorite = true)
            exerciseDao.upsertUserExerciseState(updated)
        }
    }

    override suspend fun updateUserNotes(exerciseId: String, notes: String) {
        withContext(dispatcherProvider.io) {
            val existing = exerciseDao.getUserExerciseState(exerciseId)
            val updated = existing?.copy(userNotes = notes)
                ?: UserExerciseStateEntity(exerciseId = exerciseId, userNotes = notes)
            exerciseDao.upsertUserExerciseState(updated)
        }
    }

    override suspend fun createCustomExercise(draft: CustomExerciseDraft): Result<String> =
        withContext(dispatcherProvider.io) {
            runCatching {
                val trimmedName = draft.name.trim()
                require(trimmedName.isNotEmpty()) { "Exercise name cannot be empty." }

                val now = timeProvider.nowEpochMillis()
                val exerciseId = draft.id?.takeIf { it.isNotBlank() }
                    ?: "custom_${toSlugBase(trimmedName)}_${UUID.randomUUID().toString().take(8)}"

                database.withTransaction {
                    val uniqueSlug = resolveUniqueSlug(trimmedName, excludingExerciseId = null)
                    val entity = ExerciseEntity(
                        id = exerciseId,
                        slug = uniqueSlug,
                        name = trimmedName,
                        description = draft.description.trim(),
                        instructions = draft.instructions.map { it.trim() }.filter { it.isNotEmpty() },
                        formMistakes = draft.formMistakes.map { it.trim() }.filter { it.isNotEmpty() },
                        safetyNotes = draft.safetyNotes.map { it.trim() }.filter { it.isNotEmpty() },
                        difficulty = draft.difficulty?.name,
                        unilateralMode = draft.unilateralMode.name,
                        isBodyweight = draft.isBodyweight,
                        isTimed = draft.isTimed,
                        isCustom = true,
                        source = "user_custom",
                        revision = 1,
                        isArchived = false
                    )
                    exerciseDao.upsertExercise(entity)
                    replaceExerciseAssociations(exerciseId, draft)
                    replaceCustomMappingsInternal(exerciseId, draft.mappings, now, revision = 1)
                    replaceUserTagsInternal(exerciseId, draft.tags, now)
                }
                exerciseId
            }
        }

    override suspend fun updateCustomExercise(
        exerciseId: String,
        draft: CustomExerciseDraft
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            val trimmedName = draft.name.trim()
            require(trimmedName.isNotEmpty()) { "Exercise name cannot be empty." }

            val now = timeProvider.nowEpochMillis()
            database.withTransaction {
                val existing = checkNotNull(exerciseDao.getExerciseById(exerciseId)) {
                    "Custom exercise '$exerciseId' not found."
                }
                require(existing.isCustom) {
                    "Built-in exercises cannot be overwritten directly; save an override instead."
                }
                val uniqueSlug = resolveUniqueSlug(trimmedName, excludingExerciseId = exerciseId)
                val nextRevision = existing.revision + 1
                exerciseDao.upsertExercise(
                    existing.copy(
                        slug = uniqueSlug,
                        name = trimmedName,
                        description = draft.description.trim(),
                        instructions = draft.instructions.map { it.trim() }.filter { it.isNotEmpty() },
                        formMistakes = draft.formMistakes.map { it.trim() }.filter { it.isNotEmpty() },
                        safetyNotes = draft.safetyNotes.map { it.trim() }.filter { it.isNotEmpty() },
                        difficulty = draft.difficulty?.name,
                        unilateralMode = draft.unilateralMode.name,
                        isBodyweight = draft.isBodyweight,
                        isTimed = draft.isTimed,
                        revision = nextRevision
                    )
                )
                replaceExerciseAssociations(exerciseId, draft)
                replaceCustomMappingsInternal(exerciseId, draft.mappings, now, revision = nextRevision)
                replaceUserTagsInternal(exerciseId, draft.tags, now)
            }
        }
    }

    override suspend fun duplicateExerciseAsCustom(
        sourceExerciseId: String,
        customName: String?
    ): Result<String> = withContext(dispatcherProvider.io) {
        runCatching {
            val now = timeProvider.nowEpochMillis()
            database.withTransaction {
                val source = checkNotNull(exerciseDao.getExerciseWithRelations(sourceExerciseId)) {
                    "Source exercise '$sourceExerciseId' not found."
                }
                val override = customCatalogueDao.getOverride(sourceExerciseId)?.toDomain()
                val sourceCustomMappings = customCatalogueDao.getCustomMappingsForExercise(sourceExerciseId)
                val sourceTags = customCatalogueDao.getAllUserTags().filter { it.exerciseId == sourceExerciseId }

                val baseName = override?.customName?.takeIf { it.isNotBlank() } ?: source.exercise.name
                val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() } ?: "$baseName (Custom)"
                val newId = "custom_${toSlugBase(resolvedName)}_${UUID.randomUUID().toString().take(8)}"
                val uniqueSlug = resolveUniqueSlug(resolvedName, excludingExerciseId = null)

                val effectiveAliases = override?.customAliases ?: source.aliases.map { it.alias }
                val effectiveDescription = override?.customDescription ?: source.exercise.description
                val effectiveInstructions = override?.customInstructions ?: source.exercise.instructions

                exerciseDao.upsertExercise(
                    source.exercise.copy(
                        id = newId,
                        slug = uniqueSlug,
                        name = resolvedName,
                        description = effectiveDescription,
                        instructions = effectiveInstructions,
                        isCustom = true,
                        source = "user_duplicate:${source.exercise.id}",
                        revision = 1,
                        isArchived = false
                    )
                )
                exerciseDao.insertAliases(
                    effectiveAliases.distinct().map { alias ->
                        ExerciseAliasEntity(
                            exerciseId = newId,
                            alias = alias,
                            aliasNormalized = alias.trim().lowercase()
                        )
                    }
                )
                exerciseDao.insertEquipmentCrossRefs(
                    source.equipment.map { ExerciseEquipmentCrossRef(exerciseId = newId, equipmentId = it.id) }
                )
                exerciseDao.insertMovementPatternCrossRefs(
                    source.movementPatterns.map {
                        ExerciseMovementPatternCrossRef(exerciseId = newId, movementPatternId = it.id)
                    }
                )
                exerciseDao.insertCategoryCrossRefs(
                    source.categories.map { ExerciseCategoryCrossRef(exerciseId = newId, categoryId = it.id) }
                )

                val variantIdMap = source.variants.associate { oldVariant ->
                    val newVariantId = "var_${UUID.randomUUID().toString().take(12)}"
                    oldVariant.id to newVariantId
                }
                exerciseDao.upsertVariants(
                    source.variants.map { oldVariant ->
                        ExerciseVariantEntity(
                            id = variantIdMap.getValue(oldVariant.id),
                            exerciseId = newId,
                            name = oldVariant.name,
                            setupNotes = oldVariant.setupNotes,
                            revision = 1
                        )
                    }
                )

                val mappingsToCopy = if (sourceCustomMappings.isNotEmpty()) {
                    sourceCustomMappings.map {
                        CustomMuscleMappingDraft(
                            muscleRegionId = it.muscleRegionId,
                            variantId = it.variantId?.let { oldVarId -> variantIdMap[oldVarId] },
                            contributionLevel = com.kernarix.kynetic.core.model.ContributionLevel.fromLevel(it.contributionLevel),
                            role = it.role,
                            confidence = com.kernarix.kynetic.core.model.ConfidenceLevel.entries.firstOrNull { c ->
                                c.name.equals(it.confidence, ignoreCase = true)
                            } ?: com.kernarix.kynetic.core.model.ConfidenceLevel.MEDIUM,
                            rationale = it.rationale,
                            conditions = it.conditions
                        )
                    }
                } else {
                    source.mappings.map {
                        val domain = it.toDomain()
                        CustomMuscleMappingDraft(
                            muscleRegionId = domain.muscleRegionId,
                            variantId = domain.variantId?.let { oldVarId -> variantIdMap[oldVarId] },
                            contributionLevel = domain.contributionLevel,
                            role = domain.role,
                            confidence = domain.confidence,
                            rationale = domain.rationale,
                            conditions = domain.conditions
                        )
                    }
                }
                replaceCustomMappingsInternal(newId, mappingsToCopy, now, revision = 1)
                replaceUserTagsInternal(newId, sourceTags.map { it.tag }, now)
                newId
            }
        }
    }

    override suspend fun archiveCustomExercise(exerciseId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = checkNotNull(exerciseDao.getExerciseById(exerciseId)) {
                        "Exercise '$exerciseId' not found."
                    }
                    if (existing.isCustom) {
                        exerciseDao.upsertExercise(existing.copy(isArchived = true))
                    } else {
                        val existingOverride = customCatalogueDao.getOverride(exerciseId)
                        val now = timeProvider.nowEpochMillis()
                        customCatalogueDao.upsertOverride(
                            existingOverride?.copy(
                                isArchivedOverride = true,
                                updatedAtEpochMillis = now
                            ) ?: UserExerciseOverrideEntity(
                                exerciseId = exerciseId,
                                isArchivedOverride = true,
                                updatedAtEpochMillis = now
                            )
                        )
                    }
                }
            }
        }

    override suspend fun restoreCustomExercise(exerciseId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    val existing = checkNotNull(exerciseDao.getExerciseById(exerciseId)) {
                        "Exercise '$exerciseId' not found."
                    }
                    if (existing.isCustom) {
                        exerciseDao.upsertExercise(existing.copy(isArchived = false))
                    } else {
                        val existingOverride = customCatalogueDao.getOverride(exerciseId) ?: return@withTransaction
                        val now = timeProvider.nowEpochMillis()
                        customCatalogueDao.upsertOverride(
                            existingOverride.copy(
                                isArchivedOverride = false,
                                updatedAtEpochMillis = now
                            )
                        )
                    }
                }
            }
        }

    override suspend fun saveBuiltInOverride(
        exerciseId: String,
        override: UserExerciseOverride
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            val now = timeProvider.nowEpochMillis()
            database.withTransaction {
                checkNotNull(exerciseDao.getExerciseById(exerciseId)) {
                    "Exercise '$exerciseId' not found."
                }
                val cleanedName = override.customName?.trim()?.takeIf { it.isNotEmpty() }
                val cleanedAliases = override.customAliases
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                val cleanedDescription = override.customDescription?.trim()?.takeIf { it.isNotEmpty() }
                val cleanedInstructions = override.customInstructions
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                val cleanedNotes = override.customNotes?.trim()?.takeIf { it.isNotEmpty() }

                if (cleanedName == null &&
                    cleanedAliases == null &&
                    cleanedDescription == null &&
                    cleanedInstructions == null &&
                    cleanedNotes == null &&
                    !override.isArchivedOverride
                ) {
                    customCatalogueDao.deleteOverride(exerciseId)
                } else {
                    customCatalogueDao.upsertOverride(
                        UserExerciseOverrideEntity(
                            exerciseId = exerciseId,
                            customName = cleanedName,
                            customAliasesJson = encodeNullableStringList(cleanedAliases),
                            customDescription = cleanedDescription,
                            customInstructionsJson = encodeNullableStringList(cleanedInstructions),
                            customNotes = cleanedNotes,
                            isArchivedOverride = override.isArchivedOverride,
                            updatedAtEpochMillis = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun clearBuiltInOverride(exerciseId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    customCatalogueDao.deleteOverride(exerciseId)
                }
            }
        }

    override suspend fun saveCustomMappings(
        exerciseId: String,
        mappings: List<CustomMuscleMappingDraft>
    ): Result<Unit> = withContext(dispatcherProvider.io) {
        runCatching {
            val now = timeProvider.nowEpochMillis()
            database.withTransaction {
                checkNotNull(exerciseDao.getExerciseById(exerciseId)) {
                    "Exercise '$exerciseId' not found."
                }
                val nextRev = (customCatalogueDao.getCustomMappingsForExercise(exerciseId)
                    .maxOfOrNull { it.revision } ?: 0) + 1
                replaceCustomMappingsInternal(exerciseId, mappings, now, nextRev)
            }
        }
    }

    override suspend fun clearCustomMappings(exerciseId: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    customCatalogueDao.deleteCustomMappingsForExercise(exerciseId)
                }
            }
        }

    override suspend fun setExerciseTags(exerciseId: String, tags: List<String>): Result<Unit> =
        withContext(dispatcherProvider.io) {
            runCatching {
                val now = timeProvider.nowEpochMillis()
                database.withTransaction {
                    checkNotNull(exerciseDao.getExerciseById(exerciseId)) {
                        "Exercise '$exerciseId' not found."
                    }
                    replaceUserTagsInternal(exerciseId, tags, now)
                }
            }
        }

    private suspend fun replaceExerciseAssociations(
        exerciseId: String,
        draft: CustomExerciseDraft
    ) {
        exerciseDao.deleteAliasesForExercise(exerciseId)
        exerciseDao.deleteEquipmentCrossRefsForExercise(exerciseId)
        exerciseDao.deleteMovementPatternCrossRefsForExercise(exerciseId)
        exerciseDao.deleteCategoryCrossRefsForExercise(exerciseId)

        val cleanedAliases = draft.aliases
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        if (cleanedAliases.isNotEmpty()) {
            exerciseDao.insertAliases(
                cleanedAliases.map { alias ->
                    ExerciseAliasEntity(
                        exerciseId = exerciseId,
                        alias = alias,
                        aliasNormalized = alias.lowercase()
                    )
                }
            )
        }
        val equipmentIds = draft.equipmentIds.distinct()
        if (equipmentIds.isNotEmpty()) {
            exerciseDao.insertEquipmentCrossRefs(
                equipmentIds.map { ExerciseEquipmentCrossRef(exerciseId = exerciseId, equipmentId = it) }
            )
        }
        val patternIds = draft.movementPatternIds.distinct()
        if (patternIds.isNotEmpty()) {
            exerciseDao.insertMovementPatternCrossRefs(
                patternIds.map {
                    ExerciseMovementPatternCrossRef(exerciseId = exerciseId, movementPatternId = it)
                }
            )
        }
        val categoryIds = draft.categoryIds.distinct()
        if (categoryIds.isNotEmpty()) {
            exerciseDao.insertCategoryCrossRefs(
                categoryIds.map { ExerciseCategoryCrossRef(exerciseId = exerciseId, categoryId = it) }
            )
        }
    }

    private suspend fun replaceCustomMappingsInternal(
        exerciseId: String,
        mappings: List<CustomMuscleMappingDraft>,
        nowEpochMillis: Long,
        revision: Int
    ) {
        customCatalogueDao.deleteCustomMappingsForExercise(exerciseId)
        val entities = mappings
            .distinctBy { it.muscleRegionId to it.variantId }
            .map { mapping ->
                CustomMappingEntity(
                    id = mapping.id?.takeIf { it.isNotBlank() } ?: "cmap_${UUID.randomUUID()}",
                    exerciseId = exerciseId,
                    variantId = mapping.variantId,
                    muscleRegionId = mapping.muscleRegionId,
                    contributionLevel = mapping.contributionLevel.level,
                    role = mapping.role.ifBlank { defaultRoleForLevel(mapping.contributionLevel.level) },
                    confidence = mapping.confidence.name,
                    rationale = mapping.rationale.trim(),
                    conditions = mapping.conditions,
                    revision = revision,
                    updatedAtEpochMillis = nowEpochMillis
                )
            }
        if (entities.isNotEmpty()) {
            customCatalogueDao.upsertCustomMappings(entities)
        }
    }

    private suspend fun replaceUserTagsInternal(
        exerciseId: String,
        tags: List<String>,
        nowEpochMillis: Long
    ) {
        customCatalogueDao.deleteUserTagsForExercise(exerciseId)
        val cleaned = tags
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        if (cleaned.isNotEmpty()) {
            customCatalogueDao.upsertUserTags(
                cleaned.map { tag ->
                    UserTagEntity(
                        id = "tag_${UUID.randomUUID()}",
                        exerciseId = exerciseId,
                        tag = tag,
                        tagNormalized = tag.lowercase(),
                        createdAtEpochMillis = nowEpochMillis
                    )
                }
            )
        }
    }

    private suspend fun resolveUniqueSlug(name: String, excludingExerciseId: String?): String {
        val base = toSlugBase(name)
        var candidate = base
        var suffix = 2
        while (true) {
            val existing = exerciseDao.getExerciseBySlug(candidate)
            if (existing == null || existing.id == excludingExerciseId) {
                return candidate
            }
            candidate = "$base-$suffix"
            suffix += 1
        }
    }

    private fun toSlugBase(raw: String): String =
        raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "custom-exercise" }

    private fun defaultRoleForLevel(level: Int): String = when (level) {
        4 -> "prime_mover"
        3 -> "strong_synergist"
        2 -> "moderate_contributor"
        1 -> "stabilizer"
        else -> "none"
    }
}
