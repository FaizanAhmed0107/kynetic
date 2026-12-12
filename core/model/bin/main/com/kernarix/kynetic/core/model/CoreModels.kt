package com.kernarix.kynetic.core.model

enum class WeightUnit {
    KG,
    LB
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class HeatmapScaleMode {
    RELATIVE_TO_PERIOD,
    CONSISTENT_THRESHOLD
}

enum class ExposureBand {
    NONE,
    LOW,
    MODERATE,
    HIGH,
    VERY_HIGH
}

enum class ContributionLevel(val level: Int, val defaultWeight: Double) {
    NONE(0, 0.00),
    STABILIZER(1, 0.25),
    MODERATE_CONTRIBUTOR(2, 0.50),
    STRONG_SYNERGIST(3, 0.75),
    PRIME_MOVER(4, 1.00);

    companion object {
        fun fromLevel(level: Int): ContributionLevel =
            entries.firstOrNull { it.level == level } ?: NONE
    }
}

enum class ConfidenceLevel {
    LOW,
    MEDIUM,
    HIGH
}

enum class DataAvailabilityState {
    AVAILABLE,
    NOT_MAPPED,
    NOT_SEPARATELY_VISUALIZED,
    SHARED_PROXY_MESH,
    ZERO_LOGGED_EXPOSURE
}

data class UserPreferences(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val includeWarmupsInExposure: Boolean = false,
    val warmupExposureWeight: Double = 0.25,
    val heatmapScaleMode: HeatmapScaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
    val userBodyweightKg: Double? = null
)

data class CatalogueStatus(
    val catalogueVersion: String,
    val exerciseCount: Int,
    val muscleCount: Int,
    val lastSeededEpochMillis: Long?
)

data class MuscleRenderState(
    val muscleId: String,
    val exposureBand: ExposureBand = ExposureBand.NONE,
    val isSelected: Boolean = false,
    val isVisible: Boolean = true,
    val dataState: DataAvailabilityState = DataAvailabilityState.ZERO_LOGGED_EXPOSURE,
    val confidenceLevel: ConfidenceLevel? = null
)

data class LocalAppState(
    val hasCompletedOnboarding: Boolean = false,
    val lastBackupEpochMillis: Long? = null,
    val backupReminderDismissedAtEpochMillis: Long? = null
)
