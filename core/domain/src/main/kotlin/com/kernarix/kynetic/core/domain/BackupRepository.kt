package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.BackupImportReport
import com.kernarix.kynetic.core.model.BackupPreview
import com.kernarix.kynetic.core.model.ImportMode

interface BackupRepository {
    suspend fun exportBackupJson(): Result<String>
    suspend fun previewImport(rawJson: String): BackupPreview
    suspend fun importBackup(rawJson: String, mode: ImportMode): Result<BackupImportReport>
    suspend fun hasRecoverySnapshot(): Boolean
    suspend fun restoreRecoverySnapshot(): Result<BackupImportReport>
    suspend fun resetUserData(): Result<Unit>
}
