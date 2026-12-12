package com.kernarix.kynetic.core.model

enum class DateRangePreset {
    DAY,
    WEEK,
    MONTH,
    CUSTOM
}

data class AnalyticsDateRange(
    val preset: DateRangePreset,
    val startLocalDateIso: String,
    val endLocalDateIso: String
)

data class ExposureCalculationConfig(
    val includeWarmups: Boolean = false,
    val warmupWeight: Double = 0.25,
    val heatmapScaleMode: HeatmapScaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
    val effortModifier: Double = 1.0
)

data class MuscleExerciseContributionSummary(
    val exerciseId: String,
    val exerciseName: String,
    val variantId: String?,
    val variantName: String?,
    val contributionLevel: ContributionLevel,
    val confidence: ConfidenceLevel,
    val contributingSetCount: Int,
    val contributingSessionCount: Int,
    val exposureScore: Double
)

data class MuscleExposureSummary(
    val muscle: Muscle,
    val rawExposureScore: Double,
    val leftExposureScore: Double,
    val rightExposureScore: Double,
    val exposureBand: ExposureBand,
    val leftExposureBand: ExposureBand,
    val rightExposureBand: ExposureBand,
    val contributingSetCount: Int,
    val contributingSessionCount: Int,
    val contributingExercises: List<MuscleExerciseContributionSummary>
)

data class PeriodMuscleExposureSummary(
    val range: AnalyticsDateRange,
    val scaleMode: HeatmapScaleMode,
    val includeWarmups: Boolean,
    val warmupWeight: Double,
    val maxMuscleScoreInPeriod: Double,
    val totalCompletedSessions: Int,
    val totalContributingWorkingSets: Int,
    val muscles: List<MuscleExposureSummary>
)

data class PeriodAnalyticsSummary(
    val range: AnalyticsDateRange,
    val sessionCount: Int,
    val trainingDaysCount: Int,
    val workingSetCount: Int,
    val totalReps: Int,
    val externalVolumeKg: Double,
    val hasNonExternalSegments: Boolean,
    val averageSessionDurationSeconds: Int?,
    val averageRestSeconds: Int?
)

data class PeriodComparison(
    val current: PeriodAnalyticsSummary,
    val previous: PeriodAnalyticsSummary,
    val sessionCountDelta: Int,
    val trainingDaysDelta: Int,
    val workingSetDelta: Int,
    val totalRepsDelta: Int,
    val externalVolumeKgDelta: Double
)

data class ExerciseTrendPoint(
    val sessionId: String,
    val localDateIso: String,
    val startedAtEpochMillis: Long,
    val variantId: String?,
    val variantName: String?,
    val maxLoadKg: Double?,
    val estimatedOneRmKg: Double?,
    val bestRepsAtMaxLoad: Int?,
    val externalVolumeKg: Double,
    val completedWorkingSets: Int
)

data class ExercisePersonalRecords(
    val exerciseId: String,
    val exerciseName: String,
    val sessionCount: Int,
    val maxLoadKg: Double?,
    val maxLoadDateIso: String?,
    val maxLoadVariantName: String?,
    val estimatedOneRmKg: Double?,
    val estimatedOneRmDateIso: String?,
    val estimatedOneRmVariantName: String?,
    val bestSetVolumeKg: Double?,
    val bestSetVolumeDateIso: String?,
    val bestRepsAtMaxLoad: Int?,
    val hasMixedVariants: Boolean,
    val trendPoints: List<ExerciseTrendPoint>
)
