package com.kernarix.kynetic.feature.placeholders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kernarix.kynetic.core.designsystem.component.EmptyState
import com.kernarix.kynetic.core.designsystem.component.HeatmapLegend
import com.kernarix.kynetic.core.designsystem.component.SectionHeader

@Composable
fun WorkoutScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "Active workout")
        EmptyState(
            title = "Workout logging ready for Phase 2",
            description = "Inline set entry, multi-segment drop sets, previous-session suggestions, and active-session autosave will be wired here."
        )
    }
}

@Composable
fun ExercisesScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "Offline exercise library")
        EmptyState(
            title = "Pilot catalogue queued for Phase 1",
            description = "Searchable exercises, aliases, equipment filters, and prime-mover/synergist/stabilizer mappings will populate from versioned local JSON assets."
        )
    }
}

@Composable
fun MusclesScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "3D muscle exposure map")
        HeatmapLegend(scaleLabel = "Relative to period")
        EmptyState(
            title = "3D viewer & 2D fallback queued for Phase 4",
            description = "SceneView/Filament anatomy rendering, camera presets, muscle selection, and estimated exposure breakdowns will appear here."
        )
    }
}

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "Workout history & analytics")
        EmptyState(
            title = "History & date filters queued for Phase 3",
            description = "Day, week, month, and custom date-range session lists, volume load, and exercise trends will appear here."
        )
    }
}
