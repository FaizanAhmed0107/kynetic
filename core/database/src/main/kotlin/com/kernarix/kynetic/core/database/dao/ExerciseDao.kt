package com.kernarix.kynetic.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.kernarix.kynetic.core.database.entity.EquipmentEntity
import com.kernarix.kynetic.core.database.entity.ExerciseAliasEntity
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEquipmentCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMovementPatternCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.MappingSourceEntity
import com.kernarix.kynetic.core.database.entity.MovementPatternEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Transaction
    @Query("SELECT * FROM exercise WHERE is_archived = 0 ORDER BY name ASC")
    fun observeActiveExercisesWithRelations(): Flow<List<ExerciseWithRelations>>

    @Transaction
    @Query("SELECT * FROM exercise ORDER BY name ASC")
    fun observeAllExercisesWithRelations(): Flow<List<ExerciseWithRelations>>

    @Transaction
    @Query("SELECT * FROM exercise WHERE id = :exerciseId LIMIT 1")
    fun observeExerciseWithRelations(exerciseId: String): Flow<ExerciseWithRelations?>

    @Transaction
    @Query("SELECT * FROM exercise WHERE id = :exerciseId LIMIT 1")
    suspend fun getExerciseWithRelations(exerciseId: String): ExerciseWithRelations?

    @Transaction
    @Query("SELECT * FROM exercise WHERE is_custom = 1 ORDER BY name ASC")
    suspend fun getCustomExercisesWithRelations(): List<ExerciseWithRelations>

    @Query("SELECT * FROM exercise WHERE id = :exerciseId LIMIT 1")
    suspend fun getExerciseById(exerciseId: String): ExerciseEntity?

    @Query("SELECT * FROM exercise WHERE slug = :slug LIMIT 1")
    suspend fun getExerciseBySlug(slug: String): ExerciseEntity?

    @Query("SELECT id FROM exercise WHERE is_custom = 0")
    suspend fun getBuiltInExerciseIds(): List<String>

    @Query("SELECT * FROM exercise_variant WHERE id = :variantId LIMIT 1")
    suspend fun getVariantById(variantId: String): ExerciseVariantEntity?

    @Query("SELECT * FROM equipment ORDER BY name ASC")
    fun observeEquipment(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM movement_pattern ORDER BY name ASC")
    fun observeMovementPatterns(): Flow<List<MovementPatternEntity>>

    @Query("SELECT * FROM exercise_category ORDER BY name ASC")
    fun observeCategories(): Flow<List<ExerciseCategoryEntity>>

    @Query("SELECT * FROM mapping_source")
    fun observeMappingSources(): Flow<List<MappingSourceEntity>>

    @Query("SELECT * FROM exercise_muscle_mapping WHERE review_status IN ('published', 'reviewed')")
    fun observePublishedMappings(): Flow<List<ExerciseMuscleMappingEntity>>

    @Query("SELECT * FROM user_exercise_state WHERE exercise_id = :exerciseId LIMIT 1")
    suspend fun getUserExerciseState(exerciseId: String): UserExerciseStateEntity?

    @Query("SELECT * FROM user_exercise_state")
    suspend fun getAllUserExerciseStates(): List<UserExerciseStateEntity>

    @Upsert
    suspend fun upsertUserExerciseState(state: UserExerciseStateEntity)

    @Upsert
    suspend fun upsertUserExerciseStates(states: List<UserExerciseStateEntity>)

    @Query("DELETE FROM user_exercise_state")
    suspend fun deleteAllUserExerciseStates()

    @Upsert
    suspend fun upsertEquipment(items: List<EquipmentEntity>)

    @Upsert
    suspend fun upsertMovementPatterns(patterns: List<MovementPatternEntity>)

    @Upsert
    suspend fun upsertCategories(categories: List<ExerciseCategoryEntity>)

    @Upsert
    suspend fun upsertMappingSources(sources: List<MappingSourceEntity>)

    @Upsert
    suspend fun upsertExercise(exercise: ExerciseEntity)

    @Upsert
    suspend fun upsertExercises(exercises: List<ExerciseEntity>)

    @Upsert
    suspend fun upsertVariants(variants: List<ExerciseVariantEntity>)

    @Upsert
    suspend fun upsertMappings(mappings: List<ExerciseMuscleMappingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAliases(aliases: List<ExerciseAliasEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipmentCrossRefs(refs: List<ExerciseEquipmentCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovementPatternCrossRefs(refs: List<ExerciseMovementPatternCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoryCrossRefs(refs: List<ExerciseCategoryCrossRef>)

    @Query("DELETE FROM exercise_alias WHERE exercise_id = :exerciseId")
    suspend fun deleteAliasesForExercise(exerciseId: String)

    @Query("DELETE FROM exercise_equipment WHERE exercise_id = :exerciseId")
    suspend fun deleteEquipmentCrossRefsForExercise(exerciseId: String)

    @Query("DELETE FROM exercise_movement_pattern WHERE exercise_id = :exerciseId")
    suspend fun deleteMovementPatternCrossRefsForExercise(exerciseId: String)

    @Query("DELETE FROM exercise_category_map WHERE exercise_id = :exerciseId")
    suspend fun deleteCategoryCrossRefsForExercise(exerciseId: String)

    @Query("DELETE FROM exercise_muscle_mapping WHERE exercise_id = :exerciseId")
    suspend fun deleteMappingsForExercise(exerciseId: String)

    @Query("DELETE FROM exercise WHERE is_custom = 1")
    suspend fun deleteAllCustomExercises()

    @Query("DELETE FROM exercise_alias WHERE exercise_id IN (SELECT id FROM exercise WHERE is_custom = 0)")
    suspend fun deleteBuiltInAliases()

    @Query("DELETE FROM exercise_equipment WHERE exercise_id IN (SELECT id FROM exercise WHERE is_custom = 0)")
    suspend fun deleteBuiltInEquipmentCrossRefs()

    @Query("DELETE FROM exercise_movement_pattern WHERE exercise_id IN (SELECT id FROM exercise WHERE is_custom = 0)")
    suspend fun deleteBuiltInMovementPatternCrossRefs()

    @Query("DELETE FROM exercise_category_map WHERE exercise_id IN (SELECT id FROM exercise WHERE is_custom = 0)")
    suspend fun deleteBuiltInCategoryCrossRefs()

    @Query("DELETE FROM exercise_muscle_mapping WHERE exercise_id IN (SELECT id FROM exercise WHERE is_custom = 0)")
    suspend fun deleteBuiltInMappings()

    @Query("DELETE FROM exercise_variant WHERE exercise_id IN (SELECT id FROM exercise WHERE is_custom = 0)")
    suspend fun deleteBuiltInVariants()
}
