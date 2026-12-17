package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExerciseProgressMetric
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleExposureSummary
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PerformanceTimeframe
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceAnalyticsCalculatorTest {

    @Test
    fun percentChangeHandlesZeroNegativeAndRoundingSafely() {
        assertNull(PerformanceAnalyticsCalculator.percentChange(0.0, 100.0))
        assertNull(PerformanceAnalyticsCalculator.percentChange(-10.0, 50.0))
        assertNull(PerformanceAnalyticsCalculator.percentChange(Double.NaN, 10.0))
        assertEquals(25.0, PerformanceAnalyticsCalculator.percentChange(80.0, 100.0)!!, 0.01)
        assertEquals(-20.0, PerformanceAnalyticsCalculator.percentChange(100.0, 80.0)!!, 0.01)
        assertEquals(0.0, PerformanceAnalyticsCalculator.percentChange(100.0, 100.0)!!, 0.01)
        assertEquals(12.3, PerformanceAnalyticsCalculator.percentChange(100.0, 112.34)!!, 0.01)
    }

    @Test
    fun buildReportComputesPeriodPercentagesExerciseProgressionAndMuscleDeltas() {
        val anchorDate = "2026-12-11"
        // Prior 30d window: 2026-10-13 .. 2026-11-11
        val priorSession = session(
            id = "s-prior",
            dateIso = "2026-11-01",
            startedAt = 1_000L,
            entries = listOf(
                entry(
                    id = "e-prior",
                    sessionId = "s-prior",
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = listOf(
                        externalSet("set-p1", "e-prior", 100.0, 5) // vol 500
                    )
                )
            )
        )
        // Current 30d window: 2026-11-12 .. 2026-12-11
        val currentSession1 = session(
            id = "s-cur-1",
            dateIso = "2026-11-20",
            startedAt = 2_000L,
            entries = listOf(
                entry(
                    id = "e-c1",
                    sessionId = "s-cur-1",
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    sets = listOf(
                        externalSet("set-c1", "e-c1", 80.0, 6) // Est 1RM = 96.0, vol = 480
                    )
                ),
                entry(
                    id = "e-bw-1",
                    sessionId = "s-cur-1",
                    exerciseId = "pullup",
                    exerciseName = "Pull Up",
                    sets = listOf(
                        bodyweightSet("set-bw1", "e-bw-1", 10)
                    )
                )
            )
        )
        val currentSession2 = session(
            id = "s-cur-2",
            dateIso = "2026-12-10",
            startedAt = 3_000L,
            entries = listOf(
                entry(
                    id = "e-c2",
                    sessionId = "s-cur-2",
                    exerciseId = "bench",
                    exerciseName = "Bench Press",
                    variantId = "paused",
                    variantName = "Paused",
                    sets = listOf(
                        externalSet("set-c2", "e-c2", 100.0, 6) // Est 1RM = 120.0 (+25%), vol = 600 (+25%)
                    )
                ),
                entry(
                    id = "e-bw-2",
                    sessionId = "s-cur-2",
                    exerciseId = "pullup",
                    exerciseName = "Pull Up",
                    sets = listOf(
                        bodyweightSet("set-bw2", "e-bw-2", 12) // +20% reps
                    )
                )
            )
        )

        val chest = sampleMuscle("pec_sternal", "Mid Chest")
        val lats = sampleMuscle("lats", "Lats")
        val currentRange = AnalyticsDateRange(DateRangePreset.MONTH, "2026-11-12", "2026-12-11")
        val prevRange = AnalyticsDateRange(DateRangePreset.MONTH, "2026-10-13", "2026-11-11")
        val currentExposure = PeriodMuscleExposureSummary(
            range = currentRange,
            scaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
            includeWarmups = false,
            warmupWeight = 0.25,
            maxMuscleScoreInPeriod = 6.0,
            totalCompletedSessions = 2,
            totalContributingWorkingSets = 4,
            muscles = listOf(
                MuscleExposureSummary(
                    muscle = chest,
                    rawExposureScore = 6.0,
                    leftExposureScore = 6.0,
                    rightExposureScore = 6.0,
                    exposureBand = ExposureBand.VERY_HIGH,
                    leftExposureBand = ExposureBand.VERY_HIGH,
                    rightExposureBand = ExposureBand.VERY_HIGH,
                    contributingSetCount = 2,
                    contributingSessionCount = 2,
                    contributingExercises = emptyList()
                ),
                MuscleExposureSummary(
                    muscle = lats,
                    rawExposureScore = 4.0,
                    leftExposureScore = 4.0,
                    rightExposureScore = 4.0,
                    exposureBand = ExposureBand.HIGH,
                    leftExposureBand = ExposureBand.HIGH,
                    rightExposureBand = ExposureBand.HIGH,
                    contributingSetCount = 2,
                    contributingSessionCount = 2,
                    contributingExercises = emptyList()
                )
            )
        )
        val previousExposure = PeriodMuscleExposureSummary(
            range = prevRange,
            scaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD,
            includeWarmups = false,
            warmupWeight = 0.25,
            maxMuscleScoreInPeriod = 4.0,
            totalCompletedSessions = 1,
            totalContributingWorkingSets = 1,
            muscles = listOf(
                MuscleExposureSummary(
                    muscle = chest,
                    rawExposureScore = 4.0,
                    leftExposureScore = 4.0,
                    rightExposureScore = 4.0,
                    exposureBand = ExposureBand.VERY_HIGH,
                    leftExposureBand = ExposureBand.VERY_HIGH,
                    rightExposureBand = ExposureBand.VERY_HIGH,
                    contributingSetCount = 1,
                    contributingSessionCount = 1,
                    contributingExercises = emptyList()
                )
            )
        )

        val report = PerformanceAnalyticsCalculator.buildReport(
            timeframe = PerformanceTimeframe.THIRTY_DAYS,
            anchorLocalDateIso = anchorDate,
            allSessions = listOf(priorSession, currentSession1, currentSession2),
            includeWarmups = false,
            currentExposure = currentExposure,
            previousExposure = previousExposure
        )

        // Prior volume = 500, Current volume = 480 + 600 = 1080 -> +116.0%
        assertEquals(1080.0, report.summary.externalVolumeKg, 0.01)
        assertEquals(500.0, report.summary.previousExternalVolumeKg, 0.01)
        assertEquals(116.0, report.summary.volumePercentChange!!, 0.01)

        // Prior sets = 1, Current sets = 4 -> +300.0%
        assertEquals(4, report.summary.workingSetCount)
        assertEquals(300.0, report.summary.workingSetPercentChange!!, 0.01)

        // Bench Est 1RM went 96 -> 120 (+25.0%), Pull Up uses TOTAL_REPS (+20.0%)
        assertEquals(25.0, report.summary.avgStrengthPercentChange!!, 0.01)
        assertEquals(1, report.summary.strengthTrackedExerciseCount)

        // Bench ranked first (25.0%) followed by Pull Up (20.0%)
        assertEquals(2, report.exerciseImprovements.size)
        val bench = report.exerciseImprovements[0]
        assertEquals("bench", bench.exerciseId)
        assertEquals(ExerciseProgressMetric.ESTIMATED_ONE_RM, bench.primaryMetric)
        assertEquals(25.0, bench.primaryPercentChange!!, 0.01)
        assertTrue(bench.hasMixedVariants)

        val pullup = report.exerciseImprovements[1]
        assertEquals("pullup", pullup.exerciseId)
        assertEquals(ExerciseProgressMetric.TOTAL_REPS, pullup.primaryMetric)
        assertEquals(20.0, pullup.primaryPercentChange!!, 0.01)

        // Weekly buckets across 2 distinct weeks
        assertTrue(report.timelineBuckets.count { it.sessionCount > 0 } == 2)

        // Muscle progress: Mid Chest +50.0%, Lats null (New)
        val chestProgress = report.muscleProgress.first { it.muscleId == "pec_sternal" }
        assertEquals(50.0, chestProgress.percentChange!!, 0.01)
        val latsProgress = report.muscleProgress.first { it.muscleId == "lats" }
        assertNull(latsProgress.percentChange)
    }

    @Test
    fun allTimeRangeCoversEarliestSessionToAnchor() {
        val sessions = listOf(
            session("s1", "2026-08-01", 100L, emptyList()),
            session("s2", "2026-10-15", 200L, emptyList())
        )
        val (current, previous) = PerformanceAnalyticsCalculator.rangesForTimeframe(
            timeframe = PerformanceTimeframe.ALL_TIME,
            anchorLocalDateIso = "2026-12-11",
            allCompletedSessions = sessions
        )
        assertEquals("2026-08-01", current.startLocalDateIso)
        assertEquals("2026-12-11", current.endLocalDateIso)
        assertNull(previous)
    }

    private fun session(
        id: String,
        dateIso: String,
        startedAt: Long,
        entries: List<WorkoutExerciseEntry>
    ) = WorkoutSession(
        id = id,
        name = "Session $id",
        startedAtEpochMillis = startedAt,
        endedAtEpochMillis = startedAt + 3_600_000L,
        localDateIso = dateIso,
        timezoneId = "UTC",
        status = WorkoutSessionStatus.COMPLETED,
        entries = entries
    )

    private fun entry(
        id: String,
        sessionId: String,
        exerciseId: String,
        exerciseName: String,
        variantId: String? = null,
        variantName: String? = null,
        sets: List<PerformedSet>
    ) = WorkoutExerciseEntry(
        id = id,
        workoutSessionId = sessionId,
        exerciseId = exerciseId,
        exerciseNameSnapshot = exerciseName,
        variantId = variantId,
        variantNameSnapshot = variantName,
        position = 0,
        sets = sets
    )

    private fun externalSet(id: String, entryId: String, loadKg: Double, reps: Int) = PerformedSet(
        id = id,
        workoutExerciseEntryId = entryId,
        setNumber = 1,
        setType = SetType.WORKING,
        isCompleted = true,
        segments = listOf(
            SetSegment(
                id = "$id-seg",
                performedSetId = id,
                segmentIndex = 0,
                loadKg = loadKg,
                loadKind = LoadKind.EXTERNAL_LOAD,
                reps = reps
            )
        )
    )

    private fun bodyweightSet(id: String, entryId: String, reps: Int) = PerformedSet(
        id = id,
        workoutExerciseEntryId = entryId,
        setNumber = 1,
        setType = SetType.BODYWEIGHT,
        isCompleted = true,
        segments = listOf(
            SetSegment(
                id = "$id-seg",
                performedSetId = id,
                segmentIndex = 0,
                loadKg = null,
                loadKind = LoadKind.BODYWEIGHT,
                reps = reps
            )
        )
    )

    private fun sampleMuscle(id: String, commonName: String) = Muscle(
        id = id,
        parentId = null,
        bodyRegionId = "upper_body",
        muscleGroupId = "chest",
        name = commonName,
        commonName = commonName,
        anatomicalLevel = AnatomicalLevel.REGION,
        sideMode = MuscleSideMode.BILATERAL,
        depthLayer = MuscleDepthLayer.SUPERFICIAL,
        description = "",
        functionTags = emptyList(),
        isVisibleIn3D = true,
        meshNodeIds = emptyList(),
        source = "test",
        confidenceNotes = "",
        revision = 1
    )
}
