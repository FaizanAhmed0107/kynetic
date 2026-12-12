package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import kotlinx.coroutines.flow.Flow

interface AnalyticsRepository {
    fun observeMuscleExposure(range: AnalyticsDateRange): Flow<PeriodMuscleExposureSummary>
}
