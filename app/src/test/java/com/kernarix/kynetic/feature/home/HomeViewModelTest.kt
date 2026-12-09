package com.kernarix.kynetic.feature.home

import app.cash.turbine.test
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun emitsSeededCatalogueStatusAndUserPreferences() = runTest {
        val statusRepo = FakeCatalogueStatusRepository()
        val prefsRepo = FakeUserPreferencesRepository()
        val seeder = FakeCatalogueSeeder(statusRepo)

        val viewModel = HomeViewModel(statusRepo, prefsRepo, seeder)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(true, initial.isLoading)

            testDispatcher.scheduler.advanceUntilIdle()
            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertEquals("1.0.0-pilot", loaded.catalogueStatus?.catalogueVersion)
            assertEquals(26, loaded.catalogueStatus?.exerciseCount)
            assertEquals(WeightUnit.KG, loaded.preferences.weightUnit)

            prefsRepo.setWeightUnit(WeightUnit.LB)
            testDispatcher.scheduler.advanceUntilIdle()
            val updated = awaitItem()
            assertEquals(WeightUnit.LB, updated.preferences.weightUnit)
        }
    }

    private class FakeCatalogueStatusRepository : CatalogueStatusRepository {
        val status = MutableStateFlow<CatalogueStatus?>(null)
        override fun observeCatalogueStatus(): Flow<CatalogueStatus?> = status
        override suspend fun ensureSeedPlaceholder(version: String) = Unit
    }

    private class FakeCatalogueSeeder(
        private val statusRepo: FakeCatalogueStatusRepository
    ) : CatalogueSeeder {
        override suspend fun seedIfNeeded(): Result<CatalogueStatus> {
            val seeded = CatalogueStatus(
                catalogueVersion = "1.0.0-pilot",
                exerciseCount = 26,
                muscleCount = 44,
                lastSeededEpochMillis = 1234L
            )
            statusRepo.status.value = seeded
            return Result.success(seeded)
        }
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = prefs
        override suspend fun setWeightUnit(unit: WeightUnit) {
            prefs.value = prefs.value.copy(weightUnit = unit)
        }
        override suspend fun setThemeMode(themeMode: ThemeMode) {
            prefs.value = prefs.value.copy(themeMode = themeMode)
        }
        override suspend fun setIncludeWarmupsInExposure(include: Boolean) {
            prefs.value = prefs.value.copy(includeWarmupsInExposure = include)
        }
        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) {
            prefs.value = prefs.value.copy(heatmapScaleMode = mode)
        }
        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) {
            prefs.value = prefs.value.copy(userBodyweightKg = bodyweightKg)
        }
    }
}
