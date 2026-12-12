package com.kernarix.kynetic.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseOverrideEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomCatalogueDao {

    @Query("SELECT * FROM user_exercise_override")
    fun observeOverrides(): Flow<List<UserExerciseOverrideEntity>>

    @Query("SELECT * FROM user_exercise_override WHERE exercise_id = :exerciseId LIMIT 1")
    fun observeOverride(exerciseId: String): Flow<UserExerciseOverrideEntity?>

    @Query("SELECT * FROM user_exercise_override WHERE exercise_id = :exerciseId LIMIT 1")
    suspend fun getOverride(exerciseId: String): UserExerciseOverrideEntity?

    @Query("SELECT * FROM user_exercise_override")
    suspend fun getAllOverrides(): List<UserExerciseOverrideEntity>

    @Upsert
    suspend fun upsertOverride(override: UserExerciseOverrideEntity)

    @Upsert
    suspend fun upsertOverrides(overrides: List<UserExerciseOverrideEntity>)

    @Query("DELETE FROM user_exercise_override WHERE exercise_id = :exerciseId")
    suspend fun deleteOverride(exerciseId: String)

    @Query("DELETE FROM user_exercise_override")
    suspend fun deleteAllOverrides()

    @Query("SELECT * FROM custom_mapping")
    fun observeCustomMappings(): Flow<List<CustomMappingEntity>>

    @Query("SELECT * FROM custom_mapping WHERE exercise_id = :exerciseId")
    fun observeCustomMappingsForExercise(exerciseId: String): Flow<List<CustomMappingEntity>>

    @Query("SELECT * FROM custom_mapping WHERE exercise_id = :exerciseId")
    suspend fun getCustomMappingsForExercise(exerciseId: String): List<CustomMappingEntity>

    @Query("SELECT * FROM custom_mapping")
    suspend fun getAllCustomMappings(): List<CustomMappingEntity>

    @Upsert
    suspend fun upsertCustomMappings(mappings: List<CustomMappingEntity>)

    @Query("DELETE FROM custom_mapping WHERE exercise_id = :exerciseId")
    suspend fun deleteCustomMappingsForExercise(exerciseId: String)

    @Query("DELETE FROM custom_mapping")
    suspend fun deleteAllCustomMappings()

    @Query("SELECT * FROM user_tag ORDER BY tag ASC")
    fun observeUserTags(): Flow<List<UserTagEntity>>

    @Query("SELECT * FROM user_tag WHERE exercise_id = :exerciseId ORDER BY tag ASC")
    fun observeUserTagsForExercise(exerciseId: String): Flow<List<UserTagEntity>>

    @Query("SELECT * FROM user_tag")
    suspend fun getAllUserTags(): List<UserTagEntity>

    @Upsert
    suspend fun upsertUserTags(tags: List<UserTagEntity>)

    @Query("DELETE FROM user_tag WHERE exercise_id = :exerciseId")
    suspend fun deleteUserTagsForExercise(exerciseId: String)

    @Query("DELETE FROM user_tag")
    suspend fun deleteAllUserTags()
}
