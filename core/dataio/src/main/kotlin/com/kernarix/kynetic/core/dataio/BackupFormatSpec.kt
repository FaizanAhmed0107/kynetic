package com.kernarix.kynetic.core.dataio

object BackupFormatSpec {
    const val FORMAT_IDENTIFIER = "kynetic-backup"
    const val CURRENT_SCHEMA_VERSION = 1
    const val MIN_SUPPORTED_SCHEMA_VERSION = 1
    const val FILE_EXTENSION = "kynetic.json"
    const val MIME_TYPE = "application/json"
    const val MAX_BACKUP_BYTES = 25L * 1024L * 1024L
}
