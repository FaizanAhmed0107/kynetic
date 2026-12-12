package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.BodyRegion
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleGroup
import com.kernarix.kynetic.core.model.UserExerciseOverride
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
    suspend fun createCustomExercise(draft: CustomExerciseDraft): Result<String>
    suspend fun updateCustomExercise(exerciseId: String, draft: CustomExerciseDraft): Result<Unit>
    suspend fun duplicateExerciseAsCustom(
        sourceExerciseId: String,
        customName: String? = null
    ): Result<String>
    suspend fun archiveCustomExercise(exerciseId: String): Result<Unit>
    suspend fun restoreCustomExercise(exerciseId: String): Result<Unit>
    suspend fun saveBuiltInOverride(exerciseId: String, override: UserExerciseOverride): Result<Unit>
    suspend fun clearBuiltInOverride(exerciseId: String): Result<Unit>
    suspend fun saveCustomMappings(
        exerciseId: String,
        mappings: List<CustomMuscleMappingDraft>
    ): Result<Unit>
    suspend fun clearCustomMappings(exerciseId: String): Result<Unit>
    suspend fun setExerciseTags(exerciseId: String, tags: List<String>): Result<Unit>
}

interface CatalogueSeeder {
    suspend fun seedIfNeeded(): Result<CatalogueStatus>
}
