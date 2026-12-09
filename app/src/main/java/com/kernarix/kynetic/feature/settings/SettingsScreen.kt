package com.kernarix.kynetic.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    SettingsScreen(
        preferences = preferences,
        onWeightUnitSelected = viewModel::onWeightUnitSelected,
        onThemeModeSelected = viewModel::onThemeModeSelected,
        onIncludeWarmupsChanged = viewModel::onIncludeWarmupsChanged,
        onHeatmapScaleModeSelected = viewModel::onHeatmapScaleModeSelected,
        modifier = modifier
    )
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onWeightUnitSelected: (WeightUnit) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onIncludeWarmupsChanged: (Boolean) -> Unit,
    onHeatmapScaleModeSelected: (HeatmapScaleMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(title = "Units")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeightUnit.entries.forEach { unit ->
                FilterChip(
                    selected = preferences.weightUnit == unit,
                    onClick = { onWeightUnitSelected(unit) },
                    label = { Text(text = unit.name) }
                )
            }
        }

        SectionHeader(title = "Theme")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = preferences.themeMode == mode,
                    onClick = { onThemeModeSelected(mode) },
                    label = { Text(text = mode.name.lowercase().replaceFirstChar(Char::uppercase)) }
                )
            }
        }

        SectionHeader(title = "Exposure preferences")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Include warm-up sets",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Excluded by default; when enabled, warm-ups contribute at reduced weight.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.includeWarmupsInExposure,
                onCheckedChange = onIncludeWarmupsChanged
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = preferences.heatmapScaleMode == HeatmapScaleMode.RELATIVE_TO_PERIOD,
                onClick = { onHeatmapScaleModeSelected(HeatmapScaleMode.RELATIVE_TO_PERIOD) },
                label = { Text("Relative to period") }
            )
            FilterChip(
                selected = preferences.heatmapScaleMode == HeatmapScaleMode.CONSISTENT_THRESHOLD,
                onClick = { onHeatmapScaleModeSelected(HeatmapScaleMode.CONSISTENT_THRESHOLD) },
                label = { Text("Consistent scale") }
            )
        }

        SectionHeader(title = "Backup & data")
        Text(
            text = "Full JSON backup export/import (.kynetic.json) and custom exercise management will be enabled in Phase 5.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
