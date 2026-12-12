package com.kernarix.kynetic.core.dataio.backup

import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate

data class BackupPreviewSummary(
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
    val userTagCount: Int
)

data class BackupValidationResult(
    val isValid: Boolean,
    val envelope: BackupEnvelopeDto?,
    val summary: BackupPreviewSummary?,
    val errors: List<String>,
    val warnings: List<String>
)

class BackupValidator(
    private val schemaMigrator: BackupSchemaMigrator = DefaultBackupSchemaMigrator
) {

    fun validate(
        rawJson: String,
        knownMuscleIds: Set<String> = emptySet(),
        knownBuiltInExerciseIds: Set<String> = emptySet()
    ): BackupValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // Stage 1: File / payload size and non-empty check
        if (rawJson.isBlank()) {
            return invalidResult("Backup input is empty.")
        }
        val byteSize = rawJson.toByteArray(Charsets.UTF_8).size.toLong()
        if (byteSize > BackupFormatSpec.MAX_BACKUP_BYTES) {
            return invalidResult(
                "Backup exceeds maximum supported size (${BackupFormatSpec.MAX_BACKUP_BYTES / (1024 * 1024)} MB)."
            )
        }

        // Stage 2: JSON syntax check
        val rootElement = runCatching { BackupSerializer.json.parseToJsonElement(rawJson) }
            .getOrElse { throwable ->
                return invalidResult("Malformed JSON syntax: ${throwable.message ?: "parse error"}")
            }
        val rootObject = runCatching { rootElement.jsonObject }
            .getOrElse {
                return invalidResult("Backup root must be a JSON object.")
            }

        // Stage 3: Format identifier & schema version check
        val formatValue = (rootObject["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (formatValue != BackupFormatSpec.FORMAT_IDENTIFIER) {
            return invalidResult(
                "Unsupported backup format '${formatValue ?: "<missing>"}'. Expected '${BackupFormatSpec.FORMAT_IDENTIFIER}'."
            )
        }

        val schemaVersionPrimitive = rootObject["schemaVersion"] as? JsonPrimitive
        val schemaVersion = schemaVersionPrimitive?.intOrNull
        if (schemaVersion == null || schemaVersionPrimitive.isString) {
            return invalidResult("Missing or invalid integer 'schemaVersion'.")
        }
        if (schemaVersion < BackupFormatSpec.MIN_SUPPORTED_SCHEMA_VERSION) {
            return invalidResult(
                "Backup schemaVersion $schemaVersion is older than minimum supported version ${BackupFormatSpec.MIN_SUPPORTED_SCHEMA_VERSION}."
            )
        }
        if (schemaVersion > BackupFormatSpec.CURRENT_SCHEMA_VERSION) {
            return invalidResult(
                "Backup schemaVersion $schemaVersion is newer than this app supports (${BackupFormatSpec.CURRENT_SCHEMA_VERSION}). Update Kynetic before importing this file."
            )
        }

        val knownRootKeys = setOf(
            "format",
            "schemaVersion",
            "appVersion",
            "catalogueVersion",
            "exportedAtEpochMillis",
            "exportedAtIso",
            "preferences",
            "catalogue",
            "workouts"
        )
        val unknownRootKeys = rootObject.keys - knownRootKeys
        if (unknownRootKeys.isNotEmpty()) {
            warnings += "Ignored unrecognized root fields: ${unknownRootKeys.sorted().joinToString(", ")}."
        }

        val migratedRoot: JsonObject = if (schemaVersion < BackupFormatSpec.CURRENT_SCHEMA_VERSION) {
            warnings += "Migrated backup payload from schemaVersion $schemaVersion to ${BackupFormatSpec.CURRENT_SCHEMA_VERSION}."
            schemaMigrator.migrateToCurrent(rootObject, schemaVersion)
        } else {
            rootObject
        }

        // Stage 4: Typed DTO decoding
        val envelope = runCatching { BackupSerializer.decodeEnvelope(migratedRoot) }
            .getOrElse { throwable ->
                return invalidResult("Missing or invalid required backup fields: ${throwable.message ?: "decode failed"}")
            }

        // Stage 5: Required fields, enums, duplicates, bounds, and referential integrity
        validateEnvelopeMetadata(envelope, errors)
        validatePreferences(envelope.preferences, errors)
        validateCatalogue(
            catalogue = envelope.catalogue,
            knownMuscleIds = knownMuscleIds,
            knownBuiltInExerciseIds = knownBuiltInExerciseIds,
            errors = errors,
            warnings = warnings
        )
        validateWorkouts(
            workouts = envelope.workouts,
            customExerciseIds = envelope.catalogue.customExercises.map { it.id }.toSet(),
            knownBuiltInExerciseIds = knownBuiltInExerciseIds,
            errors = errors,
            warnings = warnings
        )

        val summary = buildSummary(envelope)
        return BackupValidationResult(
            isValid = errors.isEmpty(),
            envelope = if (errors.isEmpty()) envelope else null,
            summary = summary,
            errors = errors,
            warnings = warnings
        )
    }

    private fun validateEnvelopeMetadata(
        envelope: BackupEnvelopeDto,
        errors: MutableList<String>
    ) {
        if (envelope.appVersion.isBlank()) {
            errors += "Envelope 'appVersion' must not be blank."
        }
        if (envelope.catalogueVersion.isBlank()) {
            errors += "Envelope 'catalogueVersion' must not be blank."
        }
        if (envelope.exportedAtEpochMillis <= 0L) {
            errors += "Envelope 'exportedAtEpochMillis' must be positive."
        }
        if (envelope.exportedAtIso.isBlank()) {
            errors += "Envelope 'exportedAtIso' must not be blank."
        }
    }

    private fun validatePreferences(
        prefs: BackupPreferencesDto,
        errors: MutableList<String>
    ) {
        if (WeightUnit.entries.none { it.name.equals(prefs.weightUnit, ignoreCase = true) }) {
            errors += "Invalid preferences.weightUnit '${prefs.weightUnit}'."
        }
        if (ThemeMode.entries.none { it.name.equals(prefs.themeMode, ignoreCase = true) }) {
            errors += "Invalid preferences.themeMode '${prefs.themeMode}'."
        }
        if (HeatmapScaleMode.entries.none { it.name.equals(prefs.heatmapScaleMode, ignoreCase = true) }) {
            errors += "Invalid preferences.heatmapScaleMode '${prefs.heatmapScaleMode}'."
        }
        if (prefs.warmupExposureWeight.isNaN() || prefs.warmupExposureWeight < 0.0 || prefs.warmupExposureWeight > 1.0) {
            errors += "preferences.warmupExposureWeight must be between 0.0 and 1.0."
        }
        val bw = prefs.userBodyweightKg
        if (bw != null && (bw.isNaN() || bw <= 0.0 || bw > 500.0)) {
            errors += "preferences.userBodyweightKg must be between 0 and 500 kg."
        }
    }

    private fun validateCatalogue(
        catalogue: BackupCatalogueDto,
        knownMuscleIds: Set<String>,
        knownBuiltInExerciseIds: Set<String>,
        errors: MutableList<String>,
        warnings: MutableList<String>
    ) {
        val customExerciseIds = mutableSetOf<String>()
        val customSlugs = mutableSetOf<String>()
        val variantIds = mutableSetOf<String>()

        catalogue.customExercises.forEach { ex ->
            if (ex.id.isBlank()) {
                errors += "Custom exercise has a blank id."
            } else if (!customExerciseIds.add(ex.id)) {
                errors += "Duplicate custom exercise id '${ex.id}'."
            }
            if (ex.slug.isBlank()) {
                errors += "Custom exercise '${ex.id}' has a blank slug."
            } else if (!customSlugs.add(ex.slug)) {
                errors += "Duplicate custom exercise slug '${ex.slug}'."
            }
            if (ex.name.isBlank()) {
                errors += "Custom exercise '${ex.id}' has a blank name."
            }
            if (ex.revision < 1) {
                errors += "Custom exercise '${ex.id}' revision must be >= 1."
            }
            ex.difficulty?.let { diff ->
                if (ExerciseDifficulty.entries.none { it.name.equals(diff, ignoreCase = true) }) {
                    errors += "Custom exercise '${ex.id}' has invalid difficulty '$diff'."
                }
            }
            if (UnilateralMode.entries.none { it.name.equals(ex.unilateralMode, ignoreCase = true) }) {
                errors += "Custom exercise '${ex.id}' has invalid unilateralMode '${ex.unilateralMode}'."
            }
            ex.variants.forEach { variant ->
                if (variant.id.isBlank()) {
                    errors += "Custom exercise '${ex.id}' contains a variant with a blank id."
                } else if (!variantIds.add(variant.id)) {
                    errors += "Duplicate variant id '${variant.id}'."
                }
                if (variant.exerciseId != ex.id) {
                    errors += "Variant '${variant.id}' exerciseId '${variant.exerciseId}' does not match parent '${ex.id}'."
                }
                if (variant.name.isBlank()) {
                    errors += "Variant '${variant.id}' has a blank name."
                }
                if (variant.revision < 1) {
                    errors += "Variant '${variant.id}' revision must be >= 1."
                }
            }
        }

        val allAvailableExerciseIds = knownBuiltInExerciseIds + customExerciseIds

        val overrideExerciseIds = mutableSetOf<String>()
        catalogue.exerciseOverrides.forEach { override ->
            if (override.exerciseId.isBlank()) {
                errors += "Exercise override has a blank exerciseId."
            } else if (!overrideExerciseIds.add(override.exerciseId)) {
                errors += "Duplicate exercise override for '${override.exerciseId}'."
            }
            if (override.updatedAtEpochMillis < 0L) {
                errors += "Exercise override '${override.exerciseId}' has negative updatedAtEpochMillis."
            }
            if (knownBuiltInExerciseIds.isNotEmpty() && override.exerciseId !in allAvailableExerciseIds) {
                warnings += "Exercise override references '${override.exerciseId}', which is not in the installed catalogue."
            }
        }

        val mappingIds = mutableSetOf<String>()
        catalogue.customMappings.forEach { mapping ->
            if (mapping.id.isBlank()) {
                errors += "Custom mapping has a blank id."
            } else if (!mappingIds.add(mapping.id)) {
                errors += "Duplicate custom mapping id '${mapping.id}'."
            }
            if (mapping.exerciseId.isBlank()) {
                errors += "Custom mapping '${mapping.id}' has a blank exerciseId."
            } else if (knownBuiltInExerciseIds.isNotEmpty() && mapping.exerciseId !in allAvailableExerciseIds) {
                warnings += "Custom mapping '${mapping.id}' targets unknown exercise '${mapping.exerciseId}'."
            }
            if (mapping.muscleRegionId.isBlank()) {
                errors += "Custom mapping '${mapping.id}' has a blank muscleRegionId."
            } else if (knownMuscleIds.isNotEmpty() && mapping.muscleRegionId !in knownMuscleIds) {
                errors += "Custom mapping '${mapping.id}' references unknown muscle '${mapping.muscleRegionId}'."
            }
            if (mapping.contributionLevel !in ContributionLevel.NONE.level..ContributionLevel.PRIME_MOVER.level) {
                errors += "Custom mapping '${mapping.id}' has invalid contributionLevel ${mapping.contributionLevel} (expected 0..4)."
            }
            if (mapping.role.isBlank()) {
                errors += "Custom mapping '${mapping.id}' has a blank role."
            }
            if (mapping.revision < 1) {
                errors += "Custom mapping '${mapping.id}' revision must be >= 1."
            }
            if (mapping.updatedAtEpochMillis < 0L) {
                errors += "Custom mapping '${mapping.id}' has negative updatedAtEpochMillis."
            }
        }

        val stateExerciseIds = mutableSetOf<String>()
        catalogue.exerciseStates.forEach { state ->
            if (state.exerciseId.isBlank()) {
                errors += "User exercise state has a blank exerciseId."
            } else if (!stateExerciseIds.add(state.exerciseId)) {
                errors += "Duplicate user exercise state for '${state.exerciseId}'."
            }
            val lastPerformed = state.lastPerformedEpochMillis
            if (lastPerformed != null && lastPerformed < 0L) {
                errors += "Exercise state '${state.exerciseId}' has negative lastPerformedEpochMillis."
            }
        }

        val tagIds = mutableSetOf<String>()
        catalogue.userTags.forEach { tag ->
            if (tag.id.isBlank()) {
                errors += "User tag has a blank id."
            } else if (!tagIds.add(tag.id)) {
                errors += "Duplicate user tag id '${tag.id}'."
            }
            if (tag.exerciseId.isBlank()) {
                errors += "User tag '${tag.id}' has a blank exerciseId."
            }
            if (tag.tag.isBlank()) {
                errors += "User tag '${tag.id}' has a blank tag label."
            }
            if (tag.createdAtEpochMillis < 0L) {
                errors += "User tag '${tag.id}' has negative createdAtEpochMillis."
            }
        }
    }

    private fun validateWorkouts(
        workouts: List<BackupWorkoutSessionDto>,
        customExerciseIds: Set<String>,
        knownBuiltInExerciseIds: Set<String>,
        errors: MutableList<String>,
        warnings: MutableList<String>
    ) {
        val sessionIds = mutableSetOf<String>()
        val entryIds = mutableSetOf<String>()
        val setIds = mutableSetOf<String>()
        val segmentIds = mutableSetOf<String>()
        val allKnownExercises = knownBuiltInExerciseIds + customExerciseIds

        workouts.forEach { session ->
            if (session.id.isBlank()) {
                errors += "Workout session has a blank id."
            } else if (!sessionIds.add(session.id)) {
                errors += "Duplicate workout session id '${session.id}'."
            }
            if (session.startedAtEpochMillis <= 0L) {
                errors += "Workout session '${session.id}' has invalid startedAtEpochMillis."
            }
            val endedAt = session.endedAtEpochMillis
            if (endedAt != null && endedAt < session.startedAtEpochMillis) {
                errors += "Workout session '${session.id}' endedAtEpochMillis precedes startedAtEpochMillis."
            }
            if (runCatching { LocalDate.parse(session.localDateIso) }.isFailure) {
                errors += "Workout session '${session.id}' has invalid localDateIso '${session.localDateIso}'."
            }
            if (session.timezoneId.isBlank()) {
                errors += "Workout session '${session.id}' has a blank timezoneId."
            }
            if (WorkoutSessionStatus.entries.none { it.name.equals(session.status, ignoreCase = true) }) {
                errors += "Workout session '${session.id}' has invalid status '${session.status}'."
            }

            session.entries.forEach { entry ->
                if (entry.id.isBlank()) {
                    errors += "Workout entry in session '${session.id}' has a blank id."
                } else if (!entryIds.add(entry.id)) {
                    errors += "Duplicate workout entry id '${entry.id}'."
                }
                if (entry.exerciseId.isBlank()) {
                    errors += "Workout entry '${entry.id}' has a blank exerciseId."
                } else if (knownBuiltInExerciseIds.isNotEmpty() && entry.exerciseId !in allKnownExercises) {
                    warnings += "Entry '${entry.exerciseNameSnapshot}' (${entry.exerciseId}) is not in the installed catalogue; snapshot fields will be preserved."
                }
                if (entry.exerciseNameSnapshot.isBlank()) {
                    errors += "Workout entry '${entry.id}' has a blank exerciseNameSnapshot."
                }
                if (entry.position < 0) {
                    errors += "Workout entry '${entry.id}' has negative position ${entry.position}."
                }
                val restTarget = entry.restTargetSeconds
                if (restTarget != null && restTarget < 0) {
                    errors += "Workout entry '${entry.id}' has negative restTargetSeconds."
                }
                if (entry.mappingRevisionSnapshot < 1) {
                    errors += "Workout entry '${entry.id}' mappingRevisionSnapshot must be >= 1."
                }

                entry.sets.forEach { set ->
                    if (set.id.isBlank()) {
                        errors += "Performed set in entry '${entry.id}' has a blank id."
                    } else if (!setIds.add(set.id)) {
                        errors += "Duplicate performed set id '${set.id}'."
                    }
                    if (set.setNumber < 1) {
                        errors += "Performed set '${set.id}' has invalid setNumber ${set.setNumber}."
                    }
                    if (SetType.entries.none { it.name.equals(set.setType, ignoreCase = true) }) {
                        errors += "Performed set '${set.id}' has invalid setType '${set.setType}'."
                    }
                    val rpe = set.rpe
                    if (rpe != null && (rpe.isNaN() || rpe < 1.0 || rpe > 10.0)) {
                        errors += "Performed set '${set.id}' has out-of-range RPE $rpe (expected 1.0..10.0)."
                    }
                    val rir = set.rir
                    if (rir != null && (rir < 0 || rir > 20)) {
                        errors += "Performed set '${set.id}' has out-of-range RIR $rir (expected 0..20)."
                    }
                    val restAfter = set.restSecondsAfter
                    if (restAfter != null && restAfter < 0) {
                        errors += "Performed set '${set.id}' has negative restSecondsAfter."
                    }
                    val completedAt = set.completedAtEpochMillis
                    if (completedAt != null && completedAt < 0L) {
                        errors += "Performed set '${set.id}' has negative completedAtEpochMillis."
                    }
                    if (set.segments.isEmpty()) {
                        warnings += "Performed set '${set.id}' has no segments."
                    }

                    set.segments.forEach { segment ->
                        if (segment.id.isBlank()) {
                            errors += "Set segment in set '${set.id}' has a blank id."
                        } else if (!segmentIds.add(segment.id)) {
                            errors += "Duplicate set segment id '${segment.id}'."
                        }
                        if (segment.segmentIndex < 0) {
                            errors += "Set segment '${segment.id}' has negative segmentIndex."
                        }
                        if (LoadKind.entries.none { it.name.equals(segment.loadKind, ignoreCase = true) }) {
                            errors += "Set segment '${segment.id}' has invalid loadKind '${segment.loadKind}'."
                        }
                        if (ExecutionSide.entries.none { it.name.equals(segment.side, ignoreCase = true) }) {
                            errors += "Set segment '${segment.id}' has invalid side '${segment.side}'."
                        }
                        val loadKg = segment.loadKg
                        if (loadKg != null && (loadKg.isNaN() || loadKg < 0.0)) {
                            errors += "Set segment '${segment.id}' has invalid loadKg $loadKg."
                        }
                        val reps = segment.reps
                        if (reps != null && reps < 0) {
                            errors += "Set segment '${segment.id}' has negative reps $reps."
                        }
                        val duration = segment.durationSeconds
                        if (duration != null && duration < 0) {
                            errors += "Set segment '${segment.id}' has negative durationSeconds $duration."
                        }
                        val distance = segment.distanceMeters
                        if (distance != null && (distance.isNaN() || distance < 0.0)) {
                            errors += "Set segment '${segment.id}' has invalid distanceMeters $distance."
                        }
                        val assistance = segment.assistanceKg
                        if (assistance != null && (assistance.isNaN() || assistance < 0.0)) {
                            errors += "Set segment '${segment.id}' has invalid assistanceKg $assistance."
                        }
                    }
                }
            }
        }
    }

    private fun buildSummary(envelope: BackupEnvelopeDto): BackupPreviewSummary {
        val entries = envelope.workouts.flatMap { it.entries }
        val sets = entries.flatMap { it.sets }
        val segments = sets.flatMap { it.segments }
        return BackupPreviewSummary(
            format = envelope.format,
            schemaVersion = envelope.schemaVersion,
            appVersion = envelope.appVersion,
            catalogueVersion = envelope.catalogueVersion,
            exportedAtEpochMillis = envelope.exportedAtEpochMillis,
            exportedAtIso = envelope.exportedAtIso,
            sessionCount = envelope.workouts.size,
            entryCount = entries.size,
            setCount = sets.size,
            segmentCount = segments.size,
            customExerciseCount = envelope.catalogue.customExercises.size,
            overrideCount = envelope.catalogue.exerciseOverrides.size,
            customMappingCount = envelope.catalogue.customMappings.size,
            favoriteCount = envelope.catalogue.exerciseStates.count { it.isFavorite },
            exerciseStateCount = envelope.catalogue.exerciseStates.size,
            userTagCount = envelope.catalogue.userTags.size
        )
    }

    private fun invalidResult(error: String): BackupValidationResult = BackupValidationResult(
        isValid = false,
        envelope = null,
        summary = null,
        errors = listOf(error),
        warnings = emptyList()
    )
}
