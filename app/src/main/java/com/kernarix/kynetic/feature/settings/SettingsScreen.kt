package com.kernarix.kynetic.feature.settings

import android.content.ClipData
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kernarix.kynetic.core.common.UnitConverter
import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import com.kernarix.kynetic.core.designsystem.component.ConfirmActionDialog
import com.kernarix.kynetic.core.designsystem.component.SectionHeader
import com.kernarix.kynetic.core.designsystem.theme.KyneticNumericTextStyles
import com.kernarix.kynetic.core.designsystem.theme.KyneticTheme
import com.kernarix.kynetic.core.model.BackupPreview
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ImportMode
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupFormatSpec.MIME_TYPE)
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri)
            viewModel.exportToOutputStream(fileName) {
                context.contentResolver.openOutputStream(uri)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to open selected backup file.")
            }.fold(
                onSuccess = { raw -> viewModel.onImportJsonLoaded(raw) },
                onFailure = { err ->
                    viewModel.onImportReadFailure(err.message ?: "Unable to read selected file.")
                }
            )
        }
    }

    var pendingClipboardText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingClipboardText) {
        val text = pendingClipboardText ?: return@LaunchedEffect
        clipboard.setClipEntry(
            ClipEntry(ClipData.newPlainText("Kynetic Backup JSON", text))
        )
        pendingClipboardText = null
    }

    SettingsScreen(
        uiState = uiState,
        onWeightUnitSelected = viewModel::onWeightUnitSelected,
        onThemeModeSelected = viewModel::onThemeModeSelected,
        onIncludeWarmupsChanged = viewModel::onIncludeWarmupsChanged,
        onHeatmapScaleModeSelected = viewModel::onHeatmapScaleModeSelected,
        onSaveBodyweightKg = viewModel::onSaveBodyweightKg,
        onExportBackupClick = {
            exportLauncher.launch(viewModel.suggestedBackupFileName())
        },
        onCopyBackupJsonClick = {
            viewModel.onCopyBackupJson { json -> pendingClipboardText = json }
        },
        onImportBackupFileClick = {
            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
        onOpenPasteJsonDialog = viewModel::onOpenPasteJsonDialog,
        onPasteJsonChange = viewModel::onPasteJsonChange,
        onAnalyzePastedJson = viewModel::onAnalyzePastedJson,
        onDismissPasteJsonDialog = viewModel::onDismissPasteJsonDialog,
        onImportModeSelected = viewModel::onImportModeSelected,
        onConfirmImportClick = viewModel::onConfirmImportClick,
        onDismissImportPreview = viewModel::onDismissImportPreview,
        onConfirmReplaceAndImport = viewModel::onConfirmReplaceAndImport,
        onDismissReplaceConfirm = viewModel::onDismissReplaceConfirm,
        onRestoreRecoverySnapshot = viewModel::onRestoreRecoverySnapshot,
        onRequestResetUserData = viewModel::onRequestResetUserData,
        onConfirmResetUserData = viewModel::onConfirmResetUserData,
        onDismissResetUserData = viewModel::onDismissResetUserData,
        onOpenLicencesDialog = viewModel::onOpenLicencesDialog,
        onDismissLicencesDialog = viewModel::onDismissLicencesDialog,
        onOpenOfflineGuideDialog = viewModel::onOpenOfflineGuideDialog,
        onDismissOfflineGuideDialog = viewModel::onDismissOfflineGuideDialog,
        onShowOnboardingOnHome = viewModel::onShowOnboardingOnHome,
        onDismissFeedback = viewModel::onDismissFeedback,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onWeightUnitSelected: (WeightUnit) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onIncludeWarmupsChanged: (Boolean) -> Unit,
    onHeatmapScaleModeSelected: (HeatmapScaleMode) -> Unit,
    onSaveBodyweightKg: (Double?) -> Unit,
    onExportBackupClick: () -> Unit,
    onCopyBackupJsonClick: () -> Unit,
    onImportBackupFileClick: () -> Unit,
    onOpenPasteJsonDialog: () -> Unit,
    onPasteJsonChange: (String) -> Unit,
    onAnalyzePastedJson: () -> Unit,
    onDismissPasteJsonDialog: () -> Unit,
    onImportModeSelected: (ImportMode) -> Unit,
    onConfirmImportClick: () -> Unit,
    onDismissImportPreview: () -> Unit,
    onConfirmReplaceAndImport: () -> Unit,
    onDismissReplaceConfirm: () -> Unit,
    onRestoreRecoverySnapshot: () -> Unit,
    onRequestResetUserData: () -> Unit,
    onConfirmResetUserData: () -> Unit,
    onDismissResetUserData: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLicencesDialog: () -> Unit = {},
    onDismissLicencesDialog: () -> Unit = {},
    onOpenOfflineGuideDialog: () -> Unit = {},
    onDismissOfflineGuideDialog: () -> Unit = {},
    onShowOnboardingOnHome: () -> Unit = {}
) {
    val preferences: UserPreferences = uiState.preferences
    var bodyweightInput by remember(preferences.userBodyweightKg, preferences.weightUnit) {
        mutableStateOf(
            preferences.userBodyweightKg?.let { kg ->
                val display = if (preferences.weightUnit == WeightUnit.KG) kg else UnitConverter.kgToLb(kg)
                val rounded = UnitConverter.roundToIncrement(display, 0.1)
                if (rounded % 1.0 == 0.0) rounded.toInt().toString() else "%.1f".format(rounded)
            }.orEmpty()
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        uiState.statusMessage?.let { status ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismissFeedback,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("OK")
                    }
                }
            }
        }

        uiState.errorMessage?.let { error ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismissFeedback,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }

        SectionHeader(title = "Units")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeightUnit.entries.forEach { unit ->
                FilterChip(
                    selected = preferences.weightUnit == unit,
                    onClick = { onWeightUnitSelected(unit) },
                    label = { Text(text = unit.name) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val unitLabel = preferences.weightUnit.name.lowercase()
            OutlinedTextField(
                value = bodyweightInput,
                onValueChange = { bodyweightInput = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Optional bodyweight ($unitLabel)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            OutlinedButton(
                onClick = {
                    val parsed = bodyweightInput.trim().toDoubleOrNull()
                    val kg = parsed?.takeIf { it > 0.0 }?.let { value ->
                        if (preferences.weightUnit == WeightUnit.KG) value else UnitConverter.lbToKg(value)
                    }
                    onSaveBodyweightKg(kg)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save")
            }
        }

        SectionHeader(title = "Theme")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = preferences.themeMode == mode,
                    onClick = { onThemeModeSelected(mode) },
                    label = { Text(text = mode.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    modifier = Modifier.heightIn(min = 48.dp)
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
                label = { Text("Relative to period") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = preferences.heatmapScaleMode == HeatmapScaleMode.CONSISTENT_THRESHOLD,
                onClick = { onHeatmapScaleModeSelected(HeatmapScaleMode.CONSISTENT_THRESHOLD) },
                label = { Text("Consistent scale") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }

        SectionHeader(title = "Backup & restore (.kynetic.json)")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pretty-printed UTF-8 JSON backup including workouts, drop-set segments, preferences, custom exercises, overrides, custom mappings, favorites, and tags.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                Text(
                    text = if (uiState.lastBackupDateIso != null) {
                        "Last local export: ${uiState.lastBackupDateIso}"
                    } else {
                        "No backup exported on this device yet."
                    },
                    style = KyneticNumericTextStyles.metricSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = onExportBackupClick,
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Export full backup (.kynetic.json)")
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyBackupJsonClick,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Copy raw JSON")
                    }
                    OutlinedButton(
                        onClick = onImportBackupFileClick,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Import backup file")
                    }
                    OutlinedButton(
                        onClick = onOpenPasteJsonDialog,
                        enabled = !uiState.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Paste JSON")
                    }
                }

                if (uiState.hasRecoverySnapshot) {
                    HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)
                    OutlinedButton(
                        onClick = onRestoreRecoverySnapshot,
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Restore pre-restore snapshot")
                    }
                }
            }
        }

        SectionHeader(title = "About, privacy & licences")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val appContext = LocalContext.current
                val appVersionName = remember(appContext) {
                    runCatching {
                        appContext.packageManager
                            .getPackageInfo(appContext.packageName, 0)
                            .versionName
                    }.getOrNull().orEmpty().ifBlank { "1.0.1" }
                }
                Text(
                    text = "Kynetic v$appVersionName · Backup schema v${BackupFormatSpec.CURRENT_SCHEMA_VERSION} (${BackupFormatSpec.FORMAT_IDENTIFIER})",
                    style = KyneticNumericTextStyles.metricSmall
                )
                uiState.catalogueStatus?.let { status ->
                    Text(
                        text = "Built-in catalogue v${status.catalogueVersion} · ${status.exerciseCount} exercises · ${status.muscleCount} muscles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
                Text(
                    text = "Privacy & offline guarantee: Kynetic declares zero INTERNET permission and sends no analytics, telemetry, or cloud backups. All data stays locally in Room & DataStore until you export a .kynetic.json file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenOfflineGuideDialog,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Offline & exposure guide")
                    }
                    OutlinedButton(
                        onClick = onOpenLicencesDialog,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Open-source & 3D licences")
                    }
                }
                HorizontalDivider(color = KyneticTheme.extended.hairlineBorder)
                OutlinedButton(
                    onClick = onRequestResetUserData,
                    enabled = !uiState.isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Reset personal data")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (uiState.showOfflineGuideDialog) {
        OfflineExposureGuideDialog(
            onShowOnHome = onShowOnboardingOnHome,
            onDismiss = onDismissOfflineGuideDialog
        )
    }

    if (uiState.showLicencesDialog) {
        LicencesAndProvenanceDialog(
            onDismiss = onDismissLicencesDialog
        )
    }

    if (uiState.showPasteJsonDialog) {
        AlertDialog(
            onDismissRequest = onDismissPasteJsonDialog,
            title = { Text("Paste Kynetic backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste the full .kynetic.json payload below to stage and validate before restoring.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText
                    )
                    OutlinedTextField(
                        value = uiState.pasteJsonInput,
                        onValueChange = onPasteJsonChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 260.dp),
                        placeholder = { Text("{ \"format\": \"kynetic-backup\", ... }") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onAnalyzePastedJson,
                    enabled = uiState.pasteJsonInput.isNotBlank()
                ) {
                    Text("Validate & preview")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPasteJsonDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    uiState.importPreview?.let { preview ->
        BackupPreviewDialog(
            preview = preview,
            selectedMode = uiState.selectedImportMode,
            onModeSelected = onImportModeSelected,
            onConfirm = onConfirmImportClick,
            onDismiss = onDismissImportPreview
        )
    }

    if (uiState.confirmReplaceDialogVisible) {
        ConfirmActionDialog(
            title = "Replace all user data?",
            message = "This will replace your current workouts, custom exercises, overrides, custom mappings, tags, and preferences with the backup contents. An automatic recovery snapshot is saved first, and the built-in catalogue stays intact.",
            confirmLabel = "Replace User Data",
            onConfirm = onConfirmReplaceAndImport,
            onDismiss = onDismissReplaceConfirm
        )
    }

    if (uiState.confirmResetDataVisible) {
        ConfirmActionDialog(
            title = "Reset all personal data?",
            message = "This permanently deletes local workout sessions, custom exercises, overrides, custom mappings, favorites, tags, and resets preferences. Export a backup first if you want to keep your records.",
            confirmLabel = "Reset Data",
            onConfirm = onConfirmResetUserData,
            onDismiss = onDismissResetUserData
        )
    }
}

@Composable
private fun OfflineExposureGuideDialog(
    onShowOnHome: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Offline storage & exposure guide") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1. Local-only device storage",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Every workout, set, drop-set segment, and custom exercise lives on this device. No account or internet permission is used, so uninstalling without an exported backup removes local records.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                Text(
                    text = "2. Portable .kynetic.json backups",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Use Export full backup or Copy raw JSON before switching phones or resetting data, and stage any backup with Import preview before applying Merge or Replace.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                Text(
                    text = "3. Estimated training exposure",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Muscle heatmaps reflect categorical exercise contribution tiers (Prime Mover through Stabilizer) aggregated across logged sets. They do not measure EMG activation or hypertrophy, and deep muscles without surface meshes are disclosed explicitly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(onClick = onShowOnHome) {
                Text("Show card on Home")
            }
        }
    )
}

@Composable
private fun LicencesAndProvenanceDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open-source & 3D asset notices") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Anatomy & 3D Asset Provenance",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Kynetic bundles an offline segmented 3D human muscular model (models/human_muscular_system.glb) mapped to all 80 bilateral manifest nodes alongside a synchronized 2D Canvas map and procedural 3D fallback. Muscular meshes are derived from Z-Anatomy (Gauthier Kervyn & contributors) and BodyParts3D (DBCLS) under CC BY-SA 4.0 (reoriented, grouped, plane-split into upper/lower lats and abs, and decimated for mobile rendering); the sculpted head context bust is derived from the Lee Perry-Smith head scan under CC BY 3.0.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                Text(
                    text = "Exercise Catalogue Provenance",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Built-in exercise-to-muscle mappings include confidence tiers, rationales, and reference provenance entries (NSCA Essentials of Strength Training & Conditioning; ACSM Resistance Training Guidelines).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
                Text(
                    text = "Open-Source Libraries (Apache License 2.0)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "• Kotlin Standard Library & kotlinx.serialization\n" +
                        "• AndroidX Core, Lifecycle, Activity Compose & Navigation Compose\n" +
                        "• Jetpack Compose & Material 3\n" +
                        "• AndroidX Room & DataStore Preferences\n" +
                        "• Dagger / Hilt Dependency Injection\n" +
                        "• SceneView & Google Filament",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KyneticTheme.extended.secondaryText
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun BackupPreviewDialog(
    preview: BackupPreview,
    selectedMode: ImportMode,
    onModeSelected: (ImportMode) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (preview.isValid) "Backup import preview" else "Invalid backup file"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!preview.isValid) {
                    Text(
                        text = "Validation failed. Live data has not been modified:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    preview.errors.forEach { err ->
                        Text(
                            text = "• $err",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Text(
                        text = "Format ${preview.format} v${preview.schemaVersion} · App ${preview.appVersion} · Catalogue ${preview.catalogueVersion}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KyneticTheme.extended.secondaryText
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = KyneticTheme.extended.elevatedSurface,
                        border = BorderStroke(1.dp, KyneticTheme.extended.hairlineBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PreviewCountRow("Workouts", preview.sessionCount)
                            PreviewCountRow("Exercise entries", preview.entryCount)
                            PreviewCountRow("Performed sets", preview.setCount)
                            PreviewCountRow("Set segments", preview.segmentCount)
                            PreviewCountRow("Custom exercises", preview.customExerciseCount)
                            PreviewCountRow("Built-in overrides", preview.overrideCount)
                            PreviewCountRow("Custom mappings", preview.customMappingCount)
                            PreviewCountRow("Favorites", preview.favoriteCount)
                            PreviewCountRow("User tags", preview.userTagCount)
                        }
                    }

                    if (preview.warnings.isNotEmpty()) {
                        Text(
                            text = "Warnings (${preview.warnings.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        preview.warnings.forEach { warning ->
                            Text(
                                text = "• $warning",
                                style = MaterialTheme.typography.bodySmall,
                                color = KyneticTheme.extended.secondaryText
                            )
                        }
                    }

                    Text(
                        text = "Conflict policy",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedMode == ImportMode.MERGE,
                            onClick = { onModeSelected(ImportMode.MERGE) },
                            label = { Text("Merge") }
                        )
                        FilterChip(
                            selected = selectedMode == ImportMode.REPLACE_USER_DATA,
                            onClick = { onModeSelected(ImportMode.REPLACE_USER_DATA) },
                            label = { Text("Replace User Data") }
                        )
                    }
                    Text(
                        text = if (selectedMode == ImportMode.MERGE) {
                            "Merge keeps existing sessions, custom exercises, and current preferences while adding missing records by ID."
                        } else {
                            "Replace clears personal workouts, custom exercises, overrides, mappings, and tags (keeping the built-in catalogue) and restores backup preferences."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = KyneticTheme.extended.secondaryText
                    )
                }
            }
        },
        confirmButton = {
            if (preview.isValid) {
                Button(onClick = onConfirm) {
                    Text(if (selectedMode == ImportMode.MERGE) "Merge Backup" else "Continue")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (preview.isValid) "Cancel" else "Close")
            }
        }
    )
}

@Composable
private fun PreviewCountRow(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = count.toString(),
            style = KyneticNumericTextStyles.metricSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
    }.getOrNull() ?: uri.lastPathSegment
}
