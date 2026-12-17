package com.kernarix.kynetic.core.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.kernarix.kynetic.core.common.DispatcherProvider
import com.kernarix.kynetic.core.common.TimeProvider
import com.kernarix.kynetic.core.data.catalogue.decodeNullableStringList
import com.kernarix.kynetic.core.data.catalogue.encodeNullableStringList
import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import com.kernarix.kynetic.core.dataio.backup.BackupCatalogueDto
import com.kernarix.kynetic.core.dataio.backup.BackupCustomExerciseDto
import com.kernarix.kynetic.core.dataio.backup.BackupCustomMappingDto
import com.kernarix.kynetic.core.dataio.backup.BackupEnvelopeDto
import com.kernarix.kynetic.core.dataio.backup.BackupExerciseOverrideDto
import com.kernarix.kynetic.core.dataio.backup.BackupExerciseVariantDto
import com.kernarix.kynetic.core.dataio.backup.BackupPerformedSetDto
import com.kernarix.kynetic.core.dataio.backup.BackupPreferencesDto
import com.kernarix.kynetic.core.dataio.backup.BackupSerializer
import com.kernarix.kynetic.core.dataio.backup.BackupSetSegmentDto
import com.kernarix.kynetic.core.dataio.backup.BackupUserExerciseStateDto
import com.kernarix.kynetic.core.dataio.backup.BackupUserTagDto
import com.kernarix.kynetic.core.dataio.backup.BackupValidator
import com.kernarix.kynetic.core.dataio.backup.BackupWorkoutEntryDto
import com.kernarix.kynetic.core.dataio.backup.BackupWorkoutSessionDto
import com.kernarix.kynetic.core.database.KyneticDatabase
import com.kernarix.kynetic.core.database.dao.AnatomyDao
import com.kernarix.kynetic.core.database.dao.CatalogueMetadataDao
import com.kernarix.kynetic.core.database.dao.CustomCatalogueDao
import com.kernarix.kynetic.core.database.dao.ExerciseDao
import com.kernarix.kynetic.core.database.dao.WorkoutDao
import com.kernarix.kynetic.core.database.entity.CustomMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseAliasEntity
import com.kernarix.kynetic.core.database.entity.ExerciseCategoryCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseEquipmentCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseMovementPatternCrossRef
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseOverrideEntity
import com.kernarix.kynetic.core.database.entity.UserExerciseStateEntity
import com.kernarix.kynetic.core.database.entity.UserTagEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity
import com.kernarix.kynetic.core.domain.BackupRepository
import com.kernarix.kynetic.core.domain.UserPreferencesRepository
import com.kernarix.kynetic.core.model.BackupImportReport
import com.kernarix.kynetic.core.model.BackupPreview
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.ImportMode
import com.kernarix.kynetic.core.model.ThemeMode
import com.kernarix.kynetic.core.model.UserPreferences
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: KyneticDatabase,
    private val catalogueMetadataDao: CatalogueMetadataDao,
    private val anatomyDao: AnatomyDao,
    private val exerciseDao: ExerciseDao,
    private val workoutDao: WorkoutDao,
    private val customCatalogueDao: CustomCatalogueDao,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val timeProvider: TimeProvider,
    private val dispatcherProvider: DispatcherProvider
) : BackupRepository {

    private val validator = BackupValidator()
    private val backupMutex = Mutex()

    override suspend fun exportBackupJson(): Result<String> = backupMutex.withLock {
        withContext(dispatcherProvider.io) {
            runCatching { buildCurrentBackupJson() }
        }
    }

    override suspend fun previewImport(rawJson: String): BackupPreview =
        withContext(dispatcherProvider.io) {
            val knownMuscles = anatomyDao.getAllMuscleIds().toSet()
            val knownBuiltIns = exerciseDao.getBuiltInExerciseIds().toSet()
            val validation = validator.validate(
                rawJson = rawJson,
                knownMuscleIds = knownMuscles,
                knownBuiltInExerciseIds = knownBuiltIns
            )
            val summary = validation.summary
            if (summary != null) {
                BackupPreview(
                    format = summary.format,
                    schemaVersion = summary.schemaVersion,
                    appVersion = summary.appVersion,
                    catalogueVersion = summary.catalogueVersion,
                    exportedAtEpochMillis = summary.exportedAtEpochMillis,
                    exportedAtIso = summary.exportedAtIso,
                    sessionCount = summary.sessionCount,
                    entryCount = summary.entryCount,
                    setCount = summary.setCount,
                    segmentCount = summary.segmentCount,
                    customExerciseCount = summary.customExerciseCount,
                    overrideCount = summary.overrideCount,
                    customMappingCount = summary.customMappingCount,
                    favoriteCount = summary.favoriteCount,
                    exerciseStateCount = summary.exerciseStateCount,
                    userTagCount = summary.userTagCount,
                    warnings = validation.warnings,
                    errors = validation.errors
                )
            } else {
                BackupPreview(
                    format = BackupFormatSpec.FORMAT_IDENTIFIER,
                    schemaVersion = BackupFormatSpec.CURRENT_SCHEMA_VERSION,
                    appVersion = "-",
                    catalogueVersion = "-",
                    exportedAtEpochMillis = 0L,
                    exportedAtIso = "",
                    sessionCount = 0,
                    entryCount = 0,
                    setCount = 0,
                    segmentCount = 0,
                    customExerciseCount = 0,
                    overrideCount = 0,
                    customMappingCount = 0,
                    favoriteCount = 0,
                    exerciseStateCount = 0,
                    userTagCount = 0,
                    warnings = validation.warnings,
                    errors = validation.errors
                )
            }
        }

    override suspend fun importBackup(
        rawJson: String,
        mode: ImportMode
    ): Result<BackupImportReport> = backupMutex.withLock {
        withContext(dispatcherProvider.io) {
            importBackupInternal(
                rawJson = rawJson,
                mode = mode,
                createRecoverySnapshot = mode == ImportMode.REPLACE_USER_DATA
            )
        }
    }

    override suspend fun hasRecoverySnapshot(): Boolean = withContext(dispatcherProvider.io) {
        val file = recoverySnapshotFile()
        file.exists() && file.length() > 0L
    }

    override suspend fun restoreRecoverySnapshot(): Result<BackupImportReport> = backupMutex.withLock {
        withContext(dispatcherProvider.io) {
            runCatching {
                val file = recoverySnapshotFile()
                check(file.exists() && file.length() > 0L) {
                    "No pre-restore recovery snapshot is available."
                }
                val rawSnapshot = file.readText(Charsets.UTF_8)
                importBackupInternal(
                    rawJson = rawSnapshot,
                    mode = ImportMode.REPLACE_USER_DATA,
                    createRecoverySnapshot = false
                ).getOrThrow()
            }
        }
    }

    override suspend fun resetUserData(): Result<Unit> = backupMutex.withLock {
        withContext(dispatcherProvider.io) {
            runCatching {
                database.withTransaction {
                    clearUserOwnedDatabaseData()
                }
                userPreferencesRepository.replacePreferences(UserPreferences())
            }
        }
    }

    private suspend fun buildCurrentBackupJson(): String {
        val prefs = userPreferencesRepository.preferences.first()
        val catalogueMeta = catalogueMetadataDao.getMetadata()
        val customExercises = exerciseDao.getCustomExercisesWithRelations()
        val overrides = customCatalogueDao.getAllOverrides()
        val customMappings = customCatalogueDao.getAllCustomMappings()
        val exerciseStates = exerciseDao.getAllUserExerciseStates()
        val userTags = customCatalogueDao.getAllUserTags()
        val sessions = workoutDao.getAllSessionsWithEntries()
        val now = timeProvider.nowEpochMillis()

        val envelope = BackupEnvelopeDto(
            format = BackupFormatSpec.FORMAT_IDENTIFIER,
            schemaVersion = BackupFormatSpec.CURRENT_SCHEMA_VERSION,
            appVersion = resolveAppVersionName(),
            catalogueVersion = catalogueMeta?.catalogueVersion ?: "1.0.0",
            exportedAtEpochMillis = now,
            exportedAtIso = Instant.ofEpochMilli(now).toString(),
            preferences = BackupPreferencesDto(
                weightUnit = prefs.weightUnit.name,
                themeMode = prefs.themeMode.name,
                includeWarmupsInExposure = prefs.includeWarmupsInExposure,
                warmupExposureWeight = prefs.warmupExposureWeight,
                heatmapScaleMode = prefs.heatmapScaleMode.name,
                userBodyweightKg = prefs.userBodyweightKg
            ),
            catalogue = BackupCatalogueDto(
                customExercises = customExercises
                    .sortedBy { it.exercise.id }
                    .map { rel ->
                        BackupCustomExerciseDto(
                            id = rel.exercise.id,
                            slug = rel.exercise.slug,
                            name = rel.exercise.name,
                            aliases = rel.aliases.map { it.alias }.sorted(),
                            description = rel.exercise.description,
                            instructions = rel.exercise.instructions,
                            formMistakes = rel.exercise.formMistakes,
                            safetyNotes = rel.exercise.safetyNotes,
                            equipmentIds = rel.equipment.map { it.id }.sorted(),
                            movementPatternIds = rel.movementPatterns.map { it.id }.sorted(),
                            categoryIds = rel.categories.map { it.id }.sorted(),
                            difficulty = rel.exercise.difficulty,
                            unilateralMode = rel.exercise.unilateralMode,
                            isBodyweight = rel.exercise.isBodyweight,
                            isTimed = rel.exercise.isTimed,
                            source = rel.exercise.source,
                            revision = rel.exercise.revision,
                            isArchived = rel.exercise.isArchived,
                            variants = rel.variants
                                .sortedBy { it.id }
                                .map { variant ->
                                    BackupExerciseVariantDto(
                                        id = variant.id,
                                        exerciseId = variant.exerciseId,
                                        name = variant.name,
                                        setupNotes = variant.setupNotes,
                                        revision = variant.revision
                                    )
                                }
                        )
                    },
                exerciseOverrides = overrides
                    .sortedBy { it.exerciseId }
                    .map { entity ->
                        BackupExerciseOverrideDto(
                            exerciseId = entity.exerciseId,
                            customName = entity.customName,
                            customAliases = decodeNullableStringList(entity.customAliasesJson),
                            customDescription = entity.customDescription,
                            customInstructions = decodeNullableStringList(entity.customInstructionsJson),
                            customNotes = entity.customNotes,
                            isArchivedOverride = entity.isArchivedOverride,
                            updatedAtEpochMillis = entity.updatedAtEpochMillis
                        )
                    },
                customMappings = customMappings
                    .sortedBy { it.id }
                    .map { entity ->
                        BackupCustomMappingDto(
                            id = entity.id,
                            exerciseId = entity.exerciseId,
                            variantId = entity.variantId,
                            muscleRegionId = entity.muscleRegionId,
                            contributionLevel = entity.contributionLevel,
                            role = entity.role,
                            confidence = entity.confidence,
                            rationale = entity.rationale,
                            conditions = entity.conditions,
                            revision = entity.revision,
                            updatedAtEpochMillis = entity.updatedAtEpochMillis
                        )
                    },
                exerciseStates = exerciseStates
                    .sortedBy { it.exerciseId }
                    .map { state ->
                        BackupUserExerciseStateDto(
                            exerciseId = state.exerciseId,
                            isFavorite = state.isFavorite,
                            userNotes = state.userNotes,
                            lastPerformedEpochMillis = state.lastPerformedEpochMillis
                        )
                    },
                userTags = userTags
                    .sortedBy { it.id }
                    .map { tag ->
                        BackupUserTagDto(
                            id = tag.id,
                            exerciseId = tag.exerciseId,
                            tag = tag.tag,
                            createdAtEpochMillis = tag.createdAtEpochMillis
                        )
                    }
            ),
            workouts = sessions
                .filter { !it.session.status.equals(WorkoutSessionStatus.ABANDONED.name, ignoreCase = true) }
                .sortedByDescending { it.session.startedAtEpochMillis }
                .map { sessionWithEntries ->
                    BackupWorkoutSessionDto(
                        id = sessionWithEntries.session.id,
                        name = sessionWithEntries.session.name,
                        startedAtEpochMillis = sessionWithEntries.session.startedAtEpochMillis,
                        endedAtEpochMillis = sessionWithEntries.session.endedAtEpochMillis,
                        localDateIso = sessionWithEntries.session.localDateIso,
                        timezoneId = sessionWithEntries.session.timezoneId,
                        status = sessionWithEntries.session.status,
                        notes = sessionWithEntries.session.notes,
                        templateId = sessionWithEntries.session.templateId,
                        entries = sessionWithEntries.entries
                            .sortedBy { it.entry.position }
                            .map { entryWithSets ->
                                BackupWorkoutEntryDto(
                                    id = entryWithSets.entry.id,
                                    exerciseId = entryWithSets.entry.exerciseId,
                                    exerciseNameSnapshot = entryWithSets.entry.exerciseNameSnapshot,
                                    position = entryWithSets.entry.position,
                                    variantId = entryWithSets.entry.variantId,
                                    variantNameSnapshot = entryWithSets.entry.variantNameSnapshot,
                                    setupNotes = entryWithSets.entry.setupNotes,
                                    restTargetSeconds = entryWithSets.entry.restTargetSeconds,
                                    notes = entryWithSets.entry.notes,
                                    mappingRevisionSnapshot = entryWithSets.entry.mappingRevisionSnapshot,
                                    isBodyweight = entryWithSets.entry.isBodyweight,
                                    isTimed = entryWithSets.entry.isTimed,
                                    sets = entryWithSets.sets
                                        .sortedBy { it.set.setNumber }
                                        .map { setWithSegments ->
                                            BackupPerformedSetDto(
                                                id = setWithSegments.set.id,
                                                setNumber = setWithSegments.set.setNumber,
                                                setType = setWithSegments.set.setType,
                                                isCompleted = setWithSegments.set.isCompleted,
                                                rpe = setWithSegments.set.rpe,
                                                rir = setWithSegments.set.rir,
                                                isFailure = setWithSegments.set.isFailure,
                                                restSecondsAfter = setWithSegments.set.restSecondsAfter,
                                                notes = setWithSegments.set.notes,
                                                completedAtEpochMillis = setWithSegments.set.completedAtEpochMillis,
                                                segments = setWithSegments.segments
                                                    .sortedBy { it.segmentIndex }
                                                    .map { segment ->
                                                        BackupSetSegmentDto(
                                                            id = segment.id,
                                                            segmentIndex = segment.segmentIndex,
                                                            loadKg = segment.loadKg,
                                                            loadKind = segment.loadKind,
                                                            reps = segment.reps,
                                                            durationSeconds = segment.durationSeconds,
                                                            distanceMeters = segment.distanceMeters,
                                                            assistanceKg = segment.assistanceKg,
                                                            side = segment.side,
                                                            notes = segment.notes
                                                        )
                                                    }
                                            )
                                        }
                                )
                            }
                    )
                }
        )

        return BackupSerializer.encode(envelope)
    }

    private suspend fun importBackupInternal(
        rawJson: String,
        mode: ImportMode,
        createRecoverySnapshot: Boolean
    ): Result<BackupImportReport> = runCatching {
        val knownMuscles = anatomyDao.getAllMuscleIds().toSet()
        val knownBuiltIns = exerciseDao.getBuiltInExerciseIds().toSet()
        val validation = validator.validate(
            rawJson = rawJson,
            knownMuscleIds = knownMuscles,
            knownBuiltInExerciseIds = knownBuiltIns
        )
        require(validation.isValid && validation.envelope != null) {
            validation.errors.joinToString("\n").ifEmpty { "Invalid backup file." }
        }
        val envelope = validation.envelope!!
        val warnings = validation.warnings.toMutableList()

        var snapshotCreated = false
        if (createRecoverySnapshot) {
            val snapshotJson = buildCurrentBackupJson()
            val file = recoverySnapshotFile()
            file.parentFile?.mkdirs()
            file.writeText(snapshotJson, Charsets.UTF_8)
            snapshotCreated = true
        }

        val validEquipmentIds = exerciseDao.observeEquipment().first().map { it.id }.toSet()
        val validPatternIds = exerciseDao.observeMovementPatterns().first().map { it.id }.toSet()
        val validCategoryIds = exerciseDao.observeCategories().first().map { it.id }.toSet()

        var importedSessions = 0
        var skippedSessions = 0
        var importedCustomExercises = 0
        var skippedCustomExercises = 0
        var importedOverrides = 0
        var importedCustomMappings = 0
        var importedUserTags = 0
        var importedExerciseStates = 0

        database.withTransaction {
            if (mode == ImportMode.REPLACE_USER_DATA) {
                clearUserOwnedDatabaseData()
            }

            // 1. Custom exercises
            for (customEx in envelope.catalogue.customExercises) {
                val shouldInsert = if (mode == ImportMode.REPLACE_USER_DATA) {
                    true
                } else {
                    val existingById = exerciseDao.getExerciseById(customEx.id)
                    val existingBySlug = exerciseDao.getExerciseBySlug(customEx.slug)
                    existingById == null && existingBySlug == null
                }
                if (!shouldInsert) {
                    skippedCustomExercises += 1
                    continue
                }

                insertCustomExerciseDto(
                    dto = customEx,
                    validEquipmentIds = validEquipmentIds,
                    validPatternIds = validPatternIds,
                    validCategoryIds = validCategoryIds,
                    warnings = warnings
                )
                importedCustomExercises += 1
            }

            // 2. Built-in / exercise overrides
            val existingOverrides = if (mode == ImportMode.MERGE) {
                customCatalogueDao.getAllOverrides().associateBy { it.exerciseId }
            } else {
                emptyMap()
            }
            val overridesToUpsert = mutableListOf<UserExerciseOverrideEntity>()
            for (overrideDto in envelope.catalogue.exerciseOverrides) {
                val existing = existingOverrides[overrideDto.exerciseId]
                if (existing == null || overrideDto.updatedAtEpochMillis >= existing.updatedAtEpochMillis) {
                    overridesToUpsert += UserExerciseOverrideEntity(
                        exerciseId = overrideDto.exerciseId,
                        customName = overrideDto.customName,
                        customAliasesJson = encodeNullableStringList(overrideDto.customAliases),
                        customDescription = overrideDto.customDescription,
                        customInstructionsJson = encodeNullableStringList(overrideDto.customInstructions),
                        customNotes = overrideDto.customNotes,
                        isArchivedOverride = overrideDto.isArchivedOverride,
                        updatedAtEpochMillis = overrideDto.updatedAtEpochMillis
                    )
                }
            }
            if (overridesToUpsert.isNotEmpty()) {
                customCatalogueDao.upsertOverrides(overridesToUpsert)
                importedOverrides = overridesToUpsert.size
            }

            // 3. Custom mappings
            val existingMappings = if (mode == ImportMode.MERGE) {
                customCatalogueDao.getAllCustomMappings().associateBy { it.id }
            } else {
                emptyMap()
            }
            val mappingsToUpsert = mutableListOf<CustomMappingEntity>()
            for (mappingDto in envelope.catalogue.customMappings) {
                val existing = existingMappings[mappingDto.id]
                if (existing == null || mappingDto.updatedAtEpochMillis >= existing.updatedAtEpochMillis) {
                    mappingsToUpsert += CustomMappingEntity(
                        id = mappingDto.id,
                        exerciseId = mappingDto.exerciseId,
                        variantId = mappingDto.variantId,
                        muscleRegionId = mappingDto.muscleRegionId,
                        contributionLevel = mappingDto.contributionLevel,
                        role = mappingDto.role,
                        confidence = mappingDto.confidence,
                        rationale = mappingDto.rationale,
                        conditions = mappingDto.conditions,
                        revision = mappingDto.revision,
                        updatedAtEpochMillis = mappingDto.updatedAtEpochMillis
                    )
                }
            }
            if (mappingsToUpsert.isNotEmpty()) {
                customCatalogueDao.upsertCustomMappings(mappingsToUpsert)
                importedCustomMappings = mappingsToUpsert.size
            }

            // 4. User tags
            val existingTagsByKey = if (mode == ImportMode.MERGE) {
                customCatalogueDao.getAllUserTags()
                    .associateBy { it.exerciseId to it.tagNormalized }
            } else {
                emptyMap()
            }
            val existingTagIds = if (mode == ImportMode.MERGE) {
                existingTagsByKey.values.map { it.id }.toSet()
            } else {
                emptySet()
            }
            val tagsToUpsert = mutableListOf<UserTagEntity>()
            val seenTagKeys = existingTagsByKey.keys.toMutableSet()
            for (tagDto in envelope.catalogue.userTags) {
                val normalized = tagDto.tag.trim().lowercase()
                val key = tagDto.exerciseId to normalized
                if (normalized.isNotEmpty() && key !in seenTagKeys && tagDto.id !in existingTagIds) {
                    seenTagKeys += key
                    tagsToUpsert += UserTagEntity(
                        id = tagDto.id,
                        exerciseId = tagDto.exerciseId,
                        tag = tagDto.tag.trim(),
                        tagNormalized = normalized,
                        createdAtEpochMillis = tagDto.createdAtEpochMillis
                    )
                }
            }
            if (tagsToUpsert.isNotEmpty()) {
                customCatalogueDao.upsertUserTags(tagsToUpsert)
                importedUserTags = tagsToUpsert.size
            }

            // 5. User exercise states (favorites, personal notes, last performed)
            val existingStates = if (mode == ImportMode.MERGE) {
                exerciseDao.getAllUserExerciseStates().associateBy { it.exerciseId }
            } else {
                emptyMap()
            }
            val statesToUpsert = mutableListOf<UserExerciseStateEntity>()
            for (stateDto in envelope.catalogue.exerciseStates) {
                val existing = existingStates[stateDto.exerciseId]
                val mergedState = if (existing == null) {
                    UserExerciseStateEntity(
                        exerciseId = stateDto.exerciseId,
                        isFavorite = stateDto.isFavorite,
                        userNotes = stateDto.userNotes,
                        lastPerformedEpochMillis = stateDto.lastPerformedEpochMillis
                    )
                } else {
                    UserExerciseStateEntity(
                        exerciseId = stateDto.exerciseId,
                        isFavorite = existing.isFavorite || stateDto.isFavorite,
                        userNotes = existing.userNotes.ifBlank { stateDto.userNotes },
                        lastPerformedEpochMillis = listOfNotNull(
                            existing.lastPerformedEpochMillis,
                            stateDto.lastPerformedEpochMillis
                        ).maxOrNull()
                    )
                }
                statesToUpsert += mergedState
            }
            if (statesToUpsert.isNotEmpty()) {
                exerciseDao.upsertUserExerciseStates(statesToUpsert)
                importedExerciseStates = statesToUpsert.size
            }

            // 6. Workout sessions, entries, performed sets, set segments
            val existingSessionIds = if (mode == ImportMode.MERGE) {
                workoutDao.getAllSessionIds().toSet()
            } else {
                emptySet()
            }
            for (sessionDto in envelope.workouts) {
                if (sessionDto.status.equals(WorkoutSessionStatus.ABANDONED.name, ignoreCase = true) ||
                    sessionDto.id in existingSessionIds
                ) {
                    skippedSessions += 1
                    continue
                }
                insertWorkoutSessionDto(sessionDto)
                importedSessions += 1
            }

            // 7. Deterministically rebuild derived last_performed_epoch_millis from completed sessions
            rebuildLastPerformedTimestamps()
        }

        val preferencesRestored = if (mode == ImportMode.REPLACE_USER_DATA) {
            userPreferencesRepository.replacePreferences(
                UserPreferences(
                    weightUnit = WeightUnit.entries.firstOrNull {
                        it.name.equals(envelope.preferences.weightUnit, ignoreCase = true)
                    } ?: WeightUnit.KG,
                    themeMode = ThemeMode.entries.firstOrNull {
                        it.name.equals(envelope.preferences.themeMode, ignoreCase = true)
                    } ?: ThemeMode.SYSTEM,
                    includeWarmupsInExposure = envelope.preferences.includeWarmupsInExposure,
                    warmupExposureWeight = envelope.preferences.warmupExposureWeight,
                    heatmapScaleMode = HeatmapScaleMode.entries.firstOrNull {
                        it.name.equals(envelope.preferences.heatmapScaleMode, ignoreCase = true)
                    } ?: HeatmapScaleMode.RELATIVE_TO_PERIOD,
                    userBodyweightKg = envelope.preferences.userBodyweightKg
                )
            )
            true
        } else {
            false
        }

        BackupImportReport(
            mode = mode,
            importedSessions = importedSessions,
            skippedSessions = skippedSessions,
            importedCustomExercises = importedCustomExercises,
            skippedCustomExercises = skippedCustomExercises,
            importedOverrides = importedOverrides,
            importedCustomMappings = importedCustomMappings,
            importedUserTags = importedUserTags,
            importedExerciseStates = importedExerciseStates,
            preferencesRestored = preferencesRestored,
            recoverySnapshotCreated = snapshotCreated,
            warnings = warnings
        )
    }

    private suspend fun clearUserOwnedDatabaseData() {
        workoutDao.deleteAllSessions()
        exerciseDao.deleteAllUserExerciseStates()
        exerciseDao.deleteAllCustomExercises()
        customCatalogueDao.deleteAllOverrides()
        customCatalogueDao.deleteAllCustomMappings()
        customCatalogueDao.deleteAllUserTags()
    }

    private suspend fun insertCustomExerciseDto(
        dto: BackupCustomExerciseDto,
        validEquipmentIds: Set<String>,
        validPatternIds: Set<String>,
        validCategoryIds: Set<String>,
        warnings: MutableList<String>
    ) {
        exerciseDao.upsertExercise(
            ExerciseEntity(
                id = dto.id,
                slug = dto.slug,
                name = dto.name,
                description = dto.description,
                instructions = dto.instructions,
                formMistakes = dto.formMistakes,
                safetyNotes = dto.safetyNotes,
                difficulty = dto.difficulty,
                unilateralMode = dto.unilateralMode,
                isBodyweight = dto.isBodyweight,
                isTimed = dto.isTimed,
                isCustom = true,
                source = dto.source.ifBlank { "user_custom" },
                revision = dto.revision,
                isArchived = dto.isArchived
            )
        )

        if (dto.aliases.isNotEmpty()) {
            exerciseDao.insertAliases(
                dto.aliases.distinct().map { alias ->
                    ExerciseAliasEntity(
                        exerciseId = dto.id,
                        alias = alias,
                        aliasNormalized = alias.trim().lowercase()
                    )
                }
            )
        }

        val (validEq, missingEq) = dto.equipmentIds.distinct().partition { it in validEquipmentIds }
        if (missingEq.isNotEmpty()) {
            warnings += "Custom exercise '${dto.name}' skipped unknown equipment IDs: ${missingEq.joinToString(", ")}."
        }
        if (validEq.isNotEmpty()) {
            exerciseDao.insertEquipmentCrossRefs(
                validEq.map { ExerciseEquipmentCrossRef(exerciseId = dto.id, equipmentId = it) }
            )
        }

        val (validPat, missingPat) = dto.movementPatternIds.distinct().partition { it in validPatternIds }
        if (missingPat.isNotEmpty()) {
            warnings += "Custom exercise '${dto.name}' skipped unknown movement patterns: ${missingPat.joinToString(", ")}."
        }
        if (validPat.isNotEmpty()) {
            exerciseDao.insertMovementPatternCrossRefs(
                validPat.map {
                    ExerciseMovementPatternCrossRef(exerciseId = dto.id, movementPatternId = it)
                }
            )
        }

        val (validCat, missingCat) = dto.categoryIds.distinct().partition { it in validCategoryIds }
        if (missingCat.isNotEmpty()) {
            warnings += "Custom exercise '${dto.name}' skipped unknown categories: ${missingCat.joinToString(", ")}."
        }
        if (validCat.isNotEmpty()) {
            exerciseDao.insertCategoryCrossRefs(
                validCat.map { ExerciseCategoryCrossRef(exerciseId = dto.id, categoryId = it) }
            )
        }

        if (dto.variants.isNotEmpty()) {
            exerciseDao.upsertVariants(
                dto.variants.map { variant ->
                    ExerciseVariantEntity(
                        id = variant.id,
                        exerciseId = dto.id,
                        name = variant.name,
                        setupNotes = variant.setupNotes,
                        revision = variant.revision
                    )
                }
            )
        }
    }

    private suspend fun insertWorkoutSessionDto(sessionDto: BackupWorkoutSessionDto) {
        workoutDao.upsertSession(
            WorkoutSessionEntity(
                id = sessionDto.id,
                name = sessionDto.name,
                startedAtEpochMillis = sessionDto.startedAtEpochMillis,
                endedAtEpochMillis = sessionDto.endedAtEpochMillis,
                localDateIso = sessionDto.localDateIso,
                timezoneId = sessionDto.timezoneId,
                status = sessionDto.status.uppercase(),
                notes = sessionDto.notes,
                templateId = sessionDto.templateId
            )
        )

        val entries = sessionDto.entries.map { entryDto ->
            WorkoutExerciseEntryEntity(
                id = entryDto.id,
                workoutSessionId = sessionDto.id,
                exerciseId = entryDto.exerciseId,
                exerciseNameSnapshot = entryDto.exerciseNameSnapshot,
                position = entryDto.position,
                variantId = entryDto.variantId,
                variantNameSnapshot = entryDto.variantNameSnapshot,
                setupNotes = entryDto.setupNotes,
                restTargetSeconds = entryDto.restTargetSeconds,
                notes = entryDto.notes,
                mappingRevisionSnapshot = entryDto.mappingRevisionSnapshot,
                isBodyweight = entryDto.isBodyweight,
                isTimed = entryDto.isTimed
            )
        }
        if (entries.isNotEmpty()) {
            workoutDao.upsertEntries(entries)
        }

        val sets = sessionDto.entries.flatMap { entryDto ->
            entryDto.sets.map { setDto ->
                PerformedSetEntity(
                    id = setDto.id,
                    workoutExerciseEntryId = entryDto.id,
                    setNumber = setDto.setNumber,
                    setType = setDto.setType.uppercase(),
                    isCompleted = setDto.isCompleted,
                    rpe = setDto.rpe,
                    rir = setDto.rir,
                    isFailure = setDto.isFailure,
                    restSecondsAfter = setDto.restSecondsAfter,
                    notes = setDto.notes,
                    completedAtEpochMillis = setDto.completedAtEpochMillis
                )
            }
        }
        if (sets.isNotEmpty()) {
            workoutDao.upsertSets(sets)
        }

        val segments = sessionDto.entries.flatMap { entryDto ->
            entryDto.sets.flatMap { setDto ->
                setDto.segments.map { segmentDto ->
                    SetSegmentEntity(
                        id = segmentDto.id,
                        performedSetId = setDto.id,
                        segmentIndex = segmentDto.segmentIndex,
                        loadKg = segmentDto.loadKg,
                        loadKind = segmentDto.loadKind.uppercase(),
                        reps = segmentDto.reps,
                        durationSeconds = segmentDto.durationSeconds,
                        distanceMeters = segmentDto.distanceMeters,
                        assistanceKg = segmentDto.assistanceKg,
                        side = segmentDto.side.uppercase(),
                        notes = segmentDto.notes
                    )
                }
            }
        }
        if (segments.isNotEmpty()) {
            workoutDao.upsertSegments(segments)
        }
    }

    private suspend fun rebuildLastPerformedTimestamps() {
        val allSessions = workoutDao.getAllSessionsWithEntries()
        val latestByExercise = mutableMapOf<String, Long>()
        allSessions
            .filter { it.session.status == WorkoutSessionStatus.COMPLETED.name }
            .forEach { sessionWithEntries ->
                val performedAt = sessionWithEntries.session.endedAtEpochMillis
                    ?: sessionWithEntries.session.startedAtEpochMillis
                sessionWithEntries.entries.forEach { entry ->
                    val current = latestByExercise[entry.entry.exerciseId]
                    if (current == null || performedAt > current) {
                        latestByExercise[entry.entry.exerciseId] = performedAt
                    }
                }
            }

        val statesToUpdate = latestByExercise.map { (exerciseId, timestamp) ->
            val existing = exerciseDao.getUserExerciseState(exerciseId)
            existing?.copy(
                lastPerformedEpochMillis = maxOf(
                    existing.lastPerformedEpochMillis ?: 0L,
                    timestamp
                )
            ) ?: UserExerciseStateEntity(
                exerciseId = exerciseId,
                lastPerformedEpochMillis = timestamp
            )
        }
        if (statesToUpdate.isNotEmpty()) {
            exerciseDao.upsertUserExerciseStates(statesToUpdate)
        }
    }

    private fun recoverySnapshotFile(): File =
        File(File(context.filesDir, "backup_recovery"), "pre_restore_snapshot.json")

    @Suppress("DEPRECATION")
    private fun resolveAppVersionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0.0" }
}
