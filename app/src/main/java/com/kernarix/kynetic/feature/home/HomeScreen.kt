package com.kernarix.kynetic.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.MetricSummary
import com.kernarix.kynetic.core.designsystem.component.SectionHeader

@Composable
fun HomeRoute(
    onStartWorkoutClick: () -> Unit,
    onBrowseExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        onStartWorkoutClick = onStartWorkoutClick,
        onBrowseExercisesClick = onBrowseExercisesClick,
        modifier = modifier
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onStartWorkoutClick: () -> Unit,
    onBrowseExercisesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "Training readiness")

        Button(
            onClick = onStartWorkoutClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Start Workout")
        }

        SectionHeader(title = "Local environment")

        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            val exerciseCount = uiState.catalogueStatus?.exerciseCount ?: 0
            val muscleCount = uiState.catalogueStatus?.muscleCount ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricSummary(
                    label = "Weight unit",
                    value = uiState.preferences.weightUnit.name,
                    modifier = Modifier.weight(1f)
                )
                MetricSummary(
                    label = "Catalogue",
                    value = uiState.catalogueStatus?.catalogueVersion ?: "Unseeded",
                    supportingText = "$exerciseCount exercises · $muscleCount muscles",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SectionHeader(title = "Recent activity")

        EmptyState(
            title = "No workouts recorded yet",
            description = "Kynetic stores all training records and anatomy data offline on your device. Browse the seeded pilot exercise library or start logging once Phase 2 is active.",
            actionLabel = "Open Exercises",
            onActionClick = onBrowseExercisesClick
        )

        Text(
            text = "Offline-first · No account or network connection required.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
