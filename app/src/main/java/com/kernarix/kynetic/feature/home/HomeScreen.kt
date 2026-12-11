package com.kernarix.kynetic.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.KyneticTagChip
import com.kernarix.kynetic.core.designsystem.component.MetricSummary
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.domain.WeightDisplayConverter
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSessionSummary

@Composable
fun HomeRoute(
    onStartWorkoutClick: () -> Unit,
    onBrowseExercisesClick: () -> Unit,
    onOpenWorkoutClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        onStartWorkoutClick = onStartWorkoutClick,
        onBrowseExercisesClick = onBrowseExercisesClick,
        onOpenWorkoutClick = onOpenWorkoutClick,
        modifier = modifier
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onStartWorkoutClick: () -> Unit,
    onBrowseExercisesClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenWorkoutClick: (String) -> Unit = {}
) {
    val weightUnit = uiState.preferences.weightUnit
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(
            title = "Training readiness",
            trailing = if (uiState.todayLocalDateIso.isNotEmpty()) {
                {
                    Text(
                        text = uiState.todayLocalDateIso,
                        style = KyneticNumericTextStyles.metricSmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
            } else {
                null
            }
        )

        val activeSummary = uiState.activeSessionSummary
        if (activeSummary != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            KyneticTagChip(label = "ACTIVE SESSION", emphasized = true)
                            Text(
                                text = activeSummary.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${activeSummary.exerciseCount} exercises · ${activeSummary.completedSetCount} sets completed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                    }
                    Button(
                        onClick = onStartWorkoutClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(text = "Resume Workout")
                    }
                }
            }
        } else {
            Button(
                onClick = onStartWorkoutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(text = "Start Workout")
            }
        }

        SectionHeader(title = "7-day consistency & local setup")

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
                    label = "Days trained (7d)",
                    value = "${uiState.weeklyTrainingDays}/7",
                    supportingText = "${uiState.weeklyCompletedSets} sets logged",
                    modifier = Modifier.weight(1f)
                )
                MetricSummary(
                    label = "Catalogue (${uiState.preferences.weightUnit.name})",
                    value = uiState.catalogueStatus?.catalogueVersion ?: "Unseeded",
                    supportingText = "$exerciseCount exercises · $muscleCount muscles",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SectionHeader(title = "Recent workouts")

        if (uiState.recentSessions.isEmpty()) {
            EmptyState(
                title = "No completed workouts yet",
                description = "All training records stay offline on your device. Start a workout or explore the built-in exercise catalogue.",
                actionLabel = "Open Exercises",
                onActionClick = onBrowseExercisesClick
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.recentSessions.forEach { session ->
                    RecentWorkoutCard(
                        session = session,
                        weightUnit = weightUnit,
                        onClick = { onOpenWorkoutClick(session.id) }
                    )
                }
            }
        }

        Text(
            text = "Offline-first · No account or network connection required.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecentWorkoutCard(
    session: WorkoutSessionSummary,
    weightUnit: WeightUnit,
    onClick: () -> Unit
) {
    val volumeFormatted = WeightDisplayConverter.formatWeight(session.externalVolumeKg, weightUnit)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = session.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${session.localDateIso} · ${session.exerciseCount} exercises · ${session.completedSetCount} sets",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$volumeFormatted ${weightUnit.name.lowercase()}",
                    style = KyneticNumericTextStyles.metricMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap to edit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
