package com.kernarix.kynetic.core.database.di

import android.content.Context
import androidx.room.Room
import com.kernarix.kynetic.core.database.DatabaseMigrations
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
import com.kernarix.kynetic.core.database.dao.CustomCatalogueDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.dao.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideKyneticDatabase(
        @ApplicationContext context: Context
    ): KyneticDatabase = Room.databaseBuilder(
        context,
        KyneticDatabase::class.java,
        KyneticDatabase.DATABASE_NAME
    )
        .addMigrations(
            DatabaseMigrations.MIGRATION_1_2,
            DatabaseMigrations.MIGRATION_2_3,
            DatabaseMigrations.MIGRATION_3_4
        )
        .build()

    @Provides
    fun provideCatalogueMetadataDao(database: KyneticDatabase): CatalogueMetadataDao =
        database.catalogueMetadataDao()

    @Provides
    fun provideAnatomyDao(database: KyneticDatabase): AnatomyDao =
        database.anatomyDao()

    @Provides
    fun provideExerciseDao(database: KyneticDatabase): ExerciseDao =
        database.exerciseDao()

    @Provides
    fun provideWorkoutDao(database: KyneticDatabase): WorkoutDao =
        database.workoutDao()

    @Provides
    fun provideCustomCatalogueDao(database: KyneticDatabase): CustomCatalogueDao =
        database.customCatalogueDao()
}
