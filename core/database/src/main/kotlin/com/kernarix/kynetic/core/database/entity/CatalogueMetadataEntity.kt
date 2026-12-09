package com.kernarix.kynetic.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catalogue_metadata")
data class CatalogueMetadataEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = SINGLETON_ID,
    @ColumnInfo(name = "catalogue_version")
    val catalogueVersion: String,
    @ColumnInfo(name = "checksum")
    val checksum: String,
    @ColumnInfo(name = "exercise_count")
    val exerciseCount: Int,
    @ColumnInfo(name = "muscle_count")
    val muscleCount: Int,
    @ColumnInfo(name = "last_seeded_epoch_millis")
    val lastSeededEpochMillis: Long
) {
    companion object {
        const val SINGLETON_ID = "active_catalogue"
    }
}
