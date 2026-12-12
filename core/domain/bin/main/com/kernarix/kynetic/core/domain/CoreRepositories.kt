package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LocalAppState
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>

    suspend fun setWeightUnit(unit: WeightUnit)
    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setIncludeWarmupsInExposure(include: Boolean)
    suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode)
    suspend fun setUserBodyweightKg(bodyweightKg: Double?)
    suspend fun replacePreferences(preferences: UserPreferences)
}

interface LocalAppStateRepository {
    val state: Flow<LocalAppState>

    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun recordBackupExported(epochMillis: Long)
    suspend fun dismissBackupReminder(epochMillis: Long)
}

interface CatalogueStatusRepository {
    fun observeCatalogueStatus(): Flow<CatalogueStatus?>
    suspend fun ensureSeedPlaceholder(version: String)
}
