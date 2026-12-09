package com.kernarix.kynetic.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.domain.CatalogueSeeder
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val catalogueStatus: CatalogueStatus? = null,
    val preferences: UserPreferences = UserPreferences()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    catalogueStatusRepository: CatalogueStatusRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val catalogueSeeder: CatalogueSeeder
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        catalogueStatusRepository.observeCatalogueStatus(),
        userPreferencesRepository.preferences
    ) { status, prefs ->
        HomeUiState(
            isLoading = false,
            catalogueStatus = status,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            catalogueSeeder.seedIfNeeded()
        }
    }
}
