package com.kernarix.kynetic

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.Equipment
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.feature.exercisedetail.ExerciseDetailScreen
import com.kernarix.kynetic.feature.exercisedetail.ExerciseDetailUiState
import com.kernarix.kynetic.feature.exercises.ExercisesScreen
import com.kernarix.kynetic.feature.exercises.ExercisesUiState
import com.kernarix.kynetic.feature.home.HomeScreen
import com.kernarix.kynetic.feature.home.HomeUiState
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
                        catalogueStatus = CatalogueStatus(
                            catalogueVersion = "1.0.0-pilot",
                            exerciseCount = 26,
                            muscleCount = 44,
                            lastSeededEpochMillis = 1000L
                        ),
                        preferences = UserPreferences()
                    ),
                    onStartWorkoutClick = {},
                    onBrowseExercisesClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Start Workout").assertIsDisplayed()
        composeRule.onNodeWithText("1.0.0-pilot").assertIsDisplayed()
        composeRule.onNodeWithText("KG").assertIsDisplayed()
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
