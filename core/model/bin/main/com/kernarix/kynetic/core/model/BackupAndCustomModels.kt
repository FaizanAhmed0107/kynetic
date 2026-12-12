package com.kernarix.kynetic.core.model

enum class ImportMode {
    MERGE,
    REPLACE_USER_DATA
}

data class BackupPreview(
    val format: String,
    val schemaVersion: Int,
    val appVersion: String,
    val catalogueVersion: String,
    val exportedAtEpochMillis: Long,
    val exportedAtIso: String,
    val sessionCount: Int,
    val entryCount: Int,
    val setCount: Int,
    val segmentCount: Int,
    val customExerciseCount: Int,
    val overrideCount: Int,
    val customMappingCount: Int,
    val favoriteCount: Int,
    val exerciseStateCount: Int,
    val userTagCount: Int,
    val warnings: List<String> = emptyList(),
    val errors: List<String> = emptyList()
) {
    val isValid: Boolean get() = errors.isEmpty()
}

data class BackupImportReport(
    val mode: ImportMode,
    val importedSessions: Int,
    val skippedSessions: Int,
    val importedCustomExercises: Int,
    val skippedCustomExercises: Int,
    val importedOverrides: Int,
    val importedCustomMappings: Int,
    val importedUserTags: Int,
    val importedExerciseStates: Int,
    val preferencesRestored: Boolean,
    val recoverySnapshotCreated: Boolean,
    val warnings: List<String> = emptyList()
)

data class UserExerciseOverride(
    val exerciseId: String,
    val customName: String? = null,
    val customAliases: List<String>? = null,
    val customDescription: String? = null,
    val customInstructions: List<String>? = null,
    val customNotes: String? = null,
    val isArchivedOverride: Boolean = false,
    val updatedAtEpochMillis: Long = 0L
)

data class CustomMuscleMappingDraft(
    val id: String? = null,
    val muscleRegionId: String,
    val variantId: String? = null,
    val contributionLevel: ContributionLevel,
    val role: String,
    val confidence: ConfidenceLevel = ConfidenceLevel.MEDIUM,
    val rationale: String = "",
    val conditions: List<String> = emptyList()
)

data class CustomExerciseDraft(
    val id: String? = null,
    val name: String,
    val aliases: List<String> = emptyList(),
    val description: String = "",
    val instructions: List<String> = emptyList(),
    val formMistakes: List<String> = emptyList(),
    val safetyNotes: List<String> = emptyList(),
    val equipmentIds: List<String> = emptyList(),
    val movementPatternIds: List<String> = emptyList(),
    val categoryIds: List<String> = emptyList(),
    val difficulty: ExerciseDifficulty? = null,
    val unilateralMode: UnilateralMode = UnilateralMode.EITHER,
    val isBodyweight: Boolean = false,
    val isTimed: Boolean = false,
    val mappings: List<CustomMuscleMappingDraft> = emptyList(),
    val tags: List<String> = emptyList()
)
