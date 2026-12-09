package com.kernarix.kynetic.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogueMetadataDao {
    @Query("SELECT * FROM catalogue_metadata WHERE id = :id LIMIT 1")
    fun observeMetadata(id: String = CatalogueMetadataEntity.SINGLETON_ID): Flow<CatalogueMetadataEntity?>

    @Query("SELECT * FROM catalogue_metadata WHERE id = :id LIMIT 1")
    suspend fun getMetadata(id: String = CatalogueMetadataEntity.SINGLETON_ID): CatalogueMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(metadata: CatalogueMetadataEntity)
}
