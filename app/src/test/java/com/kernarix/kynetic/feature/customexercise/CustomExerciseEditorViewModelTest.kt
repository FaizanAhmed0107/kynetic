package com.kernarix.kynetic.feature.customexercise

import androidx.lifecycle.SavedStateHandle
import com.kernarix.kynetic.core.domain.AnatomyRepository
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.BodyRegion
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.Equipment
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseMuscleContribution
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleGroup
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserExerciseOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomExerciseEditorViewModelTest {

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
    fun createModeValidatesBlankNameAndSavesCustomExerciseWithMappingsAndTags() = runTest {
        val exerciseRepo = FakeExerciseRepository()
        val anatomyRepo = FakeAnatomyRepository()
        val viewModel = CustomExerciseEditorViewModel(
            savedStateHandle = SavedStateHandle(),
            exerciseRepository = exerciseRepo,
            anatomyRepository = anatomyRepo
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Blank name fails validation
        viewModel.onSave()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Exercise name is required.", viewModel.uiState.value.errorMessage)
        assertNull(exerciseRepo.createdDraft)

        // Fill valid custom exercise
        viewModel.onNameChange("Landmine Press")
        viewModel.onAliasesChange("Half-Kneeling Landmine, Angled Press")
        viewModel.onTagsChange("Push, Shoulder Friendly")
        viewModel.onAddMuscleMapping(anatomyRepo.pecMuscle, ContributionLevel.PRIME_MOVER)
        viewModel.onMappingRationaleChanged(anatomyRepo.pecMuscle.id, "Upper chest & front delt line")
        viewModel.onSave()
        testDispatcher.scheduler.advanceUntilIdle()

        val created = exerciseRepo.createdDraft
        assertNotNull(created)
        assertEquals("Landmine Press", created?.name)
        assertEquals(listOf("Half-Kneeling Landmine", "Angled Press"), created?.aliases)
        assertEquals(listOf("Push", "Shoulder Friendly"), created?.tags)
        assertEquals(1, created?.mappings?.size)
        assertEquals("pec_sternal", created?.mappings?.first()?.muscleRegionId)
        assertEquals("custom_new_1", viewModel.uiState.value.savedExerciseId)
    }

    @Test
    fun overrideModeSavesNonDestructiveOverrideCustomMappingsAndSupportsReset() = runTest {
        val exerciseRepo = FakeExerciseRepository()
        val anatomyRepo = FakeAnatomyRepository()
        val viewModel = CustomExerciseEditorViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(
                    "exerciseId" to "barbell_bench_press",
                    "isOverrideMode" to true
                )
            ),
            exerciseRepository = exerciseRepo,
            anatomyRepository = anatomyRepo
        )
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isOverrideMode)
        viewModel.onNameChange("Paused Comp Bench")
        viewModel.onOverrideNotesChange("Pause 1s on chest")
        viewModel.onTagsChange("Competition")
        viewModel.onSave()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(exerciseRepo.updatedDraft)
        assertEquals("Paused Comp Bench", exerciseRepo.savedOverride?.customName)
        assertEquals("Pause 1s on chest", exerciseRepo.savedOverride?.customNotes)
        assertEquals(listOf("Competition"), exerciseRepo.savedTags)
        assertEquals(1, exerciseRepo.savedCustomMappings.size)
        assertEquals("barbell_bench_press", viewModel.uiState.value.savedExerciseId)

        viewModel.onResetOverridesAndMappings()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(exerciseRepo.clearedOverride)
        assertTrue(exerciseRepo.clearedCustomMappings)
    }

    private class FakeAnatomyRepository : AnatomyRepository {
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

        override fun observeBodyRegions(): Flow<List<BodyRegion>> = flowOf(emptyList())
        override fun observeMuscleGroups(): Flow<List<MuscleGroup>> = flowOf(emptyList())
        override fun observeMuscles(): Flow<List<Muscle>> = flowOf(listOf(pecMuscle))
        override fun observeMuscle(muscleId: String): Flow<Muscle?> = flowOf(pecMuscle.takeIf { it.id == muscleId })
    }

    private class FakeExerciseRepository : ExerciseRepository {
        var createdDraft: CustomExerciseDraft? = null
        var updatedDraft: CustomExerciseDraft? = null
        var savedOverride: UserExerciseOverride? = null
        var savedCustomMappings: List<CustomMuscleMappingDraft> = emptyList()
        var savedTags: List<String> = emptyList()
        var clearedOverride = false
        var clearedCustomMappings = false

        private val anatomy = FakeAnatomyRepository()
        private val builtInDetail = ExerciseDetail(
            exercise = Exercise(
                id = "barbell_bench_press",
                slug = "barbell-bench-press",
                name = "Barbell Bench Press",
                aliases = listOf("Flat Bench"),
                description = "Press.",
                instructions = listOf("Lower and press"),
                formMistakes = emptyList(),
                safetyNotes = emptyList(),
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
            ),
            equipment = listOf(Equipment("barbell", "Barbell", "free_weight")),
            movementPatterns = emptyList(),
            categories = emptyList(),
            variants = emptyList(),
            baseContributions = listOf(
                ExerciseMuscleContribution(
                    muscle = anatomy.pecMuscle,
                    mapping = ExerciseMuscleMapping(
                        id = "m1",
                        exerciseId = "barbell_bench_press",
                        variantId = null,
                        muscleRegionId = "pec_sternal",
                        contributionLevel = ContributionLevel.PRIME_MOVER,
                        role = "prime_mover",
                        confidence = ConfidenceLevel.HIGH,
                        rationale = "Primary.",
                        conditions = emptyList(),
                        sourceIds = emptyList(),
                        reviewStatus = ReviewStatus.PUBLISHED,
                        revision = 1
                    ),
                    isVariantOverride = false
                )
            ),
            variantContributions = emptyMap(),
            sourcesById = emptyMap(),
            isFavorite = false,
            userNotes = ""
        )

        override fun observeExercises(query: ExerciseSearchQuery): Flow<List<ExerciseListItem>> = flowOf(emptyList())
        override fun observeExerciseDetail(exerciseId: String): Flow<ExerciseDetail?> =
            MutableStateFlow(builtInDetail.takeIf { exerciseId == "barbell_bench_press" })

        override fun observeFilterOptions(): Flow<ExerciseFilterOptions> = flowOf(ExerciseFilterOptions())
        override suspend fun toggleFavorite(exerciseId: String) = Unit
        override suspend fun updateUserNotes(exerciseId: String, notes: String) = Unit

        override suspend fun createCustomExercise(draft: CustomExerciseDraft): Result<String> {
            createdDraft = draft
            return Result.success("custom_new_1")
        }

        override suspend fun updateCustomExercise(exerciseId: String, draft: CustomExerciseDraft): Result<Unit> {
            updatedDraft = draft
            return Result.success(Unit)
        }

        override suspend fun duplicateExerciseAsCustom(sourceExerciseId: String, customName: String?): Result<String> =
            Result.success("custom_dup_1")

        override suspend fun archiveCustomExercise(exerciseId: String): Result<Unit> = Result.success(Unit)
        override suspend fun restoreCustomExercise(exerciseId: String): Result<Unit> = Result.success(Unit)

        override suspend fun saveBuiltInOverride(exerciseId: String, override: UserExerciseOverride): Result<Unit> {
            savedOverride = override
            return Result.success(Unit)
        }

        override suspend fun clearBuiltInOverride(exerciseId: String): Result<Unit> {
            clearedOverride = true
            return Result.success(Unit)
        }

        override suspend fun saveCustomMappings(exerciseId: String, mappings: List<CustomMuscleMappingDraft>): Result<Unit> {
            savedCustomMappings = mappings
            return Result.success(Unit)
        }

        override suspend fun clearCustomMappings(exerciseId: String): Result<Unit> {
            clearedCustomMappings = true
            return Result.success(Unit)
        }

        override suspend fun setExerciseTags(exerciseId: String, tags: List<String>): Result<Unit> {
            savedTags = tags
            return Result.success(Unit)
        }
    }
}
