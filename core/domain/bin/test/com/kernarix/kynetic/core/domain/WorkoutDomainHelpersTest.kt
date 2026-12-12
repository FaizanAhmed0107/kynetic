package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutDomainHelpersTest {

    @Test
    fun weightDisplayConverterConvertsAndStepsAtBoundary() {
        val kg = WeightDisplayConverter.displayToKg(100.0, WeightUnit.KG)
        assertEquals(100.0, kg, 0.001)

        val steppedKg = WeightDisplayConverter.stepWeightKg(100.0, deltaSteps = 1, unit = WeightUnit.KG)
        assertEquals(102.5, steppedKg, 0.01)

        val lbInputAsKg = WeightDisplayConverter.displayToKg(135.0, WeightUnit.LB)
        assertEquals(61.235, lbInputAsKg, 0.05)
        assertEquals("135", WeightDisplayConverter.formatWeight(lbInputAsKg, WeightUnit.LB))

        val steppedLbAsKg = WeightDisplayConverter.stepWeightKg(lbInputAsKg, deltaSteps = 1, unit = WeightUnit.LB)
        assertEquals("140", WeightDisplayConverter.formatWeight(steppedLbAsKg, WeightUnit.LB))
    }

    @Test
    fun summaryCalculatorCountsDropSetAsOneLogicalSetAndSumsExternalLoadOnly() {
        val dropSet = PerformedSet(
            id = "set_1",
            workoutExerciseEntryId = "entry_1",
            setNumber = 1,
            setType = SetType.DROP,
            isCompleted = true,
            segments = listOf(
                SetSegment("seg_1", "set_1", 0, loadKg = 60.0, loadKind = LoadKind.EXTERNAL_LOAD, reps = 8),
                SetSegment("seg_2", "set_1", 1, loadKg = 45.0, loadKind = LoadKind.EXTERNAL_LOAD, reps = 6)
            )
        )
        val bodyweightSet = PerformedSet(
            id = "set_2",
            workoutExerciseEntryId = "entry_1",
            setNumber = 2,
            setType = SetType.BODYWEIGHT,
            isCompleted = true,
            segments = listOf(
                SetSegment("seg_3", "set_2", 0, loadKg = null, loadKind = LoadKind.BODYWEIGHT, reps = 12)
            )
        )
        val incompleteSet = PerformedSet(
            id = "set_3",
            workoutExerciseEntryId = "entry_1",
            setNumber = 3,
            setType = SetType.WORKING,
            isCompleted = false,
            segments = listOf(
                SetSegment("seg_4", "set_3", 0, loadKg = 100.0, loadKind = LoadKind.EXTERNAL_LOAD, reps = 5)
            )
        )

        val session = WorkoutSession(
            id = "session_1",
            name = "Push Day",
            startedAtEpochMillis = 1000L,
            endedAtEpochMillis = 2000L,
            localDateIso = "2026-12-11",
            timezoneId = "Asia/Kolkata",
            status = WorkoutSessionStatus.COMPLETED,
            entries = listOf(
                WorkoutExerciseEntry(
                    id = "entry_1",
                    workoutSessionId = "session_1",
                    exerciseId = "barbell_bench_press",
                    exerciseNameSnapshot = "Barbell Bench Press",
                    position = 0,
                    sets = listOf(dropSet, bodyweightSet, incompleteSet)
                )
            )
        )

        val summary = WorkoutSummaryCalculator.summarize(session)
        assertEquals(1, summary.exerciseCount)
        assertEquals(2, summary.completedSetCount)
        assertEquals(3, summary.totalSegmentCount)
        assertEquals(60.0 * 8 + 45.0 * 6, summary.externalVolumeKg, 0.001)
    }

    @Test
    fun validationRejectsNegativeAndOutOfRangeValues() {
        assertNull(WorkoutValidation.validateSegmentValues(60.0, 8, null, null, null))
        assertNotNull(WorkoutValidation.validateSegmentValues(-5.0, 8, null, null, null))
        assertNotNull(WorkoutValidation.validateSegmentValues(60.0, -1, null, null, null))
        assertNotNull(WorkoutValidation.validateSegmentValues(Double.NaN, 8, null, null, null))
        assertTrue(WorkoutValidation.validateSetMetrics(11.0, null, null) != null)
        assertNull(WorkoutValidation.validateSetMetrics(8.5, 2, 90))
    }
}
