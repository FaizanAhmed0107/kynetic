package com.kernarix.kynetic.core.data.workout

import com.kernarix.kynetic.core.database.entity.ExerciseEntity
import com.kernarix.kynetic.core.database.entity.ExerciseMuscleMappingEntity
import com.kernarix.kynetic.core.database.entity.ExerciseVariantEntity
import com.kernarix.kynetic.core.database.entity.ExerciseWithRelations
import com.kernarix.kynetic.core.database.entity.PerformedSetEntity
import com.kernarix.kynetic.core.database.entity.PerformedSetWithSegments
import com.kernarix.kynetic.core.database.entity.SetSegmentEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryEntity
import com.kernarix.kynetic.core.database.entity.WorkoutExerciseEntryWithSets
import com.kernarix.kynetic.core.database.entity.WorkoutSessionEntity
import com.kernarix.kynetic.core.database.entity.WorkoutSessionWithEntries
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutMappersTest {

    @Test
    fun workoutSessionWithEntriesOrdersEntriesSetsAndSegmentsDeterministically() {
        val sessionEntity = WorkoutSessionEntity(
            id = "s1",
            name = "Upper Pull",
            startedAtEpochMillis = 1_700_000_000_000L,
            endedAtEpochMillis = null,
            localDateIso = "2026-12-11",
            timezoneId = "Asia/Kolkata",
            status = "IN_PROGRESS",
            notes = "Keep elbows tucked"
        )
        val entry2 = WorkoutExerciseEntryWithSets(
            entry = WorkoutExerciseEntryEntity(
                id = "e2",
                workoutSessionId = "s1",
                exerciseId = "dumbbell_curl",
                exerciseNameSnapshot = "Dumbbell Curl",
                position = 1,
                variantId = null,
                variantNameSnapshot = null,
                setupNotes = "",
                restTargetSeconds = 60,
                notes = "",
                mappingRevisionSnapshot = 1,
                isBodyweight = false,
                isTimed = false
            ),
            sets = emptyList()
        )
        val entry1 = WorkoutExerciseEntryWithSets(
            entry = WorkoutExerciseEntryEntity(
                id = "e1",
                workoutSessionId = "s1",
                exerciseId = "lat_pulldown",
                exerciseNameSnapshot = "Lat Pulldown",
                position = 0,
                variantId = "lat_pulldown_supinated",
                variantNameSnapshot = "Underhand",
                setupNotes = "Shoulder-width grip",
                restTargetSeconds = 90,
                notes = "",
                mappingRevisionSnapshot = 2,
                isBodyweight = false,
                isTimed = false
            ),
            sets = listOf(
                PerformedSetWithSegments(
                    set = PerformedSetEntity(
                        id = "set_2",
                        workoutExerciseEntryId = "e1",
                        setNumber = 2,
                        setType = "DROP",
                        isCompleted = true,
                        rpe = 9.0,
                        rir = 1,
                        isFailure = false,
                        restSecondsAfter = 90,
                        notes = "",
                        completedAtEpochMillis = 1_700_000_200_000L
                    ),
                    segments = listOf(
                        SetSegmentEntity(
                            id = "seg_b",
                            performedSetId = "set_2",
                            segmentIndex = 1,
                            loadKg = 45.0,
                            loadKind = "EXTERNAL_LOAD",
                            reps = 6,
                            durationSeconds = null,
                            distanceMeters = null,
                            assistanceKg = null,
                            side = "BOTH",
                            notes = ""
                        ),
                        SetSegmentEntity(
                            id = "seg_a",
                            performedSetId = "set_2",
                            segmentIndex = 0,
                            loadKg = 60.0,
                            loadKind = "EXTERNAL_LOAD",
                            reps = 8,
                            durationSeconds = null,
                            distanceMeters = null,
                            assistanceKg = null,
                            side = "BOTH",
                            notes = ""
                        )
                    )
                ),
                PerformedSetWithSegments(
                    set = PerformedSetEntity(
                        id = "set_1",
                        workoutExerciseEntryId = "e1",
                        setNumber = 1,
                        setType = "WARMUP",
                        isCompleted = true,
                        rpe = null,
                        rir = null,
                        isFailure = false,
                        restSecondsAfter = 60,
                        notes = "",
                        completedAtEpochMillis = 1_700_000_100_000L
                    ),
                    segments = listOf(
                        SetSegmentEntity(
                            id = "seg_w1",
                            performedSetId = "set_1",
                            segmentIndex = 0,
                            loadKg = 35.0,
                            loadKind = "EXTERNAL_LOAD",
                            reps = 10,
                            durationSeconds = null,
                            distanceMeters = null,
                            assistanceKg = null,
                            side = "BOTH",
                            notes = ""
                        )
                    )
                )
            )
        )

        val domain = WorkoutSessionWithEntries(
            session = sessionEntity,
            entries = listOf(entry2, entry1)
        ).toDomain()

        assertEquals(WorkoutSessionStatus.IN_PROGRESS, domain.status)
        assertEquals(listOf("e1", "e2"), domain.entries.map { it.id })
        assertEquals(listOf(1, 2), domain.entries[0].sets.map { it.setNumber })
        assertEquals(SetType.DROP, domain.entries[0].sets[1].setType)
        assertEquals(listOf(60.0, 45.0), domain.entries[0].sets[1].segments.map { it.loadKg })
        assertEquals(LoadKind.EXTERNAL_LOAD, domain.entries[0].sets[1].segments[0].loadKind)
    }

    @Test
    fun resolveMappingRevisionSnapshotIncludesVariantAndMappingRevisions() {
        val exercise = ExerciseWithRelations(
            exercise = ExerciseEntity(
                id = "bench",
                slug = "bench",
                name = "Bench",
                description = "",
                instructions = listOf("Press"),
                formMistakes = emptyList(),
                safetyNotes = emptyList(),
                difficulty = "intermediate",
                unilateralMode = "bilateral",
                isBodyweight = false,
                isTimed = false,
                isCustom = false,
                source = "pilot",
                revision = 1,
                isArchived = false
            ),
            aliases = emptyList(),
            equipment = emptyList(),
            movementPatterns = emptyList(),
            categories = emptyList(),
            variants = listOf(
                ExerciseVariantEntity("v1", "bench", "Close Grip", "", revision = 2),
                ExerciseVariantEntity("v2", "bench", "Wide Grip", "", revision = 5)
            ),
            mappings = listOf(
                ExerciseMuscleMappingEntity(
                    id = "m1",
                    exerciseId = "bench",
                    variantId = null,
                    muscleRegionId = "pec_sternal",
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "high",
                    rationale = "Primary",
                    conditions = emptyList(),
                    sourceIds = listOf("s1"),
                    reviewStatus = "published",
                    revision = 1
                ),
                ExerciseMuscleMappingEntity(
                    id = "m2",
                    exerciseId = "bench",
                    variantId = "v1",
                    muscleRegionId = "triceps_lateral_head",
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "high",
                    rationale = "Close grip",
                    conditions = emptyList(),
                    sourceIds = listOf("s1"),
                    reviewStatus = "published",
                    revision = 3
                ),
                ExerciseMuscleMappingEntity(
                    id = "m3",
                    exerciseId = "bench",
                    variantId = "v2",
                    muscleRegionId = "pec_sternal",
                    contributionLevel = 4,
                    role = "prime_mover",
                    confidence = "high",
                    rationale = "Wide grip",
                    conditions = emptyList(),
                    sourceIds = listOf("s1"),
                    reviewStatus = "published",
                    revision = 9
                )
            ),
            userState = null
        )

        assertEquals(1, resolveMappingRevisionSnapshot(exercise, null))
        assertEquals(3, resolveMappingRevisionSnapshot(exercise, "v1"))
    }
}
