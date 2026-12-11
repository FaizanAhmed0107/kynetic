package com.kernarix.kynetic

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.Equipment
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleExposureSummary
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodAnalyticsSummary
import com.kernarix.kynetic.core.model.PeriodComparison
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import com.kernarix.kynetic.feature.exercisedetail.ExerciseDetailScreen
import com.kernarix.kynetic.feature.exercisedetail.ExerciseDetailUiState
import com.kernarix.kynetic.feature.exercises.ExercisesScreen
import com.kernarix.kynetic.feature.exercises.ExercisesUiState
import com.kernarix.kynetic.feature.history.HistoryDateGroup
import com.kernarix.kynetic.feature.history.HistoryScreen
import com.kernarix.kynetic.feature.history.HistorySection
import com.kernarix.kynetic.feature.history.HistorySessionItem
import com.kernarix.kynetic.feature.history.HistoryUiState
import com.kernarix.kynetic.feature.home.HomeScreen
import com.kernarix.kynetic.feature.home.HomeUiState
import com.kernarix.kynetic.feature.workout.RestTimerUiState
import com.kernarix.kynetic.feature.workout.WorkoutScreen
import com.kernarix.kynetic.feature.workout.WorkoutUiState
import org.junit.Rule
import org.junit.Test

class KyneticUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreenDisplaysLocalEnvironmentAndStartAction() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    uiState = HomeUiState(
                        isLoading = false,
                        todayLocalDateIso = "2026-12-11",
                        catalogueStatus = CatalogueStatus(
                            catalogueVersion = "1.0.0-pilot",
                            exerciseCount = 26,
                            muscleCount = 44,
                            lastSeededEpochMillis = 1000L
                        ),
                        preferences = UserPreferences()
                    ),
                    onStartWorkoutClick = {},
                    onBrowseExercisesClick = {},
                    onOpenWorkoutClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Start Workout").assertIsDisplayed()
        composeRule.onNodeWithText("1.0.0-pilot").assertIsDisplayed()
        composeRule.onNodeWithText("0/7").assertIsDisplayed()
    }

    @Test
    fun homeScreenDisplaysResumeAndRecentWorkouts() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    uiState = HomeUiState(
                        isLoading = false,
                        todayLocalDateIso = "2026-12-11",
                        catalogueStatus = CatalogueStatus("1.0.0-pilot", 26, 44, 1000L),
                        preferences = UserPreferences(weightUnit = WeightUnit.KG),
                        activeSessionSummary = WorkoutSessionSummary(
                            id = "active-1",
                            name = "Upper A",
                            startedAtEpochMillis = 1000L,
                            endedAtEpochMillis = null,
                            localDateIso = "2026-12-11",
                            status = WorkoutSessionStatus.IN_PROGRESS,
                            exerciseCount = 2,
                            completedSetCount = 4,
                            totalSegmentCount = 5,
                            externalVolumeKg = 2400.0
                        ),
                        recentSessions = listOf(
                            WorkoutSessionSummary(
                                id = "done-1",
                                name = "Lower B",
                                startedAtEpochMillis = 500L,
                                endedAtEpochMillis = 900L,
                                localDateIso = "2026-12-10",
                                status = WorkoutSessionStatus.COMPLETED,
                                exerciseCount = 4,
                                completedSetCount = 12,
                                totalSegmentCount = 12,
                                externalVolumeKg = 4800.0
                            )
                        ),
                        weeklyTrainingDays = 2,
                        weeklyCompletedSets = 12
                    ),
                    onStartWorkoutClick = {},
                    onBrowseExercisesClick = {},
                    onOpenWorkoutClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Resume Workout").assertIsDisplayed()
        composeRule.onNodeWithText("Upper A").assertIsDisplayed()
        composeRule.onNodeWithText("Lower B").assertIsDisplayed()
    }

    @Test
    fun workoutScreenDisplaysDropSetSegmentsAndNonBlockingTimer() {
        val dropSet = PerformedSet(
            id = "set-1",
            workoutExerciseEntryId = "entry-1",
            setNumber = 1,
            setType = SetType.DROP,
            isCompleted = true,
            segments = listOf(
                SetSegment(
                    id = "seg-1",
                    performedSetId = "set-1",
                    segmentIndex = 0,
                    loadKg = 100.0,
                    loadKind = LoadKind.EXTERNAL_LOAD,
                    reps = 8
                ),
                SetSegment(
                    id = "seg-2",
                    performedSetId = "set-1",
                    segmentIndex = 1,
                    loadKg = 80.0,
                    loadKind = LoadKind.EXTERNAL_LOAD,
                    reps = 6
                )
            )
        )
        val session = WorkoutSession(
            id = "session-1",
            name = "Push Day",
            startedAtEpochMillis = 1000L,
            endedAtEpochMillis = null,
            localDateIso = "2026-12-11",
            timezoneId = "UTC",
            status = WorkoutSessionStatus.IN_PROGRESS,
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "entry-1",
                    workoutSessionId = "session-1",
                    exerciseId = "barbell_bench_press",
                    exerciseNameSnapshot = "Barbell Bench Press",
                    position = 0,
                    sets = listOf(dropSet)
                )
            )
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                WorkoutScreen(
                    uiState = WorkoutUiState(
                        isLoading = false,
                        session = session,
                        weightUnit = WeightUnit.KG,
                        restTimer = RestTimerUiState(
                            isVisible = true,
                            totalSeconds = 90,
                            remainingSeconds = 90,
                            isRunning = false
                        )
                    ),
                    onStartWorkout = {},
                    onUpdateSessionMetadata = { _, _ -> },
                    onPickerQueryChange = {},
                    onPickerMuscleGroupSelected = {},
                    onPickerToggleFavoritesOnly = {},
                    onPickerClearFilters = {},
                    onAddExercise = {},
                    onRemoveExercise = {},
                    onMoveExercise = { _, _ -> },
                    onSelectVariant = { _, _ -> },
                    onUpdateEntryNotes = { _, _ -> },
                    onAddSet = {},
                    onDuplicateSet = {},
                    onDeleteSet = {},
                    onUpdateSet = { _, _, _, _, _, _, _, _ -> },
                    onApplyPreviousSetSuggestion = { _, _ -> },
                    onAddDropSegment = {},
                    onUpdateSegment = { _, _, _, _, _, _, _, _ -> },
                    onStepSegmentWeight = { _, _ -> },
                    onRemoveSegment = {},
                    onMoveSegment = { _, _, _ -> },
                    onFinishWorkout = {},
                    onAbandonWorkout = {},
                    onOpenRestTimer = {},
                    onToggleRestTimerPause = {},
                    onAdjustRestTimer = {},
                    onSelectRestPreset = {},
                    onDismissRestTimer = {},
                    onDismissError = {},
                    onOpenExerciseDetail = {},
                    onDoneEditing = {}
                )
            }
        }

        composeRule.onNodeWithText("REST TIMER").assertIsDisplayed()
        composeRule.onNodeWithText("01:30").assertIsDisplayed()
        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed()
        composeRule.onNodeWithText("2 segments").assertIsDisplayed()
        composeRule.onNodeWithText("SEG 1").assertIsDisplayed()
        composeRule.onNodeWithText("SEG 2").assertIsDisplayed()
        composeRule.onNodeWithText("Add drop segment").assertIsDisplayed()
        composeRule.onNodeWithText("Add set").assertIsDisplayed()
    }

    @Test
    fun exercisesScreenDisplaysExerciseSummaryCard() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                ExercisesScreen(
                    uiState = ExercisesUiState(
                        isLoading = false,
                        exercises = listOf(
                            ExerciseListItem(
                                exercise = sampleExercise(),
                                primeMoverLabels = listOf("Mid Chest"),
                                secondaryContributorCount = 3,
                                equipmentNames = listOf("Barbell"),
                                movementPatternNames = listOf("Horizontal Push"),
                                isFavorite = true,
                                lastPerformedEpochMillis = null
                            )
                        )
                    ),
                    onQueryChange = {},
                    onMuscleGroupSelected = {},
                    onEquipmentSelected = {},
                    onMovementPatternSelected = {},
                    onToggleFavoritesOnly = {},
                    onSortOrderSelected = {},
                    onClearFilters = {},
                    onToggleFavorite = {},
                    onRetrySeed = {},
                    onExerciseClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed()
        composeRule.onNodeWithText("Mid Chest").assertIsDisplayed()
    }

    @Test
    fun exerciseDetailDisplaysContributionGroupsAnd3dDisclosure() {
        val visibleMuscle = Muscle(
            id = "pec_sternal",
            parentId = null,
            bodyRegionId = "upper_push",
            muscleGroupId = "chest",
            name = "Pectoralis Major (Sternal)",
            commonName = "Mid Chest",
            anatomicalLevel = AnatomicalLevel.HEAD,
            sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
            depthLayer = MuscleDepthLayer.SUPERFICIAL,
            description = "",
            functionTags = emptyList(),
            isVisibleIn3D = true,
            meshNodeIds = listOf("muscle.pec_sternal.left"),
            source = "pilot",
            confidenceNotes = "",
            revision = 1
        )
        val deepMuscle = visibleMuscle.copy(
            id = "rotator_cuff",
            name = "Rotator Cuff",
            commonName = "Rotator Cuff",
            depthLayer = MuscleDepthLayer.DEEP,
            isVisibleIn3D = false,
            meshNodeIds = emptyList()
        )
        val prime = ExerciseMuscleContribution(
            muscle = visibleMuscle,
            mapping = ExerciseMuscleMapping(
                id = "m1",
                exerciseId = "barbell_bench_press",
                variantId = null,
                muscleRegionId = "pec_sternal",
                contributionLevel = ContributionLevel.PRIME_MOVER,
                role = "prime_mover",
                confidence = ConfidenceLevel.HIGH,
                rationale = "Primary horizontal adduction prime mover.",
                conditions = emptyList(),
                sourceIds = listOf("src_1"),
                reviewStatus = ReviewStatus.PUBLISHED,
                revision = 1
            ),
            isVariantOverride = false
        )
        val stabilizer = ExerciseMuscleContribution(
            muscle = deepMuscle,
            mapping = ExerciseMuscleMapping(
                id = "m2",
                exerciseId = "barbell_bench_press",
                variantId = null,
                muscleRegionId = "rotator_cuff",
                contributionLevel = ContributionLevel.STABILIZER,
                role = "stabilizer",
                confidence = ConfidenceLevel.MEDIUM,
                rationale = "Dynamically centers humeral head.",
                conditions = emptyList(),
                sourceIds = listOf("src_1"),
                reviewStatus = ReviewStatus.PUBLISHED,
                revision = 1
            ),
            isVariantOverride = false
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                ExerciseDetailScreen(
                    uiState = ExerciseDetailUiState(
                        isLoading = false,
                        detail = ExerciseDetail(
                            exercise = sampleExercise(),
                            equipment = listOf(Equipment("barbell", "Barbell", "free_weight")),
                            movementPatterns = emptyList(),
                            categories = emptyList(),
                            variants = emptyList(),
                            baseContributions = listOf(prime, stabilizer),
                            variantContributions = emptyMap(),
                            sourcesById = emptyMap(),
                            isFavorite = false,
                            userNotes = ""
                        ),
                        activeContributions = listOf(prime, stabilizer),
                        primeMovers = listOf(prime),
                        stabilizers = listOf(stabilizer)
                    ),
                    onSelectVariant = {},
                    onToggleFavorite = {},
                    onNotesDraftChange = {},
                    onSaveNotes = {}
                )
            }
        }

        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed()
        composeRule.onNodeWithText("PRIME MOVERS").assertIsDisplayed()
        composeRule.onNodeWithText("STABILIZERS").assertIsDisplayed()
        composeRule.onNodeWithText("Not separately visualized in 3D").assertIsDisplayed()
    }

    @Test
    fun historyScreenDisplaysDateRangePeriodSummaryAndExposureLabels() {
        val range = AnalyticsDateRange(DateRangePreset.WEEK, "2026-12-05", "2026-12-11")
        val prevRange = AnalyticsDateRange(DateRangePreset.WEEK, "2026-11-28", "2026-12-04")
        val summary = WorkoutSessionSummary(
            id = "w1",
            name = "Upper A",
            startedAtEpochMillis = 1000L,
            endedAtEpochMillis = 3601_000L,
            localDateIso = "2026-12-10",
            status = WorkoutSessionStatus.COMPLETED,
            exerciseCount = 2,
            completedSetCount = 6,
            totalSegmentCount = 7,
            externalVolumeKg = 3200.0
        )
        val session = WorkoutSession(
            id = "w1",
            name = "Upper A",
            startedAtEpochMillis = 1000L,
            endedAtEpochMillis = 3601_000L,
            localDateIso = "2026-12-10",
            timezoneId = "UTC",
            status = WorkoutSessionStatus.COMPLETED
        )
        val comparison = PeriodComparison(
            current = PeriodAnalyticsSummary(
                range = range,
                sessionCount = 1,
                trainingDaysCount = 1,
                workingSetCount = 6,
                totalReps = 48,
                externalVolumeKg = 3200.0,
                hasNonExternalSegments = false,
                averageSessionDurationSeconds = 3600,
                averageRestSeconds = null
            ),
            previous = PeriodAnalyticsSummary(
                range = prevRange,
                sessionCount = 0,
                trainingDaysCount = 0,
                workingSetCount = 0,
                totalReps = 0,
                externalVolumeKg = 0.0,
                hasNonExternalSegments = false,
                averageSessionDurationSeconds = null,
                averageRestSeconds = null
            ),
            sessionCountDelta = 1,
            trainingDaysDelta = 1,
            workingSetDelta = 6,
            totalRepsDelta = 48,
            externalVolumeKgDelta = 3200.0
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                HistoryScreen(
                    uiState = HistoryUiState(
                        isLoading = false,
                        selectedRange = range,
                        selectedSection = HistorySection.SESSIONS,
                        weightUnit = WeightUnit.KG,
                        periodComparison = comparison,
                        dateGroups = listOf(
                            HistoryDateGroup(
                                localDateIso = "2026-12-10",
                                sessions = listOf(HistorySessionItem(session, summary, 3600))
                            )
                        )
                    ),
                    onSelectPreset = {},
                    onSelectCustomRange = { _, _ -> },
                    onSelectSection = {},
                    onSelectExerciseForTrend = {},
                    onOpenSessionDetail = {},
                    onEditSession = {},
                    onDuplicateSession = {},
                    onDeleteSession = {},
                    onDismissError = {}
                )
            }
        }

        composeRule.onNodeWithText("DATE RANGE").assertIsDisplayed()
        composeRule.onNodeWithText("Upper A").assertIsDisplayed()
        composeRule.onNodeWithText("3200").assertIsDisplayed()
    }

    @Test
    fun historyExposureSectionShowsQualitativeBandsAndDisclaimer() {
        val range = AnalyticsDateRange(DateRangePreset.WEEK, "2026-12-05", "2026-12-11")
        val chestMuscle = Muscle(
            id = "pec_sternal",
            parentId = null,
            bodyRegionId = "upper_push",
            muscleGroupId = "chest",
            name = "Pectoralis Major (Sternal)",
            commonName = "Mid Chest",
            anatomicalLevel = AnatomicalLevel.HEAD,
            sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
            depthLayer = MuscleDepthLayer.SUPERFICIAL,
            description = "",
            functionTags = emptyList(),
            isVisibleIn3D = true,
            meshNodeIds = emptyList(),
            source = "pilot",
            confidenceNotes = "",
            revision = 1
        )
        val exposure = PeriodMuscleExposureSummary(
            range = range,
            scaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
            includeWarmups = false,
            warmupWeight = 0.25,
            maxMuscleScoreInPeriod = 3.0,
            totalCompletedSessions = 1,
            totalContributingWorkingSets = 3,
            muscles = listOf(
                MuscleExposureSummary(
                    muscle = chestMuscle,
                    rawExposureScore = 3.0,
                    leftExposureScore = 3.0,
                    rightExposureScore = 3.0,
                    exposureBand = ExposureBand.VERY_HIGH,
                    leftExposureBand = ExposureBand.VERY_HIGH,
                    rightExposureBand = ExposureBand.VERY_HIGH,
                    contributingSetCount = 3,
                    contributingSessionCount = 1,
                    contributingExercises = emptyList()
                )
            )
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                HistoryScreen(
                    uiState = HistoryUiState(
                        isLoading = false,
                        selectedRange = range,
                        selectedSection = HistorySection.EXPOSURE,
                        exposureSummary = exposure
                    ),
                    onSelectPreset = {},
                    onSelectCustomRange = { _, _ -> },
                    onSelectSection = {},
                    onSelectExerciseForTrend = {},
                    onOpenSessionDetail = {},
                    onEditSession = {},
                    onDuplicateSession = {},
                    onDeleteSession = {},
                    onDismissError = {}
                )
            }
        }

        composeRule.onNodeWithText("Mid Chest").assertIsDisplayed()
        composeRule.onNodeWithText("Very high").assertIsDisplayed()
    }

    private fun sampleExercise() = Exercise(
        id = "barbell_bench_press",
        slug = "barbell-bench-press",
        name = "Barbell Bench Press",
        aliases = listOf("Flat Bench"),
        description = "Horizontal chest press.",
        instructions = listOf("Lower bar to chest and press up."),
        formMistakes = listOf("Bouncing bar off chest."),
        safetyNotes = listOf("Use safety pins when lifting alone."),
        equipmentIds = listOf("barbell"),
        movementPatternIds = listOf("horizontal_push"),
        categoryIds = listOf("compound"),
        difficulty = ExerciseDifficulty.INTERMEDIATE,
        unilateralMode = UnilateralMode.BILATERAL,
        isBodyweight = false,
        isTimed = false,
        isCustom = false,
        source = "pilot",
        revision = 1,
        isArchived = false
    )
}
