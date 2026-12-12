package com.kernarix.kynetic.core.data.di

import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.SystemTimeProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.data.catalogue.CatalogueSeederImpl
import com.kernarix.kynetic.core.data.preferences.LocalAppStateDataStoreRepository
import com.kernarix.kynetic.core.data.preferences.UserPreferencesDataStoreRepository
import com.kernarix.kynetic.core.data.repository.AnalyticsRepositoryImpl
import com.kernarix.kynetic.core.data.repository.AnatomyRepositoryImpl
import com.kernarix.kynetic.core.data.repository.BackupRepositoryImpl
import com.kernarix.kynetic.core.data.repository.CatalogueStatusRepositoryImpl
import com.kernarix.kynetic.core.data.repository.ExerciseRepositoryImpl
import com.kernarix.kynetic.core.data.repository.WorkoutRepositoryImpl
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.AnatomyRepository
import com.kernarix.kynetic.core.domain.BackupRepository
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.domain.LocalAppStateRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        impl: UserPreferencesDataStoreRepository
    ): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindLocalAppStateRepository(
        impl: LocalAppStateDataStoreRepository
    ): LocalAppStateRepository

    @Binds
    @Singleton
    abstract fun bindCatalogueStatusRepository(
        impl: CatalogueStatusRepositoryImpl
    ): CatalogueStatusRepository

    @Binds
    @Singleton
    abstract fun bindAnatomyRepository(
        impl: AnatomyRepositoryImpl
    ): AnatomyRepository

    @Binds
    @Singleton
    abstract fun bindExerciseRepository(
        impl: ExerciseRepositoryImpl
    ): ExerciseRepository

    @Binds
    @Singleton
    abstract fun bindCatalogueSeeder(
        impl: CatalogueSeederImpl
    ): CatalogueSeeder

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(
        impl: WorkoutRepositoryImpl
    ): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsRepository(
        impl: AnalyticsRepositoryImpl
    ): AnalyticsRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(
        impl: BackupRepositoryImpl
    ): BackupRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {

    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider = SystemTimeProvider

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.IO
        override val default: CoroutineDispatcher = Dispatchers.Default
    }
}
