package com.kernarix.kynetic.core.data.repository

import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
import com.kernarix.kynetic.core.database.entity.CatalogueMetadataEntity
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.model.CatalogueStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogueStatusRepositoryImpl @Inject constructor(
    private val catalogueMetadataDao: CatalogueMetadataDao,
    private val timeProvider: TimeProvider
) : CatalogueStatusRepository {

    override fun observeCatalogueStatus(): Flow<CatalogueStatus?> =
        catalogueMetadataDao.observeMetadata().map { entity ->
            entity?.let {
                CatalogueStatus(
                    catalogueVersion = it.catalogueVersion,
                    exerciseCount = it.exerciseCount,
                    muscleCount = it.muscleCount,
                    lastSeededEpochMillis = it.lastSeededEpochMillis
                )
            }
        }

    override suspend fun ensureSeedPlaceholder(version: String) {
        val existing = catalogueMetadataDao.getMetadata()
        if (existing == null) {
            catalogueMetadataDao.upsert(
                CatalogueMetadataEntity(
                    catalogueVersion = version,
                    checksum = "phase0-bootstrap",
                    exerciseCount = 0,
                    muscleCount = 0,
                    lastSeededEpochMillis = timeProvider.nowEpochMillis()
                )
            )
        }
    }
}
