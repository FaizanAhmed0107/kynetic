package com.kernarix.kynetic.feature.settings

import app.cash.turbine.test
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.domain.BackupRepository
import com.kernarix.kynetic.core.domain.CatalogueStatusRepository
import com.kernarix.kynetic.core.domain.LocalAppStateRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.BackupImportReport
import com.kernarix.kynetic.core.model.BackupPreview
import com.kernarix.kynetic.core.model.CatalogueStatus
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ImportMode
import com.kernarix.kynetic.core.model.LocalAppState
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun exportShowsSuccessAndRecordsTimestampOnlyAfterStreamFlushAndClose() = runTest {
        val backupRepo = FakeBackupRepository(exportPayload = "{\"format\":\"kynetic-backup\"}")
        val localStateRepo = FakeLocalAppStateRepository()
        val viewModel = SettingsViewModel(
            userPreferencesRepository = FakeUserPreferencesRepository(),
            localAppStateRepository = localStateRepo,
            backupRepository = backupRepo,
            catalogueStatusRepository = FakeCatalogueStatusRepository(),
            timeProvider = FakeTimeProvider()
        )

        val stream = TrackingByteArrayOutputStream()
        viewModel.uiState.test {
            awaitItem()
            viewModel.exportToOutputStream("my-backup.kynetic.json") { stream }
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertTrue(stream.flushed)
            assertTrue(stream.closed)
            assertEquals("{\"format\":\"kynetic-backup\"}", stream.toString(Charsets.UTF_8.name()))
            assertTrue(state.statusMessage?.contains("my-backup.kynetic.json") == true)
            assertEquals("2026-12-11", state.lastBackupDateIso)
            assertNull(state.errorMessage)
        }
    }

    @Test
    fun exportFailureOnWriteEmitsErrorAndDoesNotRecordBackupTimestamp() = runTest {
        val backupRepo = FakeBackupRepository(exportPayload = "{\"format\":\"kynetic-backup\"}")
        val localStateRepo = FakeLocalAppStateRepository()
        val viewModel = SettingsViewModel(
            userPreferencesRepository = FakeUserPreferencesRepository(),
            localAppStateRepository = localStateRepo,
            backupRepository = backupRepo,
            catalogueStatusRepository = FakeCatalogueStatusRepository(),
            timeProvider = FakeTimeProvider()
        )

        val failingStream = object : OutputStream() {
            override fun write(b: Int) {
                throw IOException("Disk full")
            }
        }

        viewModel.uiState.test {
            awaitItem()
            viewModel.exportToOutputStream("bad.kynetic.json") { failingStream }
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertNull(state.statusMessage)
            assertNull(state.lastBackupDateIso)
            assertTrue(state.errorMessage?.contains("Disk full") == true)
        }
    }

    @Test
    fun stagedImportRequiresConfirmationForReplaceAndExecutesMergeDirectly() = runTest {
        val backupRepo = FakeBackupRepository()
        val viewModel = SettingsViewModel(
            userPreferencesRepository = FakeUserPreferencesRepository(),
            localAppStateRepository = FakeLocalAppStateRepository(),
            backupRepository = backupRepo,
            catalogueStatusRepository = FakeCatalogueStatusRepository(),
            timeProvider = FakeTimeProvider()
        )

        viewModel.uiState.test {
            awaitItem()
            viewModel.onImportJsonLoaded("{valid}")
            advanceUntilIdle()
            val previewed = expectMostRecentItem()
            assertNotNull(previewed.importPreview)
            assertTrue(previewed.importPreview!!.isValid)

            viewModel.onImportModeSelected(ImportMode.REPLACE_USER_DATA)
            viewModel.onConfirmImportClick()
            advanceUntilIdle()
            val awaitingConfirm = expectMostRecentItem()
            assertTrue(awaitingConfirm.confirmReplaceDialogVisible)
            assertEquals(0, backupRepo.importCalls.size)

            viewModel.onConfirmReplaceAndImport()
            advanceUntilIdle()
            val afterReplace = expectMostRecentItem()
            assertFalse(afterReplace.confirmReplaceDialogVisible)
            assertNull(afterReplace.importPreview)
            assertEquals(listOf(ImportMode.REPLACE_USER_DATA), backupRepo.importCalls)
            assertTrue(afterReplace.statusMessage?.contains("Restore complete (Replace)") == true)
        }
    }

    @Test
    fun licencesAndOfflineGuideDialogsToggleAndReplayOnboarding() = runTest {
        val localStateRepo = FakeLocalAppStateRepository(
            initial = LocalAppState(hasCompletedOnboarding = true)
        )
        val viewModel = SettingsViewModel(
            userPreferencesRepository = FakeUserPreferencesRepository(),
            localAppStateRepository = localStateRepo,
            backupRepository = FakeBackupRepository(),
            catalogueStatusRepository = FakeCatalogueStatusRepository(),
            timeProvider = FakeTimeProvider()
        )

        viewModel.uiState.test {
            awaitItem()
            viewModel.onOpenLicencesDialog()
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().showLicencesDialog)

            viewModel.onDismissLicencesDialog()
            advanceUntilIdle()
            assertFalse(expectMostRecentItem().showLicencesDialog)

            viewModel.onOpenOfflineGuideDialog()
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().showOfflineGuideDialog)

            viewModel.onShowOnboardingOnHome()
            advanceUntilIdle()
            val afterReplay = expectMostRecentItem()
            assertFalse(afterReplay.showOfflineGuideDialog)
            assertFalse(localStateRepo.currentState.hasCompletedOnboarding)
            assertTrue(afterReplay.statusMessage?.contains("First-run guide") == true)
        }
    }

    private class TrackingByteArrayOutputStream : ByteArrayOutputStream() {
        var flushed = false
        var closed = false

        override fun flush() {
            flushed = true
            super.flush()
        }

        override fun close() {
            closed = true
            super.close()
        }
    }

    private class FakeTimeProvider : TimeProvider {
        override fun nowEpochMillis(): Long = 1_797_000_000_000L
        override fun zoneId(): String = "UTC"
        override fun localDateIso(epochMillis: Long, zoneId: String): String = "2026-12-11"
    }

    private class FakeLocalAppStateRepository(
        initial: LocalAppState = LocalAppState()
    ) : LocalAppStateRepository {
        private val flow = MutableStateFlow(initial)
        val currentState: LocalAppState get() = flow.value
        override val state: Flow<LocalAppState> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            flow.value = flow.value.copy(hasCompletedOnboarding = completed)
        }
        override suspend fun recordBackupExported(epochMillis: Long) {
            flow.value = flow.value.copy(lastBackupEpochMillis = epochMillis)
        }
        override suspend fun dismissBackupReminder(epochMillis: Long) {
            flow.value = flow.value.copy(backupReminderDismissedAtEpochMillis = epochMillis)
        }
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val prefs = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = prefs
        override suspend fun setWeightUnit(unit: WeightUnit) {
            prefs.value = prefs.value.copy(weightUnit = unit)
        }
        override suspend fun setThemeMode(themeMode: ThemeMode) {
            prefs.value = prefs.value.copy(themeMode = themeMode)
        }
        override suspend fun setIncludeWarmupsInExposure(include: Boolean) {
            prefs.value = prefs.value.copy(includeWarmupsInExposure = include)
        }
        override suspend fun setHeatmapScaleMode(mode: HeatmapScaleMode) {
            prefs.value = prefs.value.copy(heatmapScaleMode = mode)
        }
        override suspend fun setUserBodyweightKg(bodyweightKg: Double?) {
            prefs.value = prefs.value.copy(userBodyweightKg = bodyweightKg)
        }
        override suspend fun replacePreferences(preferences: UserPreferences) {
            prefs.value = preferences
        }
    }

    private class FakeCatalogueStatusRepository : CatalogueStatusRepository {
        override fun observeCatalogueStatus(): Flow<CatalogueStatus?> =
            MutableStateFlow(CatalogueStatus("1.0.0", 65, 44, 1_000L))

        override suspend fun ensureSeedPlaceholder(version: String) = Unit
    }

    private class FakeBackupRepository(
        private val exportPayload: String = "{}"
    ) : BackupRepository {
        val importCalls = mutableListOf<ImportMode>()
        private var hasRecovery = false

        override suspend fun exportBackupJson(): Result<String> = Result.success(exportPayload)

        override suspend fun previewImport(rawJson: String): BackupPreview = BackupPreview(
            format = "kynetic-backup",
            schemaVersion = 1,
            appVersion = "1.0.0",
            catalogueVersion = "1.0.0",
            exportedAtEpochMillis = 1_765_000_000_000L,
            exportedAtIso = "2026-12-09T18:00:00Z",
            sessionCount = 2,
            entryCount = 4,
            setCount = 12,
            segmentCount = 14,
            customExerciseCount = 1,
            overrideCount = 1,
            customMappingCount = 2,
            favoriteCount = 1,
            exerciseStateCount = 1,
            userTagCount = 2
        )

        override suspend fun importBackup(
            rawJson: String,
            mode: ImportMode
        ): Result<BackupImportReport> {
            importCalls += mode
            if (mode == ImportMode.REPLACE_USER_DATA) hasRecovery = true
            return Result.success(
                BackupImportReport(
                    mode = mode,
                    importedSessions = 2,
                    skippedSessions = 0,
                    importedCustomExercises = 1,
                    skippedCustomExercises = 0,
                    importedOverrides = 1,
                    importedCustomMappings = 2,
                    importedUserTags = 2,
                    importedExerciseStates = 1,
                    preferencesRestored = mode == ImportMode.REPLACE_USER_DATA,
                    recoverySnapshotCreated = mode == ImportMode.REPLACE_USER_DATA
                )
            )
        }

        override suspend fun hasRecoverySnapshot(): Boolean = hasRecovery

        override suspend fun restoreRecoverySnapshot(): Result<BackupImportReport> =
            importBackup("{}", ImportMode.REPLACE_USER_DATA)

        override suspend fun resetUserData(): Result<Unit> = Result.success(Unit)
    }
}
