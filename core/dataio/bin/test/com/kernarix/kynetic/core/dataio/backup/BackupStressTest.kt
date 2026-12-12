package com.kernarix.kynetic.core.dataio.backup

import com.kernarix.kynetic.core.dataio.BackupFormatSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureTimeMillis

class BackupStressTest {

    @Test
    fun serializeValidateAndParse100SessionsAnd2500SegmentsSucceeds() {
        val sessions = (0 until 100).map { sIdx ->
            val entries = (0 until 5).map { eIdx ->
                val sets = (0 until 4).map { setIdx ->
                    val segments = if (setIdx == 3) {
                        listOf(
                            BackupSetSegmentDto(
                                id = "seg_${sIdx}_${eIdx}_${setIdx}_0",
                                segmentIndex = 0,
                                loadKg = 80.0,
                                loadKind = "EXTERNAL_LOAD",
                                reps = 8
                            ),
                            BackupSetSegmentDto(
                                id = "seg_${sIdx}_${eIdx}_${setIdx}_1",
                                segmentIndex = 1,
                                loadKg = 60.0,
                                loadKind = "EXTERNAL_LOAD",
                                reps = 6
                            )
                        )
                    } else {
                        listOf(
                            BackupSetSegmentDto(
                                id = "seg_${sIdx}_${eIdx}_${setIdx}_0",
                                segmentIndex = 0,
                                loadKg = 80.0,
                                loadKind = "EXTERNAL_LOAD",
                                reps = 8
                            )
                        )
                    }
                    BackupPerformedSetDto(
                        id = "set_${sIdx}_${eIdx}_$setIdx",
                        setNumber = setIdx + 1,
                        setType = if (setIdx == 3) "DROP" else "WORKING",
                        isCompleted = true,
                        segments = segments
                    )
                }
                BackupWorkoutEntryDto(
                    id = "entry_${sIdx}_$eIdx",
                    exerciseId = "barbell_bench_press",
                    exerciseNameSnapshot = "Barbell Bench Press",
                    position = eIdx,
                    mappingRevisionSnapshot = 1,
                    sets = sets
                )
            }
            BackupWorkoutSessionDto(
                id = "session_$sIdx",
                name = "Workout $sIdx",
                startedAtEpochMillis = 1_760_000_000_000L + sIdx * 100_000L,
                endedAtEpochMillis = 1_760_000_000_000L + sIdx * 100_000L + 3_600_000L,
                localDateIso = "2026-11-%02d".format((sIdx % 30) + 1),
                timezoneId = "UTC",
                status = "COMPLETED",
                entries = entries
            )
        }

        val customExercises = (1..10).map { idx ->
            BackupCustomExerciseDto(
                id = "custom_ex_$idx",
                slug = "custom-ex-$idx",
                name = "Custom Exercise $idx"
            )
        }
        val customMappings = (1..10).map { idx ->
            BackupCustomMappingDto(
                id = "cmap_$idx",
                exerciseId = "custom_ex_$idx",
                muscleRegionId = "pec_sternal",
                contributionLevel = 4,
                role = "prime_mover",
                confidence = "HIGH",
                updatedAtEpochMillis = 1_765_000_000_000L
            )
        }

        val envelope = BackupEnvelopeDto(
            format = BackupFormatSpec.FORMAT_IDENTIFIER,
            schemaVersion = BackupFormatSpec.CURRENT_SCHEMA_VERSION,
            appVersion = "1.0.0",
            catalogueVersion = "1.0.0",
            exportedAtEpochMillis = 1_765_300_000_000L,
            exportedAtIso = "2026-12-10T12:00:00Z",
            catalogue = BackupCatalogueDto(
                customExercises = customExercises,
                customMappings = customMappings
            ),
            workouts = sessions
        )

        val validator = BackupValidator()
        lateinit var rawJson: String
        lateinit var result: BackupValidationResult

        val elapsedMs = measureTimeMillis {
            rawJson = BackupSerializer.encode(envelope)
            result = validator.validate(
                rawJson = rawJson,
                knownMuscleIds = setOf("pec_sternal"),
                knownBuiltInExerciseIds = setOf("barbell_bench_press")
            )
        }

        assertTrue("Expected backup round-trip validation to succeed: ${result.errors}", result.isValid)
        val summary = result.summary
        assertNotNull(summary)
        assertEquals(100, summary!!.sessionCount)
        assertEquals(500, summary.entryCount)
        assertEquals(2000, summary.setCount)
        assertEquals(2500, summary.segmentCount)
        assertEquals(10, summary.customExerciseCount)
        assertEquals(10, summary.customMappingCount)
        assertTrue("Expected large backup encode/decode/validate under 5s, took ${elapsedMs}ms", elapsedMs < 5_000L)
    }
}
