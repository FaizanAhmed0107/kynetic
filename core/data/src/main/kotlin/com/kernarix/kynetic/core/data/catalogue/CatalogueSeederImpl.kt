package com.kernarix.kynetic.core.data.catalogue

import androidx.room.withTransaction
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.dataio.catalogue.CatalogueBundle
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.entity.BodyRegionEntity
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity
import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseAliasEntity
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEquipmentCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMovementPatternCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.MappingSourceEntity
import com.kernarix.kynetic.core.database.entity.MovementPatternEntity
import com.kernarix.kynetic.core.database.entity.MuscleEntity
import com.kernarix.kynetic.core.database.entity.MuscleGroupEntity
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.model.CatalogueStatus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogueSeederImpl @Inject constructor(
    private val database: KyneticDatabase,
    private val catalogueMetadataDao: CatalogueMetadataDao,
    private val anatomyDao: AnatomyDao,
    private val exerciseDao: ExerciseDao,
    private val assetLoader: AssetCatalogueLoader,
    private val timeProvider: TimeProvider,
    private val dispatcherProvider: DispatcherProvider
) : CatalogueSeeder {

    private val seedMutex = Mutex()

    override suspend fun seedIfNeeded(): Result<CatalogueStatus> = seedMutex.withLock {
        runCatching {
            val bundle = assetLoader.loadAndValidate()
            val existing = catalogueMetadataDao.getMetadata()
            if (existing != null &&
                existing.checksum == bundle.manifest.checksum &&
                existing.exerciseCount == bundle.exercises.size &&
                existing.muscleCount == bundle.muscles.size
            ) {
                return@runCatching existing.toStatus()
            }

            withContext(dispatcherProvider.io) {
                persistBundle(bundle)
            }
        }
    }

    private suspend fun persistBundle(bundle: CatalogueBundle): CatalogueStatus {
        val now = timeProvider.nowEpochMillis()
        val sortedMuscles = sortMusclesTopologically(bundle.muscles)

        database.withTransaction {
            // Clear stale built-in associations before upserting updated built-in catalogue.
            // user_exercise_state and custom exercises (is_custom = 1) remain untouched.
            exerciseDao.deleteBuiltInMappings()
            exerciseDao.deleteBuiltInVariants()
            exerciseDao.deleteBuiltInAliases()
            exerciseDao.deleteBuiltInEquipmentCrossRefs()
            exerciseDao.deleteBuiltInMovementPatternCrossRefs()
            exerciseDao.deleteBuiltInCategoryCrossRefs()

            anatomyDao.upsertBodyRegions(
                bundle.bodyRegions.map {
                    BodyRegionEntity(id = it.id, name = it.name, sortOrder = it.sortOrder)
                }
            )
            anatomyDao.upsertMuscleGroups(
                bundle.muscleGroups.map {
                    MuscleGroupEntity(
                        id = it.id,
                        bodyRegionId = it.bodyRegionId,
                        name = it.name,
                        sortOrder = it.sortOrder
                    )
                }
            )
            anatomyDao.upsertMuscles(
                sortedMuscles.map {
                    MuscleEntity(
                        id = it.id,
                        parentId = it.parentId,
                        bodyRegionId = it.bodyRegionId,
                        muscleGroupId = it.muscleGroupId,
                        name = it.name,
                        commonName = it.commonName,
                        anatomicalLevel = it.anatomicalLevel,
                        sideMode = it.sideMode,
                        depthLayer = it.depthLayer,
                        description = it.description,
                        functionTags = it.functionTags,
                        isVisibleIn3D = it.isVisibleIn3D,
                        meshNodeIds = it.meshNodeIds,
                        source = it.source,
                        confidenceNotes = it.confidenceNotes,
                        revision = it.revision
                    )
                }
            )

            exerciseDao.upsertEquipment(
                bundle.equipment.map {
                    EquipmentEntity(id = it.id, name = it.name, category = it.category)
                }
            )
            exerciseDao.upsertMovementPatterns(
                bundle.movementPatterns.map {
                    MovementPatternEntity(id = it.id, name = it.name, description = it.description)
                }
            )
            exerciseDao.upsertCategories(
                bundle.exerciseCategories.map {
                    ExerciseCategoryEntity(id = it.id, name = it.name)
                }
            )
            exerciseDao.upsertMappingSources(
                bundle.mappingSources.map {
                    MappingSourceEntity(
                        id = it.id,
                        title = it.title,
                        authorOrOrg = it.authorOrOrg,
                        url = it.url,
                        accessDate = it.accessDate,
                        licenseNote = it.licenseNote
                    )
                }
            )

            exerciseDao.upsertExercises(
                bundle.exercises.map {
                    ExerciseEntity(
                        id = it.id,
                        slug = it.slug,
                        name = it.name,
                        description = it.description,
                        instructions = it.instructions,
                        formMistakes = it.formMistakes,
                        safetyNotes = it.safetyNotes,
                        difficulty = it.difficulty,
                        unilateralMode = it.unilateralMode,
                        isBodyweight = it.isBodyweight,
                        isTimed = it.isTimed,
                        isCustom = false,
                        source = it.source,
                        revision = it.revision,
                        isArchived = false
                    )
                }
            )

            exerciseDao.insertAliases(
                bundle.exercises.flatMap { ex ->
                    ex.aliases.distinct().map { alias ->
                        ExerciseAliasEntity(
                            exerciseId = ex.id,
                            alias = alias,
                            aliasNormalized = alias.trim().lowercase()
                        )
                    }
                }
            )
            exerciseDao.insertEquipmentCrossRefs(
                bundle.exercises.flatMap { ex ->
                    ex.equipmentIds.distinct().map { eqId ->
                        ExerciseEquipmentCrossRef(exerciseId = ex.id, equipmentId = eqId)
                    }
                }
            )
            exerciseDao.insertMovementPatternCrossRefs(
                bundle.exercises.flatMap { ex ->
                    ex.movementPatternIds.distinct().map { pId ->
                        ExerciseMovementPatternCrossRef(exerciseId = ex.id, movementPatternId = pId)
                    }
                }
            )
            exerciseDao.insertCategoryCrossRefs(
                bundle.exercises.flatMap { ex ->
                    ex.categoryIds.distinct().map { cId ->
                        ExerciseCategoryCrossRef(exerciseId = ex.id, categoryId = cId)
                    }
                }
            )
            exerciseDao.upsertVariants(
                bundle.exercises.flatMap { ex ->
                    ex.variants.map { variant ->
                        ExerciseVariantEntity(
                            id = variant.id,
                            exerciseId = ex.id,
                            name = variant.name,
                            setupNotes = variant.setupNotes,
                            revision = variant.revision
                        )
                    }
                }
            )
            exerciseDao.upsertMappings(
                bundle.mappings.map {
                    ExerciseMuscleMappingEntity(
                        id = it.id,
                        exerciseId = it.exerciseId,
                        variantId = it.variantId,
                        muscleRegionId = it.muscleRegionId,
                        contributionLevel = it.contributionLevel,
                        role = it.role,
                        confidence = it.confidence,
                        rationale = it.rationale,
                        conditions = it.conditions,
                        sourceIds = it.sourceIds,
                        reviewStatus = it.reviewStatus,
                        revision = it.revision
                    )
                }
            )

            val metadata = CatalogueMetadataEntity(
                catalogueVersion = bundle.manifest.catalogueVersion,
                checksum = bundle.manifest.checksum,
                exerciseCount = bundle.exercises.size,
                muscleCount = bundle.muscles.size,
                lastSeededEpochMillis = now
            )
            catalogueMetadataDao.upsert(metadata)
        }

        return CatalogueStatus(
            catalogueVersion = bundle.manifest.catalogueVersion,
            exerciseCount = bundle.exercises.size,
            muscleCount = bundle.muscles.size,
            lastSeededEpochMillis = now
        )
    }

    private fun CatalogueMetadataEntity.toStatus(): CatalogueStatus = CatalogueStatus(
        catalogueVersion = catalogueVersion,
        exerciseCount = exerciseCount,
        muscleCount = muscleCount,
        lastSeededEpochMillis = lastSeededEpochMillis
    )
}
