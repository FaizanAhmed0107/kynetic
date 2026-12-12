package com.kernarix.kynetic.feature.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.ExerciseRepository
import com.kernarix.kynetic.core.model.ExerciseFilterOptions
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseSearchQuery
import com.kernarix.kynetic.core.model.ExerciseSortOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExercisesUiState(
    val isLoading: Boolean = true,
    val query: ExerciseSearchQuery = ExerciseSearchQuery(),
    val exercises: List<ExerciseListItem> = emptyList(),
    val filterOptions: ExerciseFilterOptions = ExerciseFilterOptions(),
    val errorMessage: String? = null
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            query.muscleGroupId,
            query.muscleId,
            query.equipmentId,
            query.movementPatternId,
            query.categoryId,
            query.difficulty,
            query.tag
        ).size +
            (if (query.favoritesOnly) 1 else 0) +
            (if (query.customOnly) 1 else 0) +
            (if (query.includeArchivedCustom) 1 else 0)
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ExercisesViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val catalogueSeeder: CatalogueSeeder
) : ViewModel() {

    private val searchQuery = MutableStateFlow(ExerciseSearchQuery())
    private val seedError = MutableStateFlow<String?>(null)

    private val debouncedTextFlow = searchQuery
        .map { it.query }
        .distinctUntilChanged()
        .debounce { text -> if (text.isEmpty()) 0L else 120L }

    private val filterOnlyFlow = searchQuery
        .map { it.copy(query = "") }
        .distinctUntilChanged()

    private val effectiveSearchQuery = combine(debouncedTextFlow, filterOnlyFlow) { text, filters ->
        filters.copy(query = text)
    }.distinctUntilChanged()

    private val queryWithExercises = effectiveSearchQuery.flatMapLatest { query ->
        exerciseRepository.observeExercises(query).map { items ->
            query to items
        }
    }

    val uiState: StateFlow<ExercisesUiState> = combine(
        queryWithExercises,
        exerciseRepository.observeFilterOptions(),
        seedError
    ) { (query, items), options, error ->
        ExercisesUiState(
            isLoading = false,
            query = query,
            exercises = items,
            filterOptions = options,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExercisesUiState()
    )

    init {
        ensureCatalogueSeeded()
    }

    fun onRetrySeed() {
        ensureCatalogueSeeded()
    }

    private fun ensureCatalogueSeeded() {
        viewModelScope.launch {
            seedError.value = null
            catalogueSeeder.seedIfNeeded().onFailure { throwable ->
                seedError.value = throwable.message ?: "Unable to load built-in exercise catalogue."
            }
        }
    }

    fun onQueryChange(text: String) {
        searchQuery.update { it.copy(query = text) }
    }

    fun onMuscleGroupSelected(muscleGroupId: String?) {
        searchQuery.update { current ->
            val next = if (current.muscleGroupId == muscleGroupId) null else muscleGroupId
            current.copy(muscleGroupId = next)
        }
    }

    fun onEquipmentSelected(equipmentId: String?) {
        searchQuery.update { current ->
            val next = if (current.equipmentId == equipmentId) null else equipmentId
            current.copy(equipmentId = next)
        }
    }

    fun onMovementPatternSelected(patternId: String?) {
        searchQuery.update { current ->
            val next = if (current.movementPatternId == patternId) null else patternId
            current.copy(movementPatternId = next)
        }
    }

    fun onTagSelected(tag: String?) {
        searchQuery.update { current ->
            val next = if (current.tag == tag) null else tag
            current.copy(tag = next)
        }
    }

    fun onToggleFavoritesOnly() {
        searchQuery.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun onToggleCustomOnly() {
        searchQuery.update { it.copy(customOnly = !it.customOnly) }
    }

    fun onToggleIncludeArchived() {
        searchQuery.update { it.copy(includeArchivedCustom = !it.includeArchivedCustom) }
    }

    fun onSortOrderSelected(sortOrder: ExerciseSortOrder) {
        searchQuery.update { it.copy(sortOrder = sortOrder) }
    }

    fun onClearFilters() {
        searchQuery.update {
            ExerciseSearchQuery(sortOrder = it.sortOrder)
        }
    }

    fun onToggleFavorite(exerciseId: String) {
        viewModelScope.launch {
            exerciseRepository.toggleFavorite(exerciseId)
        }
    }
}
