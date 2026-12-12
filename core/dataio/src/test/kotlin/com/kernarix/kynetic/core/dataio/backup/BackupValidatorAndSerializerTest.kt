package com.kernarix.kynetic.core.dataio.backup

import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorAndSerializerTest {

    private val validator = BackupValidator()

    @Test
    fun roundTripSerializeAndValidateSucceedsWithExactCounts() {
        val envelope = sampleEnvelope()
        val raw = BackupSerializer.encode(envelope)

        // Pretty-printed UTF-8 JSON contains newlines and indentation
        assertTrue(raw.contains("\n"))
        assertTrue(raw.contains("\"format\": \"${BackupFormatSpec.FORMAT_IDENTIFIER}\""))

        val result = validator.validate(
            rawJson = raw,
            knownMuscleIds = setOf("pec_clavicular", "triceps_lateral"),
            knownBuiltInExerciseIds = setOf("barbell_bench_press")
        )

        assertTrue("Expected valid backup, errors=${result.errors}", result.isValid)
        assertTrue(result.errors.isEmpty())
        assertEquals(envelope, result.envelope)

        val summary = result.summary
        assertNotNull(summary)
        assertEquals(1, summary!!.sessionCount)
        assertEquals(1, summary.entryCount)
        assertEquals(1, summary.setCount)
        assertEquals(2, summary.segmentCount)
        assertEquals(1, summary.customExerciseCount)
        assertEquals(1, summary.overrideCount)
        assertEquals(1, summary.customMappingCount)
        assertEquals(1, summary.favoriteCount)
        assertEquals(1, summary.userTagCount)
    }

    @Test
    fun malformedJsonFailsSafely() {
        val result = validator.validate("{ not valid json")
        assertFalse(result.isValid)
        assertNull(result.envelope)
        assertTrue(result.errors.first().contains("Malformed JSON"))
    }

    @Test
    fun emptyInputFailsSafely() {
        val result = validator.validate("   ")
        assertFalse(result.isValid)
        assertNull(result.envelope)
        assertTrue(result.errors.first().contains("empty", ignoreCase = true))
    }

    @Test
    fun futureSchemaVersionFailsSafely() {
        val futureJson = BackupSerializer.encode(
            sampleEnvelope().copy(schemaVersion = BackupFormatSpec.CURRENT_SCHEMA_VERSION + 5)
        )
        val result = validator.validate(futureJson)
        assertFalse(result.isValid)
        assertNull(result.envelope)
        assertTrue(result.errors.first().contains("newer than this app supports"))
    }

    @Test
    fun wrongFormatIdentifierFailsSafely() {
        val wrongFormat = BackupSerializer.encode(
            sampleEnvelope().copy(format = "other-app-backup")
        )
        val result = validator.validate(wrongFormat)
        assertFalse(result.isValid)
        assertNull(result.envelope)
        assertTrue(result.errors.first().contains("Unsupported backup format"))
    }

    @Test
    fun duplicateIdsAndNegativeLoadFailValidation() {
        val badEnvelope = sampleEnvelope().let { env ->
            val firstSession = env.workouts.first()
            env.copy(
                workouts = listOf(
                    firstSession,
                    firstSession.copy(
                        entries = firstSession.entries.map { entry ->
                            entry.copy(
                                sets = entry.sets.map { set ->
                                    set.copy(
                                        segments = set.segments.map { seg ->
                                            seg.copy(loadKg = -10.0)
                                        }
                                    )
                                }
                            )
                        }
                    )
                )
            )
        }
        val raw = BackupSerializer.encode(badEnvelope)
        val result = validator.validate(raw)

        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Duplicate workout session id") })
        assertTrue(result.errors.any { it.contains("invalid loadKg") })
    }

    @Test
    fun unknownMuscleInCustomMappingFailsWhenKnownMusclesProvided() {
        val badMappingEnvelope = sampleEnvelope().let { env ->
            env.copy(
                catalogue = env.catalogue.copy(
                    customMappings = env.catalogue.customMappings.map {
                        it.copy(muscleRegionId = "non_existent_muscle")
                    }
                )
            )
        }
        val raw = BackupSerializer.encode(badMappingEnvelope)
        val result = validator.validate(
            rawJson = raw,
            knownMuscleIds = setOf("pec_clavicular"),
            knownBuiltInExerciseIds = setOf("barbell_bench_press")
        )

        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("unknown muscle 'non_existent_muscle'") })
    }

    private fun sampleEnvelope(): BackupEnvelopeDto = BackupEnvelopeDto(
        appVersion = "1.0.0",
        catalogueVersion = "1.0.0",
        exportedAtEpochMillis = 1_765_300_000_000L,
        exportedAtIso = "2026-12-09T18:00:00Z",
        preferences = BackupPreferencesDto(
            weightUnit = "LB",
            themeMode = "DARK",
            includeWarmupsInExposure = true,
            warmupExposureWeight = 0.25,
            heatmapScaleMode = "CONSISTENT_THRESHOLD",
            userBodyweightKg = 78.5
        ),
        catalogue = BackupCatalogueDto(
            customExercises = listOf(
                BackupCustomExerciseDto(
                    id = "custom_landmine_press",
                    slug = "custom-landmine-press",
                    name = "Custom Landmine Press",
                    aliases = listOf("Angled Press"),
                    description = "Single-arm angled pressing movement.",
                    instructions = listOf("Brace core", "Press smoothly"),
                    equipmentIds = listOf("barbell"),
                    movementPatternIds = listOf("horizontal_push"),
                    categoryIds = listOf("strength"),
                    difficulty = "INTERMEDIATE",
                    unilateralMode = "UNILATERAL",
                    variants = listOf(
                        BackupExerciseVariantDto(
                            id = "var_kneeling",
                            exerciseId = "custom_landmine_press",
                            name = "Half-Kneeling",
                            setupNotes = "Inside knee down"
                        )
                    )
                )
            ),
            exerciseOverrides = listOf(
                BackupExerciseOverrideDto(
                    exerciseId = "barbell_bench_press",
                    customName = "Paused Barbell Bench",
                    customNotes = "Pause 1s on chest",
                    updatedAtEpochMillis = 1_765_200_000_000L
                )
            ),
            customMappings = listOf(
                BackupCustomMappingDto(
                    id = "cmap_1",
                    exerciseId = "custom_landmine_press",
                    variantId = null,
                    muscleRegionId = "pec_clavicular",
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "MEDIUM",
                    rationale = "Upper chest drive on angled path",
                    updatedAtEpochMillis = 1_765_200_000_000L
                )
            ),
            exerciseStates = listOf(
                BackupUserExerciseStateDto(
                    exerciseId = "barbell_bench_press",
                    isFavorite = true,
                    userNotes = "Grip pinky on ring",
                    lastPerformedEpochMillis = 1_765_250_000_000L
                )
            ),
            userTags = listOf(
                BackupUserTagDto(
                    id = "tag_1",
                    exerciseId = "barbell_bench_press",
                    tag = "Push A",
                    createdAtEpochMillis = 1_765_200_000_000L
                )
            )
        ),
        workouts = listOf(
            BackupWorkoutSessionDto(
                id = "session_1",
                name = "Upper Strength",
                startedAtEpochMillis = 1_765_245_000_000L,
                endedAtEpochMillis = 1_765_250_000_000L,
                localDateIso = "2026-12-09",
                timezoneId = "UTC",
                status = "COMPLETED",
                notes = "Felt strong",
                entries = listOf(
                    BackupWorkoutEntryDto(
                        id = "entry_1",
                        exerciseId = "custom_landmine_press",
                        exerciseNameSnapshot = "Custom Landmine Press",
                        position = 0,
                        variantId = "var_kneeling",
                        variantNameSnapshot = "Half-Kneeling",
                        mappingRevisionSnapshot = 1,
                        sets = listOf(
                            BackupPerformedSetDto(
                                id = "set_1",
                                setNumber = 1,
                                setType = "DROP",
                                isCompleted = true,
                                rpe = 8.5,
                                restSecondsAfter = 90,
                                completedAtEpochMillis = 1_765_248_000_000L,
                                segments = listOf(
                                    BackupSetSegmentDto(
                                        id = "seg_1",
                                        segmentIndex = 0,
                                        loadKg = 40.0,
                                        loadKind = "EXTERNAL_LOAD",
                                        reps = 8,
                                        side = "LEFT"
                                    ),
                                    BackupSetSegmentDto(
                                        id = "seg_2",
                                        segmentIndex = 1,
                                        loadKg = 30.0,
                                        loadKind = "EXTERNAL_LOAD",
                                        reps = 6,
                                        side = "LEFT"
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )
    )
}
