package com.kernarix.kynetic.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kynetic_user_preferences"
)

@Singleton
class UserPreferencesDataStoreRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : UserPreferencesRepository {

    private object Keys {
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val INCLUDE_WARMUPS = booleanPreferencesKey("include_warmups_in_exposure")
        val WARMUP_WEIGHT = doublePreferencesKey("warmup_exposure_weight")
        val HEATMAP_SCALE_MODE = stringPreferencesKey("heatmap_scale_mode")
        val USER_BODYWEIGHT_KG = doublePreferencesKey("user_bodyweight_kg")
    }

    override val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            weightUnit = prefs[Keys.WEIGHT_UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() }
                ?: WeightUnit.KG,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            includeWarmupsInExposure = prefs[Keys.INCLUDE_WARMUPS] ?: false,
            warmupExposureWeight = prefs[Keys.WARMUP_WEIGHT] ?: 0.25,
            heatmapScaleMode = prefs[Keys.HEATMAP_SCALE_MODE]
                ?.let { runCatching { HeatmapScaleMode.valueOf(it) }.getOrNull() }
                ?: HeatmapScaleMode.RELATIVE_TO_PERIOD,
            userBodyweightKg = prefs[Keys.USER_BODYWEIGHT_KG]
        )
    }

    override suspend fun setWeightUnit(unit: WeightUnit) {
        context.userPreferencesDataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    override suspend fun setIncludeWarmupsInExposure(include: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.INCLUDE_WARMUPS] = include }
    }

    override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) {
        context.userPreferencesDataStore.edit { it[Keys.HEATMAP_SCALE_MODE] = mode.name }
    }

    override suspend fun setUserBodyweightKg(bodyweightKg: Double?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (bodyweightKg == null) {
                prefs.remove(Keys.USER_BODYWEIGHT_KG)
            } else {
                prefs[Keys.USER_BODYWEIGHT_KG] = bodyweightKg
            }
        }
    }

    override suspend fun replacePreferences(preferences: UserPreferences) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.WEIGHT_UNIT] = preferences.weightUnit.name
            prefs[Keys.THEME_MODE] = preferences.themeMode.name
            prefs[Keys.INCLUDE_WARMUPS] = preferences.includeWarmupsInExposure
            prefs[Keys.WARMUP_WEIGHT] = preferences.warmupExposureWeight
            prefs[Keys.HEATMAP_SCALE_MODE] = preferences.heatmapScaleMode.name
            val bodyweight = preferences.userBodyweightKg
            if (bodyweight == null) {
                prefs.remove(Keys.USER_BODYWEIGHT_KG)
            } else {
                prefs[Keys.USER_BODYWEIGHT_KG] = bodyweight
            }
        }
    }
}
