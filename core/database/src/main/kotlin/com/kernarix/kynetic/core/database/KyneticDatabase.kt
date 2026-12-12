package com.kernarix.kynetic.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.kernarix.kynetic.core.database.converter.KyneticTypeConverters
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
import com.kernarix.kynetic.core.database.dao.CustomCatalogueDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.dao.WorkoutDao
import com.kernarix.kynetic.core.database.entity.BodyRegionEntity
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity
import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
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
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseOverrideEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity

@Database(
    entities = [
        CatalogueMetadataEntity::class,
        BodyRegionEntity::class,
        MuscleGroupEntity::class,
        MuscleEntity::class,
        EquipmentEntity::class,
        MovementPatternEntity::class,
        ExerciseCategoryEntity::class,
        MappingSourceEntity::class,
        ExerciseEntity::class,
        ExerciseAliasEntity::class,
        ExerciseEquipmentCrossRef::class,
        ExerciseMovementPatternCrossRef::class,
        ExerciseCategoryCrossRef::class,
        ExerciseVariantEntity::class,
        ExerciseMuscleMappingEntity::class,
        UserExerciseStateEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseEntryEntity::class,
        PerformedSetEntity::class,
        SetSegmentEntity::class,
        UserExerciseOverrideEntity::class,
        CustomMappingEntity::class,
        UserTagEntity::class
    ],
    version = 4,
    exportSchema = true
)
@TypeConverters(KyneticTypeConverters::class)
abstract class KyneticDatabase : RoomDatabase() {
    abstract fun catalogueMetadataDao(): CatalogueMetadataDao
    abstract fun anatomyDao(): AnatomyDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun customCatalogueDao(): CustomCatalogueDao

    companion object {
        const val DATABASE_NAME = "kynetic.db"
    }
}
