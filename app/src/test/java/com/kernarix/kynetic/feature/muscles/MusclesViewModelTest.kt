package com.kernarix.kynetic.feature.muscles

import app.cash.turbine.test
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.AnalyticsRepository
import com.kernarix.kynetic.core.domain.AnatomyRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.BodyRegion
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DataAvailabilityState
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleExerciseContributionSummary
import com.kernarix.kynetic.core.model.MuscleExposureSummary
import com.kernarix.kynetic.core.model.MuscleGroup
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyRenderSource
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyViewMode
import com.kernarix.kynetic.visualization.anatomy3d.CameraPreset
import com.kernarix.kynetic.visualization.anatomy3d.LayerFilter
import com.kernarix.kynetic.visualization.anatomy3d.SideFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MusclesViewModelTest {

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
    fun dateRangeChangeUpdatesExposureWithoutResettingCameraAndSupportsSelectionAndFallback() = runTest {
        val prefsRepo = FakeUserPreferencesRepository()
        val viewModel = MusclesViewModel(
            analyticsRepository = FakeAnalyticsRepository(),
            anatomyRepository = FakeAnatomyRepository(),
            userPreferencesRepository = prefsRepo,
            timeProvider = FakeTimeProvider()
        )

        viewModel.uiState.test {
            awaitItem() // initial state
            testDispatcher.scheduler.advanceUntilIdle()

            val initial = expectMostRecentItem()
            assertFalse(initial.isLoading)
            assertEquals(DateRangePreset.WEEK, initial.selectedRange.preset)
            assertEquals(3, initial.allMuscles.size)
            assertEquals(1, initial.nonVisualizedIn3dMuscles.size)
            assertEquals("rotator_cuff", initial.nonVisualizedIn3dMuscles.first().muscle.id)

            // Apply a camera preset
            viewModel.onApplyCameraPreset(CameraPreset.BACK)
            testDispatcher.scheduler.advanceUntilIdle()
            val afterPreset = expectMostRecentItem()
            assertEquals(CameraPreset.BACK, afterPreset.cameraPreset)
            assertEquals(1, afterPreset.presetTrigger)

            // Switch date range -> exposure changes, camera preset & trigger remain preserved!
            viewModel.onSelectPreset(DateRangePreset.MONTH)
            testDispatcher.scheduler.advanceUntilIdle()
            val afterRangeChange = expectMostRecentItem()
            assertEquals(DateRangePreset.MONTH, afterRangeChange.selectedRange.preset)
            assertEquals(CameraPreset.BACK, afterRangeChange.cameraPreset)
            assertEquals(1, afterRangeChange.presetTrigger)
            assertEquals(8, afterRangeChange.totalContributingWorkingSets)

            // Select deep muscle not visualized in 3D -> detail sheet opens with explicit state
            viewModel.onSelectMuscle("rotator_cuff", openSheet = true)
            testDispatcher.scheduler.advanceUntilIdle()
            val selectedDeep = expectMostRecentItem()
            assertEquals("rotator_cuff", selectedDeep.selectedMuscleId)
            assertTrue(selectedDeep.isDetailSheetOpen)
            assertEquals(
                DataAvailabilityState.NOT_SEPARATELY_VISUALIZED,
                selectedDeep.selectedMuscleDetail?.dataState
            )
            assertNotNull(selectedDeep.selectedMuscleDetail?.previousExposureScore)

            // Toggle isolate & side filter (unilateral asymmetry reflected cleanly)
            viewModel.onDismissDetailSheet()
            viewModel.onToggleIsolateSelected()
            viewModel.onSelectMuscle("pec_sternal", openSheet = false)
            viewModel.onSelectSideFilter(SideFilter.RIGHT)
            testDispatcher.scheduler.advanceUntilIdle()
            val rightSideState = expectMostRecentItem()
            assertTrue(rightSideState.isolateSelected)
            val pecRight = rightSideState.allMuscles.first { it.muscle.id == "pec_sternal" }
            assertEquals(ExposureBand.LOW, pecRight.exposureBand)
            assertEquals(ExposureBand.LOW, rightSideState.renderStates["pec_sternal"]?.exposureBand)

            // Depth layer filter & search query
            viewModel.onSelectLayerFilter(LayerFilter.DEEP)
            viewModel.onSearchQueryChange("rotator")
            testDispatcher.scheduler.advanceUntilIdle()
            val deepFiltered = expectMostRecentItem()
            assertEquals(1, deepFiltered.filteredMuscles.size)
            assertEquals("rotator_cuff", deepFiltered.filteredMuscles.first().muscle.id)

            // Heatmap scale mode persists via preferences
            viewModel.onSelectHeatmapScaleMode(HeatmapScaleMode.CONSISTENT_THRESHOLD)
            testDispatcher.scheduler.advanceUntilIdle()
            val scaledState = expectMostRecentItem()
            assertEquals(HeatmapScaleMode.CONSISTENT_THRESHOLD, scaledState.scaleMode)

            // 3D unavailable switches gracefully to 2D fallback
            viewModel.on3dUnavailable("GL unavailable")
            testDispatcher.scheduler.advanceUntilIdle()
            val fallbackState = expectMostRecentItem()
            assertEquals(AnatomyViewMode.TWO_D, fallbackState.viewMode)
            assertEquals(AnatomyRenderSource.FALLBACK_2D, fallbackState.renderSource)
            assertEquals("GL unavailable", fallbackState.unavailable3dReason)

            // Clearing selection
            viewModel.onSelectMuscle(null)
            testDispatcher.scheduler.advanceUntilIdle()
            val cleared = expectMostRecentItem()
            assertNull(cleared.selectedMuscleId)
            assertFalse(cleared.isDetailSheetOpen)
        }
    }

    private class FakeTimeProvider : TimeProvider {
        override fun nowEpochMillis(): Long = 1_797_000_000_000L
        override fun zoneId(): String = "UTC"
        override fun localDateIso(epochMillis: Long, zoneId: String): String = "2026-12-11"
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val state = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = state
        override suspend fun setWeightUnit(unit: WeightUnit) = Unit
        override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
        override suspend fun setIncludeWarmupsInExposure(include: Boolean) = Unit
        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) {
            state.value = state.value.copy(heatmapScaleMode = mode)
        }
        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) = Unit
        override suspend fun replacePreferences(preferences: UserPreferences) {
            state.value = preferences
        }
    }

    private class FakeAnatomyRepository : AnatomyRepository {
        private val regions = listOf(BodyRegion("upper_body", "Upper Body", 1))
        private val groups = listOf(
            MuscleGroup("chest", "upper_body", "Chest", 1),
            MuscleGroup("shoulders", "upper_body", "Shoulders", 2)
        )
        private val muscles = listOf(
            Muscle(
                id = "pec_sternal",
                parentId = null,
                bodyRegionId = "upper_body",
                muscleGroupId = "chest",
                name = "Pectoralis Major (Sternocostal)",
                commonName = "Mid/lower chest",
                anatomicalLevel = AnatomicalLevel.REGION,
                sideMode = MuscleSideMode.BILATERAL,
                depthLayer = MuscleDepthLayer.SUPERFICIAL,
                description = "Mid chest fibers.",
                functionTags = emptyList(),
                isVisibleIn3D = true,
                meshNodeIds = listOf("muscle.pec_sternal.left", "muscle.pec_sternal.right"),
                source = "pilot",
                confidenceNotes = "High confidence superficial chest.",
                revision = 1
            ),
            Muscle(
                id = "delt_anterior",
                parentId = null,
                bodyRegionId = "upper_body",
                muscleGroupId = "shoulders",
                name = "Deltoid (Anterior)",
                commonName = "Front deltoid",
                anatomicalLevel = AnatomicalLevel.HEAD,
                sideMode = MuscleSideMode.BILATERAL,
                depthLayer = MuscleDepthLayer.SUPERFICIAL,
                description = "Anterior deltoid.",
                functionTags = emptyList(),
                isVisibleIn3D = true,
                meshNodeIds = listOf("muscle.delt_anterior.left", "muscle.delt_anterior.right"),
                source = "pilot",
                confidenceNotes = "Superficial head.",
                revision = 1
            ),
            Muscle(
                id = "rotator_cuff",
                parentId = null,
                bodyRegionId = "upper_body",
                muscleGroupId = "shoulders",
                name = "Rotator Cuff Complex",
                commonName = "Deep shoulder stabilizers",
                anatomicalLevel = AnatomicalLevel.GROUP,
                sideMode = MuscleSideMode.BILATERAL,
                depthLayer = MuscleDepthLayer.DEEP,
                description = "Deep glenohumeral stabilizers.",
                functionTags = emptyList(),
                isVisibleIn3D = false,
                meshNodeIds = emptyList(),
                source = "pilot",
                confidenceNotes = "Deep to deltoid; not separately segmented.",
                revision = 1
            )
        )

        override fun observeBodyRegions(): Flow<List<BodyRegion>> = flowOf(regions)
        override fun observeMuscleGroups(): Flow<List<MuscleGroup>> = flowOf(groups)
        override fun observeMuscles(): Flow<List<Muscle>> = flowOf(muscles)
        override fun observeMuscle(muscleId: String): Flow<Muscle?> =
            flowOf(muscles.firstOrNull { it.id == muscleId })
    }

    private class FakeAnalyticsRepository : AnalyticsRepository {
        private val muscles = FakeAnatomyRepository()

        override fun observeMuscleExposure(range: AnalyticsDateRange): Flow<PeriodMuscleExposureSummary> {
            return muscles.observeMuscles().map { list ->
                val isMonth = range.preset == DateRangePreset.MONTH
                val multiplier = if (isMonth) 2.0 else 1.0
                val sets = if (isMonth) 8 else 4
                val summaries = list.map { muscle ->
                    when (muscle.id) {
                        "pec_sternal" -> MuscleExposureSummary(
                            muscle = muscle,
                            rawExposureScore = 4.0 * multiplier,
                            leftExposureScore = 4.0 * multiplier,
                            rightExposureScore = 1.0 * multiplier,
                            exposureBand = ExposureBand.VERY_HIGH,
                            leftExposureBand = ExposureBand.VERY_HIGH,
                            rightExposureBand = ExposureBand.LOW,
                            contributingSetCount = sets,
                            contributingSessionCount = 2,
                            contributingExercises = listOf(
                                MuscleExerciseContributionSummary(
                                    exerciseId = "barbell_bench_press",
                                    exerciseName = "Barbell Bench Press",
                                    variantId = null,
                                    variantName = null,
                                    contributionLevel = ContributionLevel.PRIME_MOVER,
                                    confidence = ConfidenceLevel.HIGH,
                                    contributingSetCount = sets,
                                    contributingSessionCount = 2,
                                    exposureScore = 4.0 * multiplier
                                )
                            )
                        )
                        "rotator_cuff" -> MuscleExposureSummary(
                            muscle = muscle,
                            rawExposureScore = 1.0 * multiplier,
                            leftExposureScore = 1.0 * multiplier,
                            rightExposureScore = 1.0 * multiplier,
                            exposureBand = ExposureBand.LOW,
                            leftExposureBand = ExposureBand.LOW,
                            rightExposureBand = ExposureBand.LOW,
                            contributingSetCount = sets,
                            contributingSessionCount = 2,
                            contributingExercises = emptyList()
                        )
                        else -> MuscleExposureSummary(
                            muscle = muscle,
                            rawExposureScore = 0.0,
                            leftExposureScore = 0.0,
                            rightExposureScore = 0.0,
                            exposureBand = ExposureBand.NONE,
                            leftExposureBand = ExposureBand.NONE,
                            rightExposureBand = ExposureBand.NONE,
                            contributingSetCount = 0,
                            contributingSessionCount = 0,
                            contributingExercises = emptyList()
                        )
                    }
                }
                PeriodMuscleExposureSummary(
                    range = range,
                    scaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
                    includeWarmups = false,
                    warmupWeight = 0.25,
                    maxMuscleScoreInPeriod = 4.0 * multiplier,
                    totalCompletedSessions = if (isMonth) 2 else 1,
                    totalContributingWorkingSets = sets,
                    muscles = summaries
                )
            }
        }
    }
}
