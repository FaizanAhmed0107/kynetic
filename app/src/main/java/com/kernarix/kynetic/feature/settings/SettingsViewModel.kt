package com.kernarix.kynetic.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import com.kernarix.kynetic.core.domain.BackupRepository
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.LocalAppStateRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.BackupImportReport
import com.kernarix.kynetic.core.model.BackupPreview
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ImportMode
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.time.LocalDate
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val catalogueStatus: CatalogueStatus? = null,
    val lastBackupDateIso: String? = null,
    val isBusy: Boolean = false,
    val showPasteJsonDialog: Boolean = false,
    val pasteJsonInput: String = "",
    val importPreview: BackupPreview? = null,
    val pendingImportRawJson: String? = null,
    val selectedImportMode: ImportMode = ImportMode.MERGE,
    val confirmReplaceDialogVisible: Boolean = false,
    val hasRecoverySnapshot: Boolean = false,
    val confirmResetDataVisible: Boolean = false,
    val showLicencesDialog: Boolean = false,
    val showOfflineGuideDialog: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val localAppStateRepository: LocalAppStateRepository,
    private val backupRepository: BackupRepository,
    private val catalogueStatusRepository: CatalogueStatusRepository,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val interactionState = MutableStateFlow(SettingsInteractionState())

    val preferences: StateFlow<UserPreferences> = userPreferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val uiState: StateFlow<SettingsUiState> = combine(
        userPreferencesRepository.preferences,
        catalogueStatusRepository.observeCatalogueStatus(),
        localAppStateRepository.state,
        interactionState
    ) { prefs, status, localState, local ->
        SettingsUiState(
            preferences = prefs,
            catalogueStatus = status,
            lastBackupDateIso = localState.lastBackupEpochMillis?.let { ts ->
                timeProvider.localDateIso(ts)
            },
            isBusy = local.isBusy,
            showPasteJsonDialog = local.showPasteJsonDialog,
            pasteJsonInput = local.pasteJsonInput,
            importPreview = local.importPreview,
            pendingImportRawJson = local.pendingImportRawJson,
            selectedImportMode = local.selectedImportMode,
            confirmReplaceDialogVisible = local.confirmReplaceDialogVisible,
            hasRecoverySnapshot = local.hasRecoverySnapshot,
            confirmResetDataVisible = local.confirmResetDataVisible,
            showLicencesDialog = local.showLicencesDialog,
            showOfflineGuideDialog = local.showOfflineGuideDialog,
            statusMessage = local.statusMessage,
            errorMessage = local.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        refreshRecoveryAvailability()
    }

    fun suggestedBackupFileName(): String =
        "kynetic-backup-${LocalDate.now()}.${BackupFormatSpec.FILE_EXTENSION}"

    fun onWeightUnitSelected(unit: WeightUnit) {
        viewModelScope.launch {
            userPreferencesRepository.setWeightUnit(unit)
        }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun onIncludeWarmupsChanged(include: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setIncludeWarmupsInExposure(include)
        }
    }

    fun onHeatmapScaleModeSelected(mode: HeatmapScaleMode) {
        viewModelScope.launch {
            userPreferencesRepository.setHeatmapScaleMode(mode)
        }
    }

    fun onSaveBodyweightKg(bodyweightKg: Double?) {
        viewModelScope.launch {
            userPreferencesRepository.setUserBodyweightKg(bodyweightKg)
        }
    }

    fun exportToOutputStream(
        displayFileName: String?,
        openOutputStream: () -> OutputStream?
    ) {
        viewModelScope.launch {
            interactionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = backupRepository.exportBackupJson()
            result.fold(
                onSuccess = { jsonText ->
                    val writeResult = runCatching {
                        val stream = checkNotNull(openOutputStream()) {
                            "Could not open output stream for selected file."
                        }
                        stream.use { output ->
                            output.write(jsonText.toByteArray(Charsets.UTF_8))
                            output.flush()
                        }
                    }
                    writeResult.fold(
                        onSuccess = {
                            localAppStateRepository.recordBackupExported(timeProvider.nowEpochMillis())
                            val label = displayFileName?.takeIf { it.isNotBlank() } ?: suggestedBackupFileName()
                            interactionState.update {
                                it.copy(
                                    isBusy = false,
                                    statusMessage = "Exported backup to $label (${jsonText.toByteArray(Charsets.UTF_8).size} bytes).",
                                    errorMessage = null
                                )
                            }
                        },
                        onFailure = { throwable ->
                            interactionState.update {
                                it.copy(
                                    isBusy = false,
                                    errorMessage = throwable.message ?: "Failed writing backup file."
                                )
                            }
                        }
                    )
                },
                onFailure = { throwable ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = throwable.message ?: "Failed preparing backup payload."
                        )
                    }
                }
            )
        }
    }

    fun onCopyBackupJson(onCopyText: (String) -> Unit) {
        viewModelScope.launch {
            interactionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            backupRepository.exportBackupJson().fold(
                onSuccess = { jsonText ->
                    onCopyText(jsonText)
                    localAppStateRepository.recordBackupExported(timeProvider.nowEpochMillis())
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Backup JSON copied to clipboard.",
                            errorMessage = null
                        )
                    }
                },
                onFailure = { throwable ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = throwable.message ?: "Failed copying backup JSON."
                        )
                    }
                }
            )
        }
    }

    fun onOpenPasteJsonDialog() {
        interactionState.update {
            it.copy(
                showPasteJsonDialog = true,
                pasteJsonInput = "",
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun onPasteJsonChange(text: String) {
        interactionState.update { it.copy(pasteJsonInput = text) }
    }

    fun onDismissPasteJsonDialog() {
        interactionState.update { it.copy(showPasteJsonDialog = false) }
    }

    fun onAnalyzePastedJson() {
        val raw = interactionState.value.pasteJsonInput
        interactionState.update { it.copy(showPasteJsonDialog = false) }
        onImportJsonLoaded(raw)
    }

    fun onImportJsonLoaded(rawJson: String) {
        viewModelScope.launch {
            interactionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val preview = backupRepository.previewImport(rawJson)
            interactionState.update {
                it.copy(
                    isBusy = false,
                    importPreview = preview,
                    pendingImportRawJson = rawJson,
                    confirmReplaceDialogVisible = false
                )
            }
        }
    }

    fun onImportReadFailure(message: String) {
        interactionState.update {
            it.copy(isBusy = false, errorMessage = message)
        }
    }

    fun onImportModeSelected(mode: ImportMode) {
        interactionState.update { it.copy(selectedImportMode = mode) }
    }

    fun onDismissImportPreview() {
        interactionState.update {
            it.copy(
                importPreview = null,
                pendingImportRawJson = null,
                confirmReplaceDialogVisible = false
            )
        }
    }

    fun onConfirmImportClick() {
        val current = interactionState.value
        val preview = current.importPreview ?: return
        if (!preview.isValid || current.pendingImportRawJson == null) return

        if (current.selectedImportMode == ImportMode.REPLACE_USER_DATA) {
            interactionState.update { it.copy(confirmReplaceDialogVisible = true) }
        } else {
            executeImport(current.pendingImportRawJson, ImportMode.MERGE)
        }
    }

    fun onConfirmReplaceAndImport() {
        val raw = interactionState.value.pendingImportRawJson ?: return
        interactionState.update { it.copy(confirmReplaceDialogVisible = false) }
        executeImport(raw, ImportMode.REPLACE_USER_DATA)
    }

    fun onDismissReplaceConfirm() {
        interactionState.update { it.copy(confirmReplaceDialogVisible = false) }
    }

    fun onRestoreRecoverySnapshot() {
        viewModelScope.launch {
            interactionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = backupRepository.restoreRecoverySnapshot()
            val hasRecovery = backupRepository.hasRecoverySnapshot()
            result.fold(
                onSuccess = { report ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            hasRecoverySnapshot = hasRecovery,
                            statusMessage = "Restored pre-restore snapshot (${report.importedSessions} sessions, ${report.importedCustomExercises} custom exercises)."
                        )
                    }
                },
                onFailure = { throwable ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            hasRecoverySnapshot = hasRecovery,
                            errorMessage = throwable.message ?: "Unable to restore recovery snapshot."
                        )
                    }
                }
            )
        }
    }

    fun onRequestResetUserData() {
        interactionState.update { it.copy(confirmResetDataVisible = true) }
    }

    fun onDismissResetUserData() {
        interactionState.update { it.copy(confirmResetDataVisible = false) }
    }

    fun onConfirmResetUserData() {
        viewModelScope.launch {
            interactionState.update {
                it.copy(confirmResetDataVisible = false, isBusy = true, statusMessage = null, errorMessage = null)
            }
            backupRepository.resetUserData().fold(
                onSuccess = {
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Cleared personal workouts, custom exercises, overrides, tags, and preferences. Built-in catalogue remains intact."
                        )
                    }
                },
                onFailure = { throwable ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = throwable.message ?: "Unable to reset personal data."
                        )
                    }
                }
            )
        }
    }

    fun onOpenLicencesDialog() {
        interactionState.update { it.copy(showLicencesDialog = true) }
    }

    fun onDismissLicencesDialog() {
        interactionState.update { it.copy(showLicencesDialog = false) }
    }

    fun onOpenOfflineGuideDialog() {
        interactionState.update { it.copy(showOfflineGuideDialog = true) }
    }

    fun onDismissOfflineGuideDialog() {
        interactionState.update { it.copy(showOfflineGuideDialog = false) }
    }

    fun onShowOnboardingOnHome() {
        viewModelScope.launch {
            localAppStateRepository.setOnboardingCompleted(false)
            interactionState.update {
                it.copy(
                    showOfflineGuideDialog = false,
                    statusMessage = "First-run guide enabled on Home."
                )
            }
        }
    }

    fun onDismissFeedback() {
        interactionState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun executeImport(rawJson: String, mode: ImportMode) {
        viewModelScope.launch {
            interactionState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = backupRepository.importBackup(rawJson, mode)
            val hasRecovery = backupRepository.hasRecoverySnapshot()
            result.fold(
                onSuccess = { report ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            importPreview = null,
                            pendingImportRawJson = null,
                            confirmReplaceDialogVisible = false,
                            hasRecoverySnapshot = hasRecovery,
                            statusMessage = formatImportReport(report)
                        )
                    }
                },
                onFailure = { throwable ->
                    interactionState.update {
                        it.copy(
                            isBusy = false,
                            hasRecoverySnapshot = hasRecovery,
                            errorMessage = throwable.message ?: "Backup restore failed; existing data was left unchanged."
                        )
                    }
                }
            )
        }
    }

    private fun refreshRecoveryAvailability() {
        viewModelScope.launch {
            val hasRecovery = backupRepository.hasRecoverySnapshot()
            interactionState.update { it.copy(hasRecoverySnapshot = hasRecovery) }
        }
    }

    private fun formatImportReport(report: BackupImportReport): String {
        val modeLabel = if (report.mode == ImportMode.MERGE) "Merge" else "Replace"
        val recoveryNote = if (report.recoverySnapshotCreated) " Pre-restore snapshot saved." else ""
        return "Restore complete ($modeLabel): ${report.importedSessions} sessions (${report.skippedSessions} skipped), " +
            "${report.importedCustomExercises} custom exercises, ${report.importedOverrides} overrides, " +
            "${report.importedCustomMappings} mappings, ${report.importedUserTags} tags.$recoveryNote"
    }

    private data class SettingsInteractionState(
        val isBusy: Boolean = false,
        val showPasteJsonDialog: Boolean = false,
        val pasteJsonInput: String = "",
        val importPreview: BackupPreview? = null,
        val pendingImportRawJson: String? = null,
        val selectedImportMode: ImportMode = ImportMode.MERGE,
        val confirmReplaceDialogVisible: Boolean = false,
        val hasRecoverySnapshot: Boolean = false,
        val confirmResetDataVisible: Boolean = false,
        val showLicencesDialog: Boolean = false,
        val showOfflineGuideDialog: Boolean = false,
        val statusMessage: String? = null,
        val errorMessage: String? = null
    )
}
