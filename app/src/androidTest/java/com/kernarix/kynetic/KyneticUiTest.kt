package com.kernarix.kynetic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.BackupPreview
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DataAvailabilityState
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.Equipment
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseImprovementSummary
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseMetricProgress
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExerciseProgressMetric
import com.kernarix.kynetic.core.model.ExerciseSessionMetricPoint
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ImportMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleExerciseContributionSummary
import com.kernarix.kynetic.core.model.MuscleExposureSummary
import com.kernarix.kynetic.core.model.MuscleGroup
import com.kernarix.kynetic.core.model.MuscleRenderState
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PerformanceReport
import com.kernarix.kynetic.core.model.PerformanceSummaryStats
import com.kernarix.kynetic.core.model.PerformanceTimeframe
import com.kernarix.kynetic.core.model.PerformanceTimelineBucket
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodAnalyticsSummary
import com.kernarix.kynetic.core.model.PeriodComparison
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.TrainingTrendMetric
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import com.kernarix.kynetic.feature.customexercise.CustomExerciseEditorScreen
import com.kernarix.kynetic.feature.customexercise.CustomExerciseEditorUiState
import com.kernarix.kynetic.feature.customexercise.EditableMappingItem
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
import com.kernarix.kynetic.feature.muscles.MuscleMapListItem
import com.kernarix.kynetic.feature.muscles.MusclesScreen
import com.kernarix.kynetic.feature.muscles.MusclesUiState
import com.kernarix.kynetic.feature.performance.PerformanceScreen
import com.kernarix.kynetic.feature.performance.PerformanceUiState
import com.kernarix.kynetic.feature.settings.SettingsScreen
import com.kernarix.kynetic.feature.settings.SettingsUiState
import com.kernarix.kynetic.feature.workout.RestTimerUiState
import com.kernarix.kynetic.feature.workout.WorkoutScreen
import com.kernarix.kynetic.feature.workout.WorkoutUiState
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyRenderSource
import com.kernarix.kynetic.visualization.anatomy3d.AnatomyViewMode
import com.kernarix.kynetic.visualization.anatomy3d.BilateralExposureBands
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
    fun homeScreenDisplaysFirstRunGuideAndBackupReminderStates() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    uiState = HomeUiState(
                        isLoading = false,
                        todayLocalDateIso = "2026-12-11",
                        catalogueStatus = CatalogueStatus("1.0.0", 65, 44, 1000L),
                        showOnboarding = true,
                        showBackupReminder = false
                    ),
                    onStartWorkoutClick = {},
                    onBrowseExercisesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("FIRST-RUN GUIDE").assertIsDisplayed()
        composeRule.onNodeWithText("Offline storage, backups & exposure estimates").assertIsDisplayed()
        composeRule.onNodeWithText("Got it").assertIsDisplayed()
    }

    @Test
    fun homeScreenDisplaysBackupReminderWhenOnboardingCompleted() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                HomeScreen(
                    uiState = HomeUiState(
                        isLoading = false,
                        todayLocalDateIso = "2026-12-11",
                        catalogueStatus = CatalogueStatus("1.0.0", 65, 44, 1000L),
                        showOnboarding = false,
                        showBackupReminder = true,
                        lastBackupDateIso = null
                    ),
                    onStartWorkoutClick = {},
                    onBrowseExercisesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("LOCAL BACKUP REMINDER").assertIsDisplayed()
        composeRule.onNodeWithText("No local backup exported yet").assertIsDisplayed()
        composeRule.onNodeWithText("Open Backup").assertIsDisplayed()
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
        composeRule.onNodeWithText("Barbell Bench Press").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 segments").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SEG 1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SEG 2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Add drop segment").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Add set").performScrollTo().assertIsDisplayed()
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
    fun exercisesScreenSearchInputAcceptsTypingWithoutAsyncStateOverwrite() {
        val reportedQueries = mutableListOf<String>()
        var screenState by mutableStateOf(ExercisesUiState(isLoading = false))

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                ExercisesScreen(
                    uiState = screenState,
                    onQueryChange = { text -> reportedQueries += text },
                    onMuscleGroupSelected = {},
                    onEquipmentSelected = {},
                    onMovementPatternSelected = {},
                    onToggleFavoritesOnly = {},
                    onSortOrderSelected = {},
                    onClearFilters = { reportedQueries += "<cleared>" },
                    onToggleFavorite = {},
                    onRetrySeed = {},
                    onExerciseClick = {}
                )
            }
        }

        val searchField = composeRule.onNode(hasSetTextAction())
        searchField.performTextInput("b")
        searchField.performTextInput("e")
        searchField.performTextInput("n")
        searchField.performTextInput("c")
        searchField.performTextInput("h")

        // Even while uiState.query.query lags behind, the field preserves typed text cleanly
        composeRule.onNode(hasSetTextAction() and hasText("bench")).assertIsDisplayed()
        org.junit.Assert.assertEquals("bench", reportedQueries.last())

        composeRule.onNodeWithContentDescription("Clear search query").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("bench")).assertDoesNotExist()
        org.junit.Assert.assertEquals("", reportedQueries.last())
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
        composeRule.onNodeWithText("PRIME MOVERS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("STABILIZERS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Not separately visualized in 3D").performScrollTo().assertIsDisplayed()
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
        composeRule.onAllNodesWithText("Very high").assertCountEquals(2)
        composeRule.onAllNodesWithText("Very high").onFirst().assertIsDisplayed()
    }

    @Test
    fun musclesScreen2dFallbackDisplaysLegendAndSynchronizedList() {
        val range = AnalyticsDateRange(DateRangePreset.WEEK, "2026-12-05", "2026-12-11")
        val chestItem = sampleMuscleItem(
            id = "pec_sternal",
            name = "Pectoralis Major (Sternocostal)",
            commonName = "Mid/lower chest",
            isVisibleIn3D = true,
            depthLayer = MuscleDepthLayer.SUPERFICIAL,
            band = ExposureBand.HIGH,
            score = 4.0
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                MusclesScreen(
                    uiState = MusclesUiState(
                        isLoading = false,
                        selectedRange = range,
                        viewMode = AnatomyViewMode.TWO_D,
                        renderSource = AnatomyRenderSource.FALLBACK_2D,
                        muscleGroups = listOf(MuscleGroup("chest", "upper_body", "Chest", 1)),
                        allMuscles = listOf(chestItem),
                        filteredMuscles = listOf(chestItem),
                        renderStates = mapOf(
                            "pec_sternal" to MuscleRenderState(
                                muscleId = "pec_sternal",
                                exposureBand = ExposureBand.HIGH,
                                dataState = DataAvailabilityState.AVAILABLE
                            )
                        ),
                        bilateralBands = mapOf(
                            "pec_sternal" to BilateralExposureBands(ExposureBand.HIGH, ExposureBand.HIGH)
                        ),
                        totalCompletedSessions = 1,
                        totalContributingWorkingSets = 4
                    ),
                    onSelectPreset = {},
                    onSelectCustomRange = { _, _ -> },
                    onSelectHeatmapScaleMode = {},
                    onSelectViewMode = {},
                    onSelectSideFilter = {},
                    onSelectLayerFilter = {},
                    onToggleIsolateSelected = {},
                    onApplyCameraPreset = {},
                    onSelectMuscle = {},
                    onOpenDetailSheet = {},
                    onDismissDetailSheet = {},
                    onSearchQueryChange = {},
                    onSelectMuscleGroupFilter = {},
                    onRenderSourceChanged = {},
                    onBindingReport = {},
                    on3dUnavailable = {},
                    onOpenExerciseDetail = {}
                )
            }
        }

        composeRule.onNodeWithText("ESTIMATED TRAINING EXPOSURE SCALE").assertIsDisplayed()
        composeRule.onNodeWithTag("anatomy_2d_front").assertIsDisplayed()
        composeRule.onNodeWithTag("anatomy_2d_back").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Mid/lower chest"))
        composeRule.onNodeWithText("Mid/lower chest").assertIsDisplayed()
    }

    @Test
    fun musclesScreenDetailSheetDisplaysDisclosureAndContributors() {
        val range = AnalyticsDateRange(DateRangePreset.WEEK, "2026-12-05", "2026-12-11")
        val deepItem = sampleMuscleItem(
            id = "rotator_cuff",
            name = "Rotator Cuff Complex",
            commonName = "Deep shoulder stabilizers",
            isVisibleIn3D = false,
            depthLayer = MuscleDepthLayer.DEEP,
            band = ExposureBand.LOW,
            score = 1.5
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                MusclesScreen(
                    uiState = MusclesUiState(
                        isLoading = false,
                        selectedRange = range,
                        viewMode = AnatomyViewMode.TWO_D,
                        renderSource = AnatomyRenderSource.FALLBACK_2D,
                        selectedMuscleId = "rotator_cuff",
                        isDetailSheetOpen = true,
                        selectedMuscleDetail = deepItem,
                        allMuscles = listOf(deepItem),
                        filteredMuscles = listOf(deepItem),
                        nonVisualizedIn3dMuscles = listOf(deepItem),
                        totalCompletedSessions = 1,
                        totalContributingWorkingSets = 4
                    ),
                    onSelectPreset = {},
                    onSelectCustomRange = { _, _ -> },
                    onSelectHeatmapScaleMode = {},
                    onSelectViewMode = {},
                    onSelectSideFilter = {},
                    onSelectLayerFilter = {},
                    onToggleIsolateSelected = {},
                    onApplyCameraPreset = {},
                    onSelectMuscle = {},
                    onOpenDetailSheet = {},
                    onDismissDetailSheet = {},
                    onSearchQueryChange = {},
                    onSelectMuscleGroupFilter = {},
                    onRenderSourceChanged = {},
                    onBindingReport = {},
                    on3dUnavailable = {},
                    onOpenExerciseDetail = {}
                )
            }
        }

        composeRule.onNodeWithText("ESTIMATED TRAINING EXPOSURE").assertIsDisplayed()
        composeRule.onNodeWithText("Deep shoulder stabilizers").assertIsDisplayed()
        composeRule.onNodeWithText("Barbell Bench Press").assertIsDisplayed()
        composeRule.onNodeWithText("Not separately visualized in 3D").assertIsDisplayed()
    }

    @Test
    fun settingsScreenDisplaysBackupActionsAndValidPreviewDialog() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    uiState = SettingsUiState(
                        catalogueStatus = CatalogueStatus("1.0.0-pilot", 26, 44, 1000L),
                        importPreview = BackupPreview(
                            format = "kynetic-backup",
                            schemaVersion = 1,
                            appVersion = "1.0.0",
                            catalogueVersion = "1.0.0-pilot",
                            exportedAtEpochMillis = 1_765_000_000_000L,
                            exportedAtIso = "2026-12-11T00:00:00Z",
                            sessionCount = 4,
                            entryCount = 12,
                            setCount = 36,
                            segmentCount = 40,
                            customExerciseCount = 2,
                            overrideCount = 1,
                            customMappingCount = 3,
                            favoriteCount = 5,
                            exerciseStateCount = 6,
                            userTagCount = 4
                        ),
                        selectedImportMode = ImportMode.MERGE
                    ),
                    onWeightUnitSelected = {},
                    onThemeModeSelected = {},
                    onIncludeWarmupsChanged = {},
                    onHeatmapScaleModeSelected = {},
                    onSaveBodyweightKg = {},
                    onExportBackupClick = {},
                    onCopyBackupJsonClick = {},
                    onImportBackupFileClick = {},
                    onOpenPasteJsonDialog = {},
                    onPasteJsonChange = {},
                    onAnalyzePastedJson = {},
                    onDismissPasteJsonDialog = {},
                    onImportModeSelected = {},
                    onConfirmImportClick = {},
                    onDismissImportPreview = {},
                    onConfirmReplaceAndImport = {},
                    onDismissReplaceConfirm = {},
                    onRestoreRecoverySnapshot = {},
                    onRequestResetUserData = {},
                    onConfirmResetUserData = {},
                    onDismissResetUserData = {},
                    onDismissFeedback = {}
                )
            }
        }

        composeRule.onNodeWithText("Export full backup (.kynetic.json)").assertIsDisplayed()
        composeRule.onNodeWithText("Backup import preview").assertIsDisplayed()
        composeRule.onNodeWithText("Workouts").assertIsDisplayed()
        composeRule.onNodeWithText("Conflict policy").assertIsDisplayed()
        composeRule.onNodeWithText("Merge").assertIsDisplayed()
        composeRule.onNodeWithText("Replace User Data").assertIsDisplayed()
    }

    @Test
    fun settingsScreenDisplaysLastExportDateAndLicencesDialog() {
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    uiState = SettingsUiState(
                        catalogueStatus = CatalogueStatus("1.0.0", 65, 44, 1000L),
                        lastBackupDateIso = "2026-12-10",
                        showLicencesDialog = true
                    ),
                    onWeightUnitSelected = {},
                    onThemeModeSelected = {},
                    onIncludeWarmupsChanged = {},
                    onHeatmapScaleModeSelected = {},
                    onSaveBodyweightKg = {},
                    onExportBackupClick = {},
                    onCopyBackupJsonClick = {},
                    onImportBackupFileClick = {},
                    onOpenPasteJsonDialog = {},
                    onPasteJsonChange = {},
                    onAnalyzePastedJson = {},
                    onDismissPasteJsonDialog = {},
                    onImportModeSelected = {},
                    onConfirmImportClick = {},
                    onDismissImportPreview = {},
                    onConfirmReplaceAndImport = {},
                    onDismissReplaceConfirm = {},
                    onRestoreRecoverySnapshot = {},
                    onRequestResetUserData = {},
                    onConfirmResetUserData = {},
                    onDismissResetUserData = {},
                    onDismissFeedback = {}
                )
            }
        }

        composeRule.onNodeWithText("Last local export: 2026-12-10").assertIsDisplayed()
        composeRule.onNodeWithText("Open-source & 3D asset notices").assertIsDisplayed()
        composeRule.onNodeWithText("Anatomy & 3D Asset Provenance").assertIsDisplayed()
    }

    @Test
    fun customExerciseEditorDisplaysOverrideBannerAndMuscles() {
        val pecMuscle = Muscle(
            id = "pec_sternal",
            parentId = null,
            bodyRegionId = "upper_body",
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

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                CustomExerciseEditorScreen(
                    uiState = CustomExerciseEditorUiState(
                        isLoading = false,
                        isOverrideMode = true,
                        editingExerciseId = "barbell_bench_press",
                        hasActiveOverride = true,
                        name = "Barbell Bench Press",
                        mappings = listOf(
                            EditableMappingItem(
                                muscle = pecMuscle,
                                contributionLevel = ContributionLevel.PRIME_MOVER,
                                confidence = ConfidenceLevel.HIGH,
                                rationale = "Primary mover."
                            )
                        )
                    ),
                    onNameChange = {},
                    onAliasesChange = {},
                    onDescriptionChange = {},
                    onInstructionsChange = {},
                    onFormMistakesChange = {},
                    onSafetyNotesChange = {},
                    onTagsChange = {},
                    onOverrideNotesChange = {},
                    onToggleEquipment = {},
                    onToggleMovementPattern = {},
                    onToggleCategory = {},
                    onDifficultySelected = {},
                    onUnilateralModeSelected = {},
                    onBodyweightChanged = {},
                    onTimedChanged = {},
                    onOpenMusclePicker = {},
                    onDismissMusclePicker = {},
                    onMuscleSearchChange = {},
                    onAddMuscleMapping = { _, _ -> },
                    onMappingLevelChanged = { _, _ -> },
                    onMappingConfidenceChanged = { _, _ -> },
                    onMappingRationaleChanged = { _, _ -> },
                    onRemoveMuscleMapping = {},
                    onSave = {},
                    onResetOverridesAndMappings = {},
                    onCancel = {}
                )
            }
        }

        composeRule.onNodeWithText(
            "Non-destructive built-in override: bundled catalogue assets stay untouched and your overrides & custom mappings are preserved across updates and backups."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("MUSCLE CONTRIBUTION MAPPINGS (1)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Mid Chest").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Save override").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun performanceScreenDisplaysPercentImprovementsAndCharts() {
        val currentRange = AnalyticsDateRange(DateRangePreset.MONTH, "2026-11-12", "2026-12-11")
        val prevRange = AnalyticsDateRange(DateRangePreset.MONTH, "2026-10-13", "2026-11-11")
        val benchImprovement = ExerciseImprovementSummary(
            exerciseId = "bench",
            exerciseName = "Barbell Bench Press",
            sessionCount = 2,
            firstDateIso = "2026-11-20",
            latestDateIso = "2026-12-10",
            hasMixedVariants = false,
            primaryMetric = ExerciseProgressMetric.ESTIMATED_ONE_RM,
            primaryPercentChange = 15.0,
            estimatedOneRmProgress = ExerciseMetricProgress(
                metric = ExerciseProgressMetric.ESTIMATED_ONE_RM,
                baselineValue = 100.0,
                latestValue = 115.0,
                bestValue = 115.0,
                bestDateIso = "2026-12-10",
                absoluteDelta = 15.0,
                percentChange = 15.0
            ),
            maxLoadProgress = ExerciseMetricProgress(
                metric = ExerciseProgressMetric.MAX_LOAD,
                baselineValue = 85.0,
                latestValue = 95.0,
                bestValue = 95.0,
                bestDateIso = "2026-12-10",
                absoluteDelta = 10.0,
                percentChange = 11.8
            ),
            volumeProgress = ExerciseMetricProgress(
                metric = ExerciseProgressMetric.SESSION_VOLUME,
                baselineValue = 1200.0,
                latestValue = 1500.0,
                bestValue = 1500.0,
                bestDateIso = "2026-12-10",
                absoluteDelta = 300.0,
                percentChange = 25.0
            ),
            repsProgress = ExerciseMetricProgress(
                metric = ExerciseProgressMetric.TOTAL_REPS,
                baselineValue = 15.0,
                latestValue = 18.0,
                bestValue = 18.0,
                bestDateIso = "2026-12-10",
                absoluteDelta = 3.0,
                percentChange = 20.0
            ),
            points = listOf(
                ExerciseSessionMetricPoint(
                    sessionId = "s1",
                    localDateIso = "2026-11-20",
                    startedAtEpochMillis = 1000L,
                    variantId = null,
                    variantName = null,
                    estimatedOneRmKg = 100.0,
                    maxLoadKg = 85.0,
                    externalVolumeKg = 1200.0,
                    totalReps = 15,
                    completedWorkingSets = 3,
                    bestRepsAtMaxLoad = 5
                ),
                ExerciseSessionMetricPoint(
                    sessionId = "s2",
                    localDateIso = "2026-12-10",
                    startedAtEpochMillis = 2000L,
                    variantId = null,
                    variantName = null,
                    estimatedOneRmKg = 115.0,
                    maxLoadKg = 95.0,
                    externalVolumeKg = 1500.0,
                    totalReps = 18,
                    completedWorkingSets = 3,
                    bestRepsAtMaxLoad = 6
                )
            )
        )
        val report = PerformanceReport(
            summary = PerformanceSummaryStats(
                timeframe = PerformanceTimeframe.THIRTY_DAYS,
                currentRange = currentRange,
                comparisonRange = prevRange,
                comparisonLabel = "vs prior 30d",
                sessionCount = 4,
                previousSessionCount = 3,
                sessionCountPercentChange = 33.3,
                trainingDaysCount = 4,
                previousTrainingDaysCount = 3,
                workingSetCount = 24,
                previousWorkingSetCount = 20,
                workingSetPercentChange = 20.0,
                totalReps = 180,
                previousTotalReps = 150,
                totalRepsPercentChange = 20.0,
                externalVolumeKg = 4500.0,
                previousExternalVolumeKg = 3600.0,
                volumePercentChange = 25.0,
                avgStrengthPercentChange = 15.0,
                strengthTrackedExerciseCount = 1,
                hasNonExternalSegments = false,
                totalCompletedSessionsAllTime = 7
            ),
            timelineBuckets = listOf(
                PerformanceTimelineBucket("11/16", "2026-11-16", "2026-11-22", 2, 2000.0, 10, 80),
                PerformanceTimelineBucket("12/07", "2026-12-07", "2026-12-11", 2, 2500.0, 14, 100)
            ),
            exerciseImprovements = listOf(benchImprovement),
            muscleProgress = emptyList()
        )

        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                PerformanceScreen(
                    uiState = PerformanceUiState(
                        isLoading = false,
                        selectedTimeframe = PerformanceTimeframe.THIRTY_DAYS,
                        selectedTrainingMetric = TrainingTrendMetric.VOLUME,
                        selectedExercise = benchImprovement,
                        selectedExerciseMetric = ExerciseProgressMetric.ESTIMATED_ONE_RM,
                        weightUnit = WeightUnit.KG,
                        report = report
                    ),
                    onSelectTimeframe = {},
                    onSelectTrainingMetric = {},
                    onSelectExercise = {},
                    onSelectExerciseMetric = {},
                    onStartWorkoutClick = {},
                    onOpenExerciseDetail = {},
                    onOpenMusclesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("PERFORMANCE OVERVIEW").assertIsDisplayed()
        composeRule.onNodeWithText("4500").assertIsDisplayed()
        composeRule.onNodeWithText("+15.0%").assertIsDisplayed()
        composeRule.onNodeWithTag("performance_bar_chart_canvas").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("EXERCISE PROGRESSION"))
        composeRule.onNodeWithTag("performance_line_chart_canvas").assertIsDisplayed()
    }

    @Test
    fun performanceScreenDisplaysEmptyStateWhenNoCompletedWorkouts() {
        val currentRange = AnalyticsDateRange(DateRangePreset.MONTH, "2026-11-12", "2026-12-11")
        composeRule.setContent {
            KyneticTheme(themeMode = ThemeMode.DARK) {
                PerformanceScreen(
                    uiState = PerformanceUiState(
                        isLoading = false,
                        selectedTimeframe = PerformanceTimeframe.THIRTY_DAYS,
                        report = PerformanceReport(
                            summary = PerformanceSummaryStats(
                                timeframe = PerformanceTimeframe.THIRTY_DAYS,
                                currentRange = currentRange,
                                comparisonRange = null,
                                comparisonLabel = "vs prior 30d",
                                sessionCount = 0,
                                previousSessionCount = 0,
                                sessionCountPercentChange = null,
                                trainingDaysCount = 0,
                                previousTrainingDaysCount = 0,
                                workingSetCount = 0,
                                previousWorkingSetCount = 0,
                                workingSetPercentChange = null,
                                totalReps = 0,
                                previousTotalReps = 0,
                                totalRepsPercentChange = null,
                                externalVolumeKg = 0.0,
                                previousExternalVolumeKg = 0.0,
                                volumePercentChange = null,
                                avgStrengthPercentChange = null,
                                strengthTrackedExerciseCount = 0,
                                hasNonExternalSegments = false,
                                totalCompletedSessionsAllTime = 0
                            ),
                            timelineBuckets = emptyList(),
                            exerciseImprovements = emptyList(),
                            muscleProgress = emptyList()
                        )
                    ),
                    onSelectTimeframe = {},
                    onSelectTrainingMetric = {},
                    onSelectExercise = {},
                    onSelectExerciseMetric = {},
                    onStartWorkoutClick = {},
                    onOpenExerciseDetail = {},
                    onOpenMusclesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("No performance data yet").assertIsDisplayed()
        composeRule.onNodeWithText("Start Workout").assertIsDisplayed()
    }

    private fun sampleMuscleItem(
        id: String,
        name: String,
        commonName: String,
        isVisibleIn3D: Boolean,
        depthLayer: MuscleDepthLayer,
        band: ExposureBand,
        score: Double
    ): MuscleMapListItem {
        val muscle = Muscle(
            id = id,
            parentId = null,
            bodyRegionId = "upper_body",
            muscleGroupId = "chest",
            name = name,
            commonName = commonName,
            anatomicalLevel = AnatomicalLevel.REGION,
            sideMode = MuscleSideMode.BILATERAL,
            depthLayer = depthLayer,
            description = "Anatomical description.",
            functionTags = emptyList(),
            isVisibleIn3D = isVisibleIn3D,
            meshNodeIds = if (isVisibleIn3D) listOf("muscle.$id.left", "muscle.$id.right") else emptyList(),
            source = "pilot",
            confidenceNotes = "Reviewed mapping.",
            revision = 1
        )
        return MuscleMapListItem(
            muscle = muscle,
            muscleGroupName = "Chest",
            bodyRegionName = "Upper Body",
            exposureBand = band,
            rawExposureScore = score,
            leftExposureScore = score,
            rightExposureScore = score,
            leftExposureBand = band,
            rightExposureBand = band,
            contributingSetCount = 4,
            contributingSessionCount = 1,
            previousExposureBand = ExposureBand.NONE,
            previousExposureScore = 0.0,
            contributingExercises = listOf(
                MuscleExerciseContributionSummary(
                    exerciseId = "barbell_bench_press",
                    exerciseName = "Barbell Bench Press",
                    variantId = null,
                    variantName = null,
                    contributionLevel = ContributionLevel.PRIME_MOVER,
                    confidence = ConfidenceLevel.HIGH,
                    contributingSetCount = 4,
                    contributingSessionCount = 1,
                    exposureScore = score
                )
            ),
            dataState = if (isVisibleIn3D) DataAvailabilityState.AVAILABLE else DataAvailabilityState.NOT_SEPARATELY_VISUALIZED,
            highestConfidence = ConfidenceLevel.HIGH
        )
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
