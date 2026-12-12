package com.kernarix.kynetic.core.dataio.backup

import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import kotlinx.serialization.Serializable

@Serializable
data class BackupEnvelopeDto(
    val format: String = BackupFormatSpec.FORMAT_IDENTIFIER,
    val schemaVersion: Int = BackupFormatSpec.CURRENT_SCHEMA_VERSION,
    val appVersion: String,
    val catalogueVersion: String,
    val exportedAtEpochMillis: Long,
    val exportedAtIso: String,
    val preferences: BackupPreferencesDto = BackupPreferencesDto(),
    val catalogue: BackupCatalogueDto = BackupCatalogueDto(),
    val workouts: List<BackupWorkoutSessionDto> = emptyList()
)

@Serializable
data class BackupPreferencesDto(
    val weightUnit: String = "KG",
    val themeMode: String = "SYSTEM",
    val includeWarmupsInExposure: Boolean = false,
    val warmupExposureWeight: Double = 0.25,
    val heatmapScaleMode: String = "RELATIVE_TO_PERIOD",
    val userBodyweightKg: Double? = null
)

@Serializable
data class BackupCatalogueDto(
    val customExercises: List<BackupCustomExerciseDto> = emptyList(),
    val exerciseOverrides: List<BackupExerciseOverrideDto> = emptyList(),
    val customMappings: List<BackupCustomMappingDto> = emptyList(),
    val exerciseStates: List<BackupUserExerciseStateDto> = emptyList(),
    val userTags: List<BackupUserTagDto> = emptyList()
)

@Serializable
data class BackupCustomExerciseDto(
    val id: String,
    val slug: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val description: String = "",
    val instructions: List<String> = emptyList(),
    val formMistakes: List<String> = emptyList(),
    val safetyNotes: List<String> = emptyList(),
    val equipmentIds: List<String> = emptyList(),
    val movementPatternIds: List<String> = emptyList(),
    val categoryIds: List<String> = emptyList(),
    val difficulty: String? = null,
    val unilateralMode: String = "EITHER",
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val source: String = "user_custom",
    val revision: Int = 1,
    val isArchived: Boolean = false,
    val variants: List<BackupExerciseVariantDto> = emptyList()
)

@Serializable
data class BackupExerciseVariantDto(
    val id: String,
    val exerciseId: String,
    val name: String,
    val setupNotes: String = "",
    val revision: Int = 1
)

@Serializable
data class BackupExerciseOverrideDto(
    val exerciseId: String,
    val customName: String? = null,
    val customAliases: List<String>? = null,
    val customDescription: String? = null,
    val customInstructions: List<String>? = null,
    val customNotes: String? = null,
    val isArchivedOverride: Boolean = false,
    val updatedAtEpochMillis: Long
)

@Serializable
data class BackupCustomMappingDto(
    val id: String,
    val exerciseId: String,
    val variantId: String? = null,
    val muscleRegionId: String,
    val contributionLevel: Int,
    val role: String,
    val confidence: String = "MEDIUM",
    val rationale: String = "",
    val conditions: List<String> = emptyList(),
    val revision: Int = 1,
    val updatedAtEpochMillis: Long
)

@Serializable
data class BackupUserExerciseStateDto(
    val exerciseId: String,
    val isFavorite: Boolean = false,
    val userNotes: String = "",
    val lastPerformedEpochMillis: Long? = null
)

@Serializable
data class BackupUserTagDto(
    val id: String,
    val exerciseId: String,
    val tag: String,
    val createdAtEpochMillis: Long
)

@Serializable
data class BackupWorkoutSessionDto(
    val id: String,
    val name: String? = null,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long? = null,
    val localDateIso: String,
    val timezoneId: String,
    val status: String,
    val notes: String = "",
    val templateId: String? = null,
    val entries: List<BackupWorkoutEntryDto> = emptyList()
)

@Serializable
data class BackupWorkoutEntryDto(
    val id: String,
    val exerciseId: String,
    val exerciseNameSnapshot: String,
    val position: Int,
    val variantId: String? = null,
    val variantNameSnapshot: String? = null,
    val setupNotes: String = "",
    val restTargetSeconds: Int? = null,
    val notes: String = "",
    val mappingRevisionSnapshot: Int = 1,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val sets: List<BackupPerformedSetDto> = emptyList()
)

@Serializable
data class BackupPerformedSetDto(
    val id: String,
    val setNumber: Int,
    val setType: String,
    val isCompleted: Boolean = false,
    val rpe: Double? = null,
    val rir: Int? = null,
    val isFailure: Boolean = false,
    val restSecondsAfter: Int? = null,
    val notes: String = "",
    val completedAtEpochMillis: Long? = null,
    val segments: List<BackupSetSegmentDto> = emptyList()
)

@Serializable
data class BackupSetSegmentDto(
    val id: String,
    val segmentIndex: Int,
    val loadKg: Double? = null,
    val loadKind: String = "EXTERNAL_LOAD",
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val distanceMeters: Double? = null,
    val assistanceKg: Double? = null,
    val side: String = "BOTH",
    val notes: String = ""
)
