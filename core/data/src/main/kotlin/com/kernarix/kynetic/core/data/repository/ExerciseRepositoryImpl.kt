package com.kernarix.kynetic.core.data.repository

import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.data.catalogue.filterAndSortExercises
import com.kernarix.kynetic.core.data.catalogue.toDetail
import com.kernarix.kynetic.core.data.catalogue.toDomain
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val exerciseDao: ExerciseDao,
    private val anatomyDao: AnatomyDao,
    private val dispatcherProvider: DispatcherProvider
) : ExerciseRepository {

    override fun observeExercises(query: ExerciseSearchQuery): Flow<List<ExerciseListItem>> =
        combine(
            exerciseDao.observeActiveExercisesWithRelations(),
            anatomyDao.observeMuscles()
        ) { exerciseRows, muscleRows ->
            val musclesById = muscleRows.associate { it.id to it.toDomain() }
            filterAndSortExercises(
                rows = exerciseRows,
                musclesById = musclesById,
                query = query
            )
        }.flowOn(dispatcherProvider.default)

    override fun observeExerciseDetail(exerciseId: String): Flow<ExerciseDetail?> =
        combine(
            exerciseDao.observeExerciseWithRelations(exerciseId),
            anatomyDao.observeMuscles(),
            exerciseDao.observeMappingSources()
        ) { exerciseRow, muscleRows, sourceRows ->
            exerciseRow?.let { row ->
                val musclesById = muscleRows.associate { it.id to it.toDomain() }
                val sourcesById = sourceRows.associate { it.id to it.toDomain() }
                row.toDetail(
                    musclesById = musclesById,
                    sourcesById = sourcesById
                )
            }
        }.flowOn(dispatcherProvider.default)

    override fun observeFilterOptions(): Flow<ExerciseFilterOptions> =
        combine(
            anatomyDao.observeMuscleGroups(),
            exerciseDao.observeEquipment(),
            exerciseDao.observeMovementPatterns(),
            exerciseDao.observeCategories()
        ) { groups, equipment, patterns, categories ->
            ExerciseFilterOptions(
                muscleGroups = groups.map { it.toDomain() },
                equipment = equipment.map { it.toDomain() },
                movementPatterns = patterns.map { it.toDomain() },
                categories = categories.map { it.toDomain() }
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
}
