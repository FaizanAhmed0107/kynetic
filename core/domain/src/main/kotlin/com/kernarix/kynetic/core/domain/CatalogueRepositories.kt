package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.BodyRegion
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleGroup
import kotlinx.coroutines.flow.Flow

interface AnatomyRepository {
    fun observeBodyRegions(): Flow<List<BodyRegion>>
    fun observeMuscleGroups(): Flow<List<MuscleGroup>>
    fun observeMuscles(): Flow<List<Muscle>>
    fun observeMuscle(muscleId: String): Flow<Muscle?>
}

interface ExerciseRepository {
    fun observeExercises(query: ExerciseSearchQuery): Flow<List<ExerciseListItem>>
    fun observeExerciseDetail(exerciseId: String): Flow<ExerciseDetail?>
    fun observeFilterOptions(): Flow<ExerciseFilterOptions>
    suspend fun toggleFavorite(exerciseId: String)
    suspend fun updateUserNotes(exerciseId: String, notes: String)
}

interface CatalogueSeeder {
    suspend fun seedIfNeeded(): Result<CatalogueStatus>
}
