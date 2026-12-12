package com.kernarix.kynetic.core.data.repository

import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.data.catalogue.mergeAllMappingsByExercise
import com.kernarix.kynetic.core.data.catalogue.toDomain
import com.kernarix.kynetic.core.data.catalogue.toDomainMapping
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.CustomCatalogueDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.MuscleExposureCalculator
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.domain.WorkoutRepository
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.ExposureCalculationConfig
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsRepositoryImpl @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val anatomyDao: AnatomyDao,
    private val exerciseDao: ExerciseDao,
    private val customCatalogueDao: CustomCatalogueDao,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val dispatcherProvider: DispatcherProvider
) : AnalyticsRepository {

    override fun observeMuscleExposure(range: AnalyticsDateRange): Flow<PeriodMuscleExposureSummary> =
        combine(
            workoutRepository.observeCompletedSessionDetailsInRange(
                startLocalDateIso = range.startLocalDateIso,
                endLocalDateIso = range.endLocalDateIso
            ),
            anatomyDao.observeMuscles(),
            exerciseDao.observePublishedMappings(),
            customCatalogueDao.observeCustomMappings(),
            userPreferencesRepository.preferences
        ) { sessions, muscleEntities, mappingEntities, customMappingEntities, prefs ->
            val muscles = muscleEntities.map { it.toDomain() }
            val mappingsByExercise = mergeAllMappingsByExercise(
                builtInMappings = mappingEntities.map { it.toDomain() },
                customMappings = customMappingEntities.map { it.toDomainMapping() }
            )

            MuscleExposureCalculator.calculate(
                range = range,
                sessions = sessions,
                muscles = muscles,
                mappingsByExercise = mappingsByExercise,
                config = ExposureCalculationConfig(
                    includeWarmups = prefs.includeWarmupsInExposure,
                    warmupWeight = prefs.warmupExposureWeight,
                    heatmapScaleMode = prefs.heatmapScaleMode
                )
            )
        }.flowOn(dispatcherProvider.default)
}
