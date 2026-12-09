package com.kernarix.kynetic.core.data.di

import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.SystemTimeProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.data.preferences.UserPreferencesDataStoreRepository
import com.kernarix.kynetic.core.data.repository.CatalogueStatusRepositoryImpl
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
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
    abstract fun bindCatalogueStatusRepository(
        impl: CatalogueStatusRepositoryImpl
    ): CatalogueStatusRepository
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
