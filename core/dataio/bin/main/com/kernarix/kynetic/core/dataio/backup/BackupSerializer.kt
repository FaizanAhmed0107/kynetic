package com.kernarix.kynetic.core.dataio.backup

import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

object BackupSerializer {

    val json: Json = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(envelope: BackupEnvelopeDto): String =
        json.encodeToString(BackupEnvelopeDto.serializer(), envelope)

    fun decodeEnvelope(root: JsonObject): BackupEnvelopeDto =
        json.decodeFromJsonElement(BackupEnvelopeDto.serializer(), root)
}

interface BackupSchemaMigrator {
    fun migrateToCurrent(root: JsonObject, fromVersion: Int): JsonObject
}

object DefaultBackupSchemaMigrator : BackupSchemaMigrator {
    override fun migrateToCurrent(root: JsonObject, fromVersion: Int): JsonObject {
        var current = root
        var version = fromVersion
        while (version < BackupFormatSpec.CURRENT_SCHEMA_VERSION) {
            current = when (version) {
                // Future migrations (e.g., 1 -> 2) plug in here deterministically.
                else -> current
            }
            version += 1
        }
        return current
    }
}
