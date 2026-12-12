package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.ExposureCalculationConfig
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorsTest {

    private val chestMuscle = sampleMuscle("pec_sternal", "Mid Chest")
    private val triMuscle = sampleMuscle("triceps_lateral_head", "Triceps Lateral")
    private val deltMuscle = sampleMuscle("delt_anterior", "Front Delt")
    private val latMuscle = sampleMuscle("lats_upper", "Upper Lats")

    private val allMuscles = listOf(chestMuscle, triMuscle, deltMuscle, latMuscle)

    @Test
    fun dateRangePresetsAndPreviousEquivalentPeriodAreDeterministic() {
        val day = DateRangeHelper.forPreset(DateRangePreset.DAY, "2026-12-11")
        assertEquals("2026-12-11", day.startLocalDateIso)
        assertEquals("2026-12-11", day.endLocalDateIso)
        val prevDay = DateRangeHelper.previousEquivalentPeriod(day)
        assertEquals("2026-12-10", prevDay.startLocalDateIso)
        assertEquals("2026-12-10", prevDay.endLocalDateIso)

        val week = DateRangeHelper.forPreset(DateRangePreset.WEEK, "2026-12-11")
        assertEquals("2026-12-05", week.startLocalDateIso)
        assertEquals("2026-12-11", week.endLocalDateIso)
        val prevWeek = DateRangeHelper.previousEquivalentPeriod(week)
        assertEquals("2026-11-28", prevWeek.startLocalDateIso)
        assertEquals("2026-12-04", prevWeek.endLocalDateIso)

        val custom = DateRangeHelper.normalizeCustomRange("2026-12-11", "2026-12-09")
        assertEquals("2026-12-09", custom.startLocalDateIso)
        assertEquals("2026-12-11", custom.endLocalDateIso)
    }

    @Test
    fun dropSetCountsAsOneLogicalSetEquivalentAndWarmupsRespectPreference() {
        val mappings = mapOf(
            "bench" to listOf(
                sampleMapping("bench", null, "pec_sternal", ContributionLevel.PRIME_MOVER),
                sampleMapping("bench", null, "delt_anterior", ContributionLevel.MODERATE_CONTRIBUTOR),
                sampleMapping("bench", null, "triceps_lateral_head", ContributionLevel.STABILIZER)
            )
        )
        val warmupSet = PerformedSet(
            id = "s-warm",
            workoutExerciseEntryId = "e1",
            setNumber = 1,
            setType = SetType.WARMUP,
            isCompleted = true,
            segments = listOf(
                SetSegment("seg-w", "s-warm", 0, 40.0, LoadKind.EXTERNAL_LOAD, 10)
            )
        )
        val dropSet = PerformedSet(
            id = "s-drop",
            workoutExerciseEntryId = "e1",
            setNumber = 2,
            setType = SetType.DROP,
            isCompleted = true,
            segments = listOf(
                SetSegment("seg-1", "s-drop", 0, 100.0, LoadKind.EXTERNAL_LOAD, 8),
                SetSegment("seg-2", "s-drop", 1, 80.0, LoadKind.EXTERNAL_LOAD, 6),
                SetSegment("seg-3", "s-drop", 2, 60.0, LoadKind.EXTERNAL_LOAD, 8)
            )
        )
        val incompleteSet = PerformedSet(
            id = "s-inc",
            workoutExerciseEntryId = "e1",
            setNumber = 3,
            setType = SetType.WORKING,
            isCompleted = false,
            segments = listOf(
                SetSegment("seg-inc", "s-inc", 0, 100.0, LoadKind.EXTERNAL_LOAD, 8)
            )
        )
        val session = completedSession(
            id = "w1",
            dateIso = "2026-12-11",
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "e1",
                    workoutSessionId = "w1",
                    exerciseId = "bench",
                    exerciseNameSnapshot = "Bench Press",
                    position = 0,
                    sets = listOf(warmupSet, dropSet, incompleteSet)
                )
            )
        )
        val range = AnalyticsDateRange(DateRangePreset.DAY, "2026-12-11", "2026-12-11")

        // Default: warmups excluded, drop set = 1 logical set
        val defaultSummary = MuscleExposureCalculator.calculate(
            range = range,
            sessions = listOf(session),
            muscles = allMuscles,
            mappingsByExercise = mappings,
            config = ExposureCalculationConfig(includeWarmups = false)
        )
        assertEquals(1, defaultSummary.totalContributingWorkingSets)
        assertEquals(1.0, defaultSummary.muscles.first { it.muscle.id == "pec_sternal" }.rawExposureScore, 0.001)
        assertEquals(0.5, defaultSummary.muscles.first { it.muscle.id == "delt_anterior" }.rawExposureScore, 0.001)
        assertEquals(0.25, defaultSummary.muscles.first { it.muscle.id == "triceps_lateral_head" }.rawExposureScore, 0.001)
        assertEquals(0.0, defaultSummary.muscles.first { it.muscle.id == "lats_upper" }.rawExposureScore, 0.001)
        assertEquals(ExposureBand.VERY_HIGH, defaultSummary.muscles.first { it.muscle.id == "pec_sternal" }.exposureBand)
        assertEquals(ExposureBand.NONE, defaultSummary.muscles.first { it.muscle.id == "lats_upper" }.exposureBand)

        // Include warmups at 0.25 weight -> 1.0 + 0.25 = 1.25 for prime mover
        val warmupIncluded = MuscleExposureCalculator.calculate(
            range = range,
            sessions = listOf(session),
            muscles = allMuscles,
            mappingsByExercise = mappings,
            config = ExposureCalculationConfig(includeWarmups = true, warmupWeight = 0.25)
        )
        assertEquals(2, warmupIncluded.totalContributingWorkingSets)
        assertEquals(1.25, warmupIncluded.muscles.first { it.muscle.id == "pec_sternal" }.rawExposureScore, 0.001)
    }

    @Test
    fun unilateralSetsDoNotDoubleCountAgainstBilateralSets() {
        val mappings = mapOf(
            "row" to listOf(sampleMapping("row", null, "lats_upper", ContributionLevel.PRIME_MOVER))
        )
        val sets = (1..3).flatMap { idx ->
            listOf(
                PerformedSet(
                    id = "L-$idx",
                    workoutExerciseEntryId = "e1",
                    setNumber = idx * 2 - 1,
                    setType = SetType.WORKING,
                    isCompleted = true,
                    segments = listOf(
                        SetSegment("seg-L-$idx", "L-$idx", 0, 30.0, LoadKind.EXTERNAL_LOAD, 10, side = ExecutionSide.LEFT)
                    )
                ),
                PerformedSet(
                    id = "R-$idx",
                    workoutExerciseEntryId = "e1",
                    setNumber = idx * 2,
                    setType = SetType.WORKING,
                    isCompleted = true,
                    segments = listOf(
                        SetSegment("seg-R-$idx", "R-$idx", 0, 30.0, LoadKind.EXTERNAL_LOAD, 10, side = ExecutionSide.RIGHT)
                    )
                )
            )
        }
        val session = completedSession(
            id = "w1",
            dateIso = "2026-12-11",
            entries = listOf(
                WorkoutExerciseEntry("e1", "w1", "row", "Single-Arm Row", 0, sets = sets)
            )
        )
        val range = AnalyticsDateRange(DateRangePreset.DAY, "2026-12-11", "2026-12-11")
        val summary = MuscleExposureCalculator.calculate(
            range = range,
            sessions = listOf(session),
            muscles = allMuscles,
            mappingsByExercise = mappings,
            config = ExposureCalculationConfig()
        )
        val latSummary = summary.muscles.first { it.muscle.id == "lats_upper" }
        assertEquals(3.0, latSummary.rawExposureScore, 0.001)
        assertEquals(3.0, latSummary.leftExposureScore, 0.001)
        assertEquals(3.0, latSummary.rightExposureScore, 0.001)
    }

    @Test
    fun mappingRevisionSnapshotAndScaleModesAreRespected() {
        val mappings = mapOf(
            "press" to listOf(
                sampleMapping("press", null, "pec_sternal", ContributionLevel.PRIME_MOVER, revision = 1),
                sampleMapping("press", null, "pec_sternal", ContributionLevel.MODERATE_CONTRIBUTOR, revision = 2)
            )
        )
        val session = completedSession(
            id = "w1",
            dateIso = "2026-12-11",
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "e1",
                    workoutSessionId = "w1",
                    exerciseId = "press",
                    exerciseNameSnapshot = "Press",
                    position = 0,
                    mappingRevisionSnapshot = 1,
                    sets = listOf(
                        PerformedSet(
                            id = "s1",
                            workoutExerciseEntryId = "e1",
                            setNumber = 1,
                            setType = SetType.WORKING,
                            isCompleted = true,
                            segments = listOf(SetSegment("seg1", "s1", 0, 80.0, LoadKind.EXTERNAL_LOAD, 8))
                        )
                    )
                )
            )
        )
        val range = AnalyticsDateRange(DateRangePreset.DAY, "2026-12-11", "2026-12-11")

        // Uses rev 1 (PRIME_MOVER = 1.0) rather than rev 2 (0.5)
        val consistentResult = MuscleExposureCalculator.calculate(
            range = range,
            sessions = listOf(session),
            muscles = allMuscles,
            mappingsByExercise = mappings,
            config = ExposureCalculationConfig(heatmapScaleMode = HeatmapScaleMode.CONSISTENT_THRESHOLD)
        )
        val pec = consistentResult.muscles.first { it.muscle.id == "pec_sternal" }
        assertEquals(1.0, pec.rawExposureScore, 0.001)
        // Consistent threshold: 1.0 < 3.0 -> LOW (even though it's the highest muscle in a 1-set session)
        assertEquals(ExposureBand.LOW, pec.exposureBand)
    }

    @Test
    fun volumeLoadFrequencyAndPersonalRecordsHandleDropSetsAndMixedVariants() {
        val s1 = completedSession(
            id = "w1",
            dateIso = "2026-12-03",
            startedAt = 1_000L,
            endedAt = 4_600_000L,
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "e1",
                    workoutSessionId = "w1",
                    exerciseId = "bench",
                    exerciseNameSnapshot = "Bench Press",
                    position = 0,
                    variantId = null,
                    sets = listOf(
                        PerformedSet(
                            id = "set1",
                            workoutExerciseEntryId = "e1",
                            setNumber = 1,
                            setType = SetType.WORKING,
                            isCompleted = true,
                            restSecondsAfter = 90,
                            segments = listOf(SetSegment("g1", "set1", 0, 80.0, LoadKind.EXTERNAL_LOAD, 8))
                        )
                    )
                )
            )
        )
        val s2 = completedSession(
            id = "w2",
            dateIso = "2026-12-10",
            startedAt = 10_000_000L,
            endedAt = 13_600_000L,
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "e2",
                    workoutSessionId = "w2",
                    exerciseId = "bench",
                    exerciseNameSnapshot = "Bench Press",
                    position = 0,
                    variantId = "paused",
                    variantNameSnapshot = "Paused",
                    sets = listOf(
                        PerformedSet(
                            id = "set2",
                            workoutExerciseEntryId = "e2",
                            setNumber = 1,
                            setType = SetType.DROP,
                            isCompleted = true,
                            restSecondsAfter = 120,
                            segments = listOf(
                                SetSegment("g2", "set2", 0, 100.0, LoadKind.EXTERNAL_LOAD, 5),
                                SetSegment("g3", "set2", 1, 70.0, LoadKind.EXTERNAL_LOAD, 6)
                            )
                        ),
                        PerformedSet(
                            id = "set3",
                            workoutExerciseEntryId = "e2",
                            setNumber = 2,
                            setType = SetType.BODYWEIGHT,
                            isCompleted = true,
                            segments = listOf(
                                SetSegment("g4", "set3", 0, null, LoadKind.BODYWEIGHT, 12)
                            )
                        )
                    )
                )
            )
        )

        val currentRange = AnalyticsDateRange(DateRangePreset.WEEK, "2026-12-05", "2026-12-11")
        val comparison = TrainingFrequencyCalculator.comparePeriods(currentRange, listOf(s1, s2))

        // Current period (s2): 100*5 + 70*6 = 920 kg external volume; bodyweight set excluded from external volume
        assertEquals(920.0, comparison.current.externalVolumeKg, 0.001)
        assertEquals(2, comparison.current.workingSetCount)
        assertEquals(23, comparison.current.totalReps)
        assertTrue(comparison.current.hasNonExternalSegments)
        assertEquals(120, comparison.current.averageRestSeconds)

        // Previous period (s1): 80*8 = 640 kg
        assertEquals(640.0, comparison.previous.externalVolumeKg, 0.001)
        assertFalse(comparison.previous.hasNonExternalSegments)
        assertEquals(280.0, comparison.externalVolumeKgDelta, 0.001)

        // PRs & mixed-variant flag
        val prs = PersonalRecordCalculator.computeForExercise("bench", listOf(s1, s2))!!
        assertEquals(100.0, prs.maxLoadKg ?: 0.0, 0.001)
        assertEquals(5, prs.bestRepsAtMaxLoad)
        assertEquals("Paused", prs.maxLoadVariantName)
        assertTrue(prs.hasMixedVariants)
        assertEquals(116.67, prs.estimatedOneRmKg ?: 0.0, 0.01)
        assertEquals(2, prs.trendPoints.size)
        assertNull(PersonalRecordCalculator.estimatedOneRmKg(60.0, 15))
    }

    private fun sampleMuscle(id: String, common: String) = Muscle(
        id = id,
        parentId = null,
        bodyRegionId = "upper",
        muscleGroupId = "group",
        name = common,
        commonName = common,
        anatomicalLevel = AnatomicalLevel.HEAD,
        sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
        depthLayer = MuscleDepthLayer.SUPERFICIAL,
        description = "",
        functionTags = emptyList(),
        isVisibleIn3D = true,
        meshNodeIds = emptyList(),
        source = "pilot",
        confidenceNotes = "",
        revision = 1
    )

    private fun sampleMapping(
        exerciseId: String,
        variantId: String?,
        muscleId: String,
        level: ContributionLevel,
        revision: Int = 1
    ) = ExerciseMuscleMapping(
        id = "$exerciseId-$muscleId-$revision",
        exerciseId = exerciseId,
        variantId = variantId,
        muscleRegionId = muscleId,
        contributionLevel = level,
        role = level.name.lowercase(),
        confidence = ConfidenceLevel.HIGH,
        rationale = "Test rationale",
        conditions = emptyList(),
        sourceIds = listOf("s1"),
        reviewStatus = ReviewStatus.PUBLISHED,
        revision = revision
    )

    private fun completedSession(
        id: String,
        dateIso: String,
        startedAt: Long = 1_000L,
        endedAt: Long = 3_601_000L,
        entries: List<WorkoutExerciseEntry>
    ) = WorkoutSession(
        id = id,
        name = "Workout $id",
        startedAtEpochMillis = startedAt,
        endedAtEpochMillis = endedAt,
        localDateIso = dateIso,
        timezoneId = "UTC",
        status = WorkoutSessionStatus.COMPLETED,
        entries = entries
    )
}
