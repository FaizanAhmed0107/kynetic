package com.kernarix.kynetic.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kernarix.kynetic.core.database.entity.BodyRegionEntity
import com.kernarix.kynetic.core.database.entity.MuscleEntity
import com.kernarix.kynetic.core.database.entity.MuscleGroupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnatomyDao {
    @Query("SELECT * FROM body_region ORDER BY sort_order ASC, name ASC")
    fun observeBodyRegions(): Flow<List<BodyRegionEntity>>

    @Query("SELECT * FROM muscle_group ORDER BY sort_order ASC, name ASC")
    fun observeMuscleGroups(): Flow<List<MuscleGroupEntity>>

    @Query("SELECT * FROM muscle ORDER BY name ASC")
    fun observeMuscles(): Flow<List<MuscleEntity>>

    @Query("SELECT * FROM muscle WHERE id = :muscleId LIMIT 1")
    fun observeMuscle(muscleId: String): Flow<MuscleEntity?>

    @Query("SELECT id FROM muscle")
    suspend fun getAllMuscleIds(): List<String>

    @Upsert
    suspend fun upsertBodyRegions(regions: List<BodyRegionEntity>)

    @Upsert
    suspend fun upsertMuscleGroups(groups: List<MuscleGroupEntity>)

    @Upsert
    suspend fun upsertMuscles(muscles: List<MuscleEntity>)
}
