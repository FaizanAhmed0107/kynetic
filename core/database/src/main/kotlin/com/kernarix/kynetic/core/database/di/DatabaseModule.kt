package com.kernarix.kynetic.core.database.di

import android.content.Context
import androidx.room.Room
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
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
    ).build()

    @Provides
    fun provideCatalogueMetadataDao(database: KyneticDatabase): CatalogueMetadataDao =
        database.catalogueMetadataDao()
}
