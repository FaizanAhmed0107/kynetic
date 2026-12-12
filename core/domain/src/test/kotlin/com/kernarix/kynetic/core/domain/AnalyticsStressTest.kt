package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.AnatomicalLevel
import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.ConfidenceLevel
import com.kernarix.kynetic.core.model.ContributionLevel
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.Exercise
import com.kernarix.kynetic.core.model.ExerciseDifficulty
import com.kernarix.kynetic.core.model.ExerciseListItem
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExposureCalculationConfig
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleDepthLayer
import com.kernarix.kynetic.core.model.MuscleSideMode
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodAnalyticsSummary
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.UnilateralMode
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureTimeMillis

class AnalyticsStressTest {

    @Test
    fun periodAggregationHandles100SessionsAnd2500SegmentsQuicklyAndDeterministically() {
        val muscles = (1..44).map { idx ->
            Muscle(
                id = "muscle_$idx",
                parentId = null,
                bodyRegionId = "upper_body",
                muscleGroupId = "group_${idx % 6}",
                name = "Muscle $idx",
                commonName = "Muscle $idx",
                anatomicalLevel = AnatomicalLevel.HEAD,
                sideMode = MuscleSideMode.LEFT_RIGHT_SPECIFIC,
                depthLayer = MuscleDepthLayer.SUPERFICIAL,
                description = "",
                functionTags = emptyList(),
                isVisibleIn3D = true,
                meshNodeIds = emptyList(),
                source = "stress",
                confidenceNotes = "",
                revision = 1
            )
        }
        val mappingsByExercise = (1..20).associate { exIdx ->
            val exId = "ex_$exIdx"
            exId to listOf(
                ExerciseMuscleMapping(
                    id = "map_${exIdx}_1",
                    exerciseId = exId,
                    variantId = null,
                    muscleRegionId = "muscle_${((exIdx * 2) % 44) + 1}",
                    contributionLevel = ContributionLevel.PRIME_MOVER,
                    role = "prime_mover",
                    confidence = ConfidenceLevel.HIGH,
                    rationale = "Prime",
                    conditions = emptyList(),
                    sourceIds = listOf("src_1"),
                    reviewStatus = ReviewStatus.PUBLISHED,
                    revision = 1
                ),
                ExerciseMuscleMapping(
                    id = "map_${exIdx}_2",
                    exerciseId = exId,
                    variantId = null,
                    muscleRegionId = "muscle_${((exIdx * 2 + 5) % 44) + 1}",
                    contributionLevel = ContributionLevel.STRONG_SYNERGIST,
                    role = "synergist",
                    confidence = ConfidenceLevel.MEDIUM,
                    rationale = "Synergist",
                    conditions = emptyList(),
                    sourceIds = listOf("src_1"),
                    reviewStatus = ReviewStatus.PUBLISHED,
                    revision = 1
                )
            )
        }

        val sessions = (0 until 100).map { sIdx ->
            val day = (sIdx % 30) + 1
            val dateIso = "2026-11-%02d".format(day)
            val entries = (0 until 5).map { eIdx ->
                val exNum = ((sIdx + eIdx) % 20) + 1
                val entryId = "e_${sIdx}_$eIdx"
                val sets = (0 until 4).map { setIdx ->
                    val setId = "set_${sIdx}_${eIdx}_$setIdx"
                    val segments = if (setIdx == 3) {
                        listOf(
                            SetSegment("seg_${setId}_0", setId, 0, 80.0, LoadKind.EXTERNAL_LOAD, 8),
                            SetSegment("seg_${setId}_1", setId, 1, 60.0, LoadKind.EXTERNAL_LOAD, 6)
                        )
                    } else {
                        listOf(
                            SetSegment("seg_${setId}_0", setId, 0, 80.0, LoadKind.EXTERNAL_LOAD, 8)
                        )
                    }
                    PerformedSet(
                        id = setId,
                        workoutExerciseEntryId = entryId,
                        setNumber = setIdx + 1,
                        setType = if (setIdx == 3) SetType.DROP else SetType.WORKING,
                        isCompleted = true,
                        restSecondsAfter = 90,
                        segments = segments
                    )
                }
                WorkoutExerciseEntry(
                    id = entryId,
                    workoutSessionId = "sess_$sIdx",
                    exerciseId = "ex_$exNum",
                    exerciseNameSnapshot = "Exercise $exNum",
                    position = eIdx,
                    sets = sets
                )
            }
            WorkoutSession(
                id = "sess_$sIdx",
                name = "Session $sIdx",
                startedAtEpochMillis = 1_760_000_000_000L + sIdx * 100_000L,
                endedAtEpochMillis = 1_760_000_000_000L + sIdx * 100_000L + 3_600_000L,
                localDateIso = dateIso,
                timezoneId = "UTC",
                status = WorkoutSessionStatus.COMPLETED,
                entries = entries
            )
        }

        val range = AnalyticsDateRange(DateRangePreset.MONTH, "2026-11-01", "2026-11-30")
        val config = ExposureCalculationConfig(
            includeWarmups = false,
            warmupWeight = 0.25,
            heatmapScaleMode = HeatmapScaleMode.RELATIVE_TO_PERIOD
        )
        lateinit var exposure1: PeriodMuscleExposureSummary
        lateinit var exposure2: PeriodMuscleExposureSummary
        lateinit var summary: PeriodAnalyticsSummary

        val elapsedMs = measureTimeMillis {
            summary = TrainingFrequencyCalculator.summarizePeriod(range, sessions)
            exposure1 = MuscleExposureCalculator.calculate(
                range = range,
                sessions = sessions,
                muscles = muscles,
                mappingsByExercise = mappingsByExercise,
                config = config
            )
            exposure2 = MuscleExposureCalculator.calculate(
                range = range,
                sessions = sessions,
                muscles = muscles,
                mappingsByExercise = mappingsByExercise,
                config = config
            )
        }

        assertEquals(100, summary.sessionCount)
        assertEquals(30, summary.trainingDaysCount)
        assertEquals(2000, summary.workingSetCount)
        assertEquals(19000, summary.totalReps)
        assertEquals(100, exposure1.totalCompletedSessions)
        assertEquals(2000, exposure1.totalContributingWorkingSets)
        assertEquals(exposure1.muscles.map { it.rawExposureScore }, exposure2.muscles.map { it.rawExposureScore })
        assertTrue("Expected aggregation to complete well under 3s, took ${elapsedMs}ms", elapsedMs < 3_000L)
    }

    @Test
    fun exerciseFilterAndSearchAcross75ItemsStaysFast() {
        val items = (1..75).map { idx ->
            ExerciseListItem(
                exercise = Exercise(
                    id = "exercise_$idx",
                    slug = "exercise-$idx",
                    name = if (idx == 42) "Incline Dumbbell Bench Press" else "Movement Pattern Drill $idx",
                    aliases = if (idx == 42) listOf("Incline DB Press") else listOf("Drill $idx"),
                    description = "Stress test exercise $idx",
                    instructions = emptyList(),
                    formMistakes = emptyList(),
                    safetyNotes = emptyList(),
                    equipmentIds = listOf(if (idx % 2 == 0) "dumbbell" else "barbell"),
                    movementPatternIds = listOf("horizontal_push"),
                    categoryIds = listOf("compound"),
                    difficulty = ExerciseDifficulty.INTERMEDIATE,
                    unilateralMode = UnilateralMode.BILATERAL,
                    isBodyweight = false,
                    isTimed = false,
                    isCustom = false,
                    source = "reviewed",
                    revision = 1,
                    isArchived = false
                ),
                primeMoverLabels = listOf("Mid Chest"),
                secondaryContributorCount = 2,
                equipmentNames = listOf("Dumbbell"),
                movementPatternNames = listOf("Horizontal Push"),
                isFavorite = idx == 42,
                lastPerformedEpochMillis = null
            )
        }

        val startNs = System.nanoTime()
        val matched = items.filter { item ->
            item.exercise.name.contains("Incline", ignoreCase = true) ||
                item.exercise.aliases.any { it.contains("Incline", ignoreCase = true) }
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertEquals(1, matched.size)
        assertEquals("exercise_42", matched.first().exercise.id)
        assertTrue("Expected search filter under 500ms, took ${elapsedMs}ms", elapsedMs < 500L)
    }
}
