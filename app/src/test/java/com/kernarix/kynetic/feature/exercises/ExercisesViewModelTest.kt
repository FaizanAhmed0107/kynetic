package com.kernarix.kynetic.feature.exercises

import app.cash.turbine.test
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.CustomExerciseDraft
import com.kernarix.kynetic.core.model.CustomMuscleMappingDraft
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDetail
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.UserExerciseOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExercisesViewModelTest {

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
    fun filtersExercisesBySearchQueryAndFavorites() = runTest {
        val repo = FakeExerciseRepository()
        val seeder = FakeCatalogueSeeder()
        val viewModel = ExercisesViewModel(repo, seeder)

        viewModel.uiState.test {
            awaitItem() // initial
            testDispatcher.scheduler.advanceUntilIdle()
            val allLoaded = awaitItem()
            assertEquals(2, allLoaded.exercises.size)

            viewModel.onQueryChange("lat")
            testDispatcher.scheduler.advanceUntilIdle()
            val searched = awaitItem()
            assertEquals(listOf("lat_pulldown"), searched.exercises.map { it.exercise.id })

            viewModel.onClearFilters()
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem()

            viewModel.onToggleFavoritesOnly()
            testDispatcher.scheduler.advanceUntilIdle()
            val favs = awaitItem()
            assertEquals(listOf("barbell_bench_press"), favs.exercises.map { it.exercise.id })
        }
    }

    private class FakeCatalogueSeeder : CatalogueSeeder {
        override suspend fun seedIfNeeded(): Result<CatalogueStatus> =
            Result.success(CatalogueStatus("1.0.0-pilot", 2, 10, 1000L))
    }

    private class FakeExerciseRepository : ExerciseRepository {
        private val items = MutableStateFlow(
            listOf(
                ExerciseListItem(
                    exercise = Exercise(
                        id = "barbell_bench_press",
                        slug = "barbell-bench-press",
                        name = "Barbell Bench Press",
                        aliases = listOf("Flat Bench"),
                        description = "Horizontal chest press.",
                        instructions = listOf("Press up."),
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
                    primeMoverLabels = listOf("Mid Chest"),
                    secondaryContributorCount = 3,
                    equipmentNames = listOf("Barbell"),
                    movementPatternNames = listOf("Horizontal Push"),
                    isFavorite = true,
                    lastPerformedEpochMillis = null
                ),
                ExerciseListItem(
                    exercise = Exercise(
                        id = "lat_pulldown",
                        slug = "lat-pulldown",
                        name = "Lat Pulldown",
                        aliases = listOf("Wide-Grip Pulldown"),
                        description = "Vertical pull.",
                        instructions = listOf("Pull down."),
                        formMistakes = emptyList(),
                        safetyNotes = emptyList(),
                        equipmentIds = listOf("cable"),
                        movementPatternIds = listOf("vertical_pull"),
                        categoryIds = listOf("compound"),
                        difficulty = ExerciseDifficulty.BEGINNER,
                        unilateralMode = UnilateralMode.BILATERAL,
                        isBodyweight = false,
                        isTimed = false,
                        isCustom = false,
                        source = "pilot",
                        revision = 1,
                        isArchived = false
                    ),
                    primeMoverLabels = listOf("Lats"),
                    secondaryContributorCount = 2,
                    equipmentNames = listOf("Cable"),
                    movementPatternNames = listOf("Vertical Pull"),
                    isFavorite = false,
                    lastPerformedEpochMillis = null
                )
            )
        )

        override fun observeExercises(query: ExerciseSearchQuery): Flow<List<ExerciseListItem>> =
            items.map { list ->
                list.filter { item ->
                    val matchesQuery = query.query.isBlank() ||
                        item.exercise.name.contains(query.query, ignoreCase = true)
                    val matchesFav = !query.favoritesOnly || item.isFavorite
                    matchesQuery && matchesFav
                }
            }

        override fun observeExerciseDetail(exerciseId: String): Flow<ExerciseDetail?> =
            MutableStateFlow(null)

        override fun observeFilterOptions(): Flow<ExerciseFilterOptions> =
            MutableStateFlow(ExerciseFilterOptions())

        override suspend fun toggleFavorite(exerciseId: String) = Unit
        override suspend fun updateUserNotes(exerciseId: String, notes: String) = Unit
        override suspend fun createCustomExercise(draft: CustomExerciseDraft) = Result.success("custom_1")
        override suspend fun updateCustomExercise(exerciseId: String, draft: CustomExerciseDraft) = Result.success(Unit)
        override suspend fun duplicateExerciseAsCustom(sourceExerciseId: String, customName: String?) = Result.success("custom_dup")
        override suspend fun archiveCustomExercise(exerciseId: String) = Result.success(Unit)
        override suspend fun restoreCustomExercise(exerciseId: String) = Result.success(Unit)
        override suspend fun saveBuiltInOverride(exerciseId: String, override: UserExerciseOverride) = Result.success(Unit)
        override suspend fun clearBuiltInOverride(exerciseId: String) = Result.success(Unit)
        override suspend fun saveCustomMappings(exerciseId: String, mappings: List<CustomMuscleMappingDraft>) = Result.success(Unit)
        override suspend fun clearCustomMappings(exerciseId: String) = Result.success(Unit)
        override suspend fun setExerciseTags(exerciseId: String, tags: List<String>) = Result.success(Unit)
    }
}
