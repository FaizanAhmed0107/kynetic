package com.kernarix.kynetic.core.data.repository

import com.kernarix.kynetic.core.data.catalogue.toDomain
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.domain.AnatomyRepository
import com.kernarix.kynetic.core.model.BodyRegion
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnatomyRepositoryImpl @Inject constructor(
    private val anatomyDao: AnatomyDao
) : AnatomyRepository {

    override fun observeBodyRegions(): Flow<List<BodyRegion>> =
        anatomyDao.observeBodyRegions().map { list -> list.map { it.toDomain() } }

    override fun observeMuscleGroups(): Flow<List<MuscleGroup>> =
        anatomyDao.observeMuscleGroups().map { list -> list.map { it.toDomain() } }

    override fun observeMuscles(): Flow<List<Muscle>> =
        anatomyDao.observeMuscles().map { list -> list.map { it.toDomain() } }

    override fun observeMuscle(muscleId: String): Flow<Muscle?> =
        anatomyDao.observeMuscle(muscleId).map { it?.toDomain() }
}
