package com.kernarix.kynetic.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity

@Database(
    entities = [
        CatalogueMetadataEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class KyneticDatabase : RoomDatabase() {
    abstract fun catalogueMetadataDao(): CatalogueMetadataDao

    companion object {
        const val DATABASE_NAME = "kynetic.db"
    }
}
