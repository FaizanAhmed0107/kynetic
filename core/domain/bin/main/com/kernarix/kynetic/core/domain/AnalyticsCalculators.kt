package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExecutionSide
import com.kernarix.kynetic.core.model.ExerciseMuscleMapping
import com.kernarix.kynetic.core.model.ExercisePersonalRecords
import com.kernarix.kynetic.core.model.ExerciseTrendPoint
import com.kernarix.kynetic.core.model.ExposureBand
import com.kernarix.kynetic.core.model.ExposureCalculationConfig
import com.kernarix.kynetic.core.model.HeatmapScaleMode
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.Muscle
import com.kernarix.kynetic.core.model.MuscleExerciseContributionSummary
import com.kernarix.kynetic.core.model.MuscleExposureSummary
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.PeriodAnalyticsSummary
import com.kernarix.kynetic.core.model.PeriodComparison
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.ReviewStatus
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object DateRangeHelper {

    fun forPreset(preset: DateRangePreset, anchorLocalDateIso: String): AnalyticsDateRange {
        val anchor = LocalDate.parse(anchorLocalDateIso)
        return when (preset) {
            DateRangePreset.DAY -> AnalyticsDateRange(
                preset = DateRangePreset.DAY,
                startLocalDateIso = anchor.toString(),
                endLocalDateIso = anchor.toString()
            )
            DateRangePreset.WEEK -> AnalyticsDateRange(
                preset = DateRangePreset.WEEK,
                startLocalDateIso = anchor.minusDays(6).toString(),
                endLocalDateIso = anchor.toString()
            )
            DateRangePreset.MONTH -> AnalyticsDateRange(
                preset = DateRangePreset.MONTH,
                startLocalDateIso = anchor.minusDays(29).toString(),
                endLocalDateIso = anchor.toString()
            )
            DateRangePreset.CUSTOM -> AnalyticsDateRange(
                preset = DateRangePreset.CUSTOM,
                startLocalDateIso = anchor.minusDays(6).toString(),
                endLocalDateIso = anchor.toString()
            )
        }
    }

    fun normalizeCustomRange(startLocalDateIso: String, endLocalDateIso: String): AnalyticsDateRange {
        val start = LocalDate.parse(startLocalDateIso)
        val end = LocalDate.parse(endLocalDateIso)
        return if (start.isAfter(end)) {
            AnalyticsDateRange(
                preset = DateRangePreset.CUSTOM,
                startLocalDateIso = end.toString(),
                endLocalDateIso = start.toString()
            )
        } else {
            AnalyticsDateRange(
                preset = DateRangePreset.CUSTOM,
                startLocalDateIso = start.toString(),
                endLocalDateIso = end.toString()
            )
        }
    }

    fun previousEquivalentPeriod(range: AnalyticsDateRange): AnalyticsDateRange {
        val start = LocalDate.parse(range.startLocalDateIso)
        val end = LocalDate.parse(range.endLocalDateIso)
        val inclusiveDays = (ChronoUnit.DAYS.between(start, end) + 1L).coerceAtLeast(1L)
        val prevEnd = start.minusDays(1L)
        val prevStart = prevEnd.minusDays(inclusiveDays - 1L)
        return AnalyticsDateRange(
            preset = range.preset,
            startLocalDateIso = prevStart.toString(),
            endLocalDateIso = prevEnd.toString()
        )
    }

    fun contains(range: AnalyticsDateRange, localDateIso: String): Boolean =
        localDateIso >= range.startLocalDateIso && localDateIso <= range.endLocalDateIso
}

object MuscleExposureCalculator {

    private const val CONSISTENT_LOW_MAX = 3.0
    private const val CONSISTENT_MODERATE_MAX = 6.0
    private const val CONSISTENT_HIGH_MAX = 10.0

    fun resolveEffectiveMappingsForEntry(
        entry: WorkoutExerciseEntry,
        mappingsForExercise: List<ExerciseMuscleMapping>
    ): List<ExerciseMuscleMapping> {
        val reviewed = mappingsForExercise.filter {
            it.reviewStatus == ReviewStatus.PUBLISHED || it.reviewStatus == ReviewStatus.REVIEWED
        }
        val baseSelected = selectRevisionForScope(
            mappings = reviewed.filter { it.variantId == null },
            snapshotRevision = entry.mappingRevisionSnapshot
        )
        val variantSelected = if (entry.variantId != null) {
            selectRevisionForScope(
                mappings = reviewed.filter { it.variantId == entry.variantId },
                snapshotRevision = entry.mappingRevisionSnapshot
            )
        } else {
            emptyList()
        }

        val merged = linkedMapOf<String, ExerciseMuscleMapping>()
        baseSelected
            .filter { it.contributionLevel.level > 0 }
            .forEach { mapping -> merged[mapping.muscleRegionId] = mapping }

        variantSelected.forEach { overrideMapping ->
            if (overrideMapping.contributionLevel.level == 0) {
                merged.remove(overrideMapping.muscleRegionId)
            } else {
                merged[overrideMapping.muscleRegionId] = overrideMapping
            }
        }
        return merged.values.toList()
    }

    private fun selectRevisionForScope(
        mappings: List<ExerciseMuscleMapping>,
        snapshotRevision: Int
    ): List<ExerciseMuscleMapping> {
        if (mappings.isEmpty()) return emptyList()
        return mappings
            .groupBy { it.muscleRegionId }
            .values
            .mapNotNull { candidates ->
                if (snapshotRevision <= 0) {
                    candidates.maxByOrNull { it.revision }
                } else {
                    candidates
                        .filter { it.revision <= snapshotRevision }
                        .maxByOrNull { it.revision }
                        ?: candidates.minByOrNull { it.revision }
                }
            }
    }

    /**
     * Unilateral rule:
     * - Pure LEFT segments inside a logical set contribute 1.0 to left side and 0.5 to bilateral summary.
     * - Pure RIGHT segments inside a logical set contribute 1.0 to right side and 0.5 to bilateral summary.
     * - Bilateral, alternating, or mixed sets contribute 1.0 to left, right, and bilateral summary.
     *
     * This prevents 3L + 3R unilateral sets from silently double-counting against 3 bilateral sets.
     */
    fun sideMultipliersForSet(set: PerformedSet): SideMultipliers {
        val distinctSides = set.segments.map { it.side }.distinct()
        return when {
            distinctSides == listOf(ExecutionSide.LEFT) -> SideMultipliers(
                bilateral = 0.5,
                left = 1.0,
                right = 0.0
            )
            distinctSides == listOf(ExecutionSide.RIGHT) -> SideMultipliers(
                bilateral = 0.5,
                left = 0.0,
                right = 1.0
            )
            else -> SideMultipliers(
                bilateral = 1.0,
                left = 1.0,
                right = 1.0
            )
        }
    }

    fun setWeightForExposure(
        set: PerformedSet,
        config: ExposureCalculationConfig
    ): Double {
        if (!set.isCompleted) return 0.0
        val baseTypeWeight = when (set.setType) {
            SetType.WARMUP -> if (config.includeWarmups) config.warmupWeight.coerceIn(0.0, 1.0) else 0.0
            else -> 1.0
        }
        if (baseTypeWeight <= 0.0) return 0.0
        return baseTypeWeight * config.effortModifier.coerceIn(0.5, 1.5)
    }

    fun calculate(
        range: AnalyticsDateRange,
        sessions: List<WorkoutSession>,
        muscles: List<Muscle>,
        mappingsByExercise: Map<String, List<ExerciseMuscleMapping>>,
        config: ExposureCalculationConfig
    ): PeriodMuscleExposureSummary {
        val relevantSessions = sessions.filter {
            it.status == WorkoutSessionStatus.COMPLETED && DateRangeHelper.contains(range, it.localDateIso)
        }

        val accumulators = muscles.associate { it.id to MuscleAccumulator(it) }
        var totalContributingWorkingSets = 0

        relevantSessions.forEach { session ->
            session.entries.forEach { entry ->
                val effectiveMappings = resolveEffectiveMappingsForEntry(
                    entry = entry,
                    mappingsForExercise = mappingsByExercise[entry.exerciseId].orEmpty()
                )
                val relevantSets = entry.sets.filter { set ->
                    setWeightForExposure(set, config) > 0.0
                }
                if (relevantSets.isEmpty()) return@forEach

                relevantSets.forEach { set ->
                    totalContributingWorkingSets += 1
                    val setWeight = setWeightForExposure(set, config)
                    val sideMultipliers = sideMultipliersForSet(set)

                    effectiveMappings.forEach { mapping ->
                        val accumulator = accumulators[mapping.muscleRegionId] ?: return@forEach
                        val baseContribution = mapping.contributionLevel.defaultWeight * setWeight
                        if (baseContribution <= 0.0) return@forEach

                        val bilateralDelta = baseContribution * sideMultipliers.bilateral
                        val leftDelta = baseContribution * sideMultipliers.left
                        val rightDelta = baseContribution * sideMultipliers.right

                        accumulator.rawScore += bilateralDelta
                        accumulator.leftScore += leftDelta
                        accumulator.rightScore += rightDelta
                        accumulator.setIds += set.id
                        accumulator.sessionIds += session.id

                        val exerciseKey = entry.exerciseId to entry.variantId
                        val exerciseAcc = accumulator.exercises.getOrPut(exerciseKey) {
                            ExerciseContributionAccumulator(
                                exerciseId = entry.exerciseId,
                                exerciseName = entry.exerciseNameSnapshot,
                                variantId = entry.variantId,
                                variantName = entry.variantNameSnapshot,
                                level = mapping.contributionLevel,
                                confidence = mapping.confidence
                            )
                        }
                        exerciseAcc.setIds += set.id
                        exerciseAcc.sessionIds += session.id
                        exerciseAcc.score += bilateralDelta
                    }
                }
            }
        }

        val maxScore = accumulators.values.maxOfOrNull { it.rawScore } ?: 0.0

        val results = accumulators.values.map { acc ->
            MuscleExposureSummary(
                muscle = acc.muscle,
                rawExposureScore = roundScore(acc.rawScore),
                leftExposureScore = roundScore(acc.leftScore),
                rightExposureScore = roundScore(acc.rightScore),
                exposureBand = bandForScore(acc.rawScore, maxScore, config.heatmapScaleMode),
                leftExposureBand = bandForScore(acc.leftScore, maxScore, config.heatmapScaleMode),
                rightExposureBand = bandForScore(acc.rightScore, maxScore, config.heatmapScaleMode),
                contributingSetCount = acc.setIds.size,
                contributingSessionCount = acc.sessionIds.size,
                contributingExercises = acc.exercises.values.map { ex ->
                    MuscleExerciseContributionSummary(
                        exerciseId = ex.exerciseId,
                        exerciseName = ex.exerciseName,
                        variantId = ex.variantId,
                        variantName = ex.variantName,
                        contributionLevel = ex.level,
                        confidence = ex.confidence,
                        contributingSetCount = ex.setIds.size,
                        contributingSessionCount = ex.sessionIds.size,
                        exposureScore = roundScore(ex.score)
                    )
                }.sortedWith(
                    compareByDescending<MuscleExerciseContributionSummary> { it.exposureScore }
                        .thenByDescending { it.contributingSessionCount }
                        .thenBy { it.exerciseName }
                )
            )
        }.sortedWith(
            compareByDescending<MuscleExposureSummary> { it.rawExposureScore }
                .thenBy { it.muscle.commonName ?: it.muscle.name }
        )

        return PeriodMuscleExposureSummary(
            range = range,
            scaleMode = config.heatmapScaleMode,
            includeWarmups = config.includeWarmups,
            warmupWeight = config.warmupWeight,
            maxMuscleScoreInPeriod = roundScore(maxScore),
            totalCompletedSessions = relevantSessions.size,
            totalContributingWorkingSets = totalContributingWorkingSets,
            muscles = results
        )
    }

    fun bandForScore(
        score: Double,
        maxScoreInPeriod: Double,
        scaleMode: HeatmapScaleMode
    ): ExposureBand {
        if (score <= 0.0) return ExposureBand.NONE
        return when (scaleMode) {
            HeatmapScaleMode.RELATIVE_TO_PERIOD -> {
                if (maxScoreInPeriod <= 0.0) return ExposureBand.NONE
                val ratio = score / maxScoreInPeriod
                when {
                    ratio >= 0.75 -> ExposureBand.VERY_HIGH
                    ratio >= 0.50 -> ExposureBand.HIGH
                    ratio >= 0.25 -> ExposureBand.MODERATE
                    else -> ExposureBand.LOW
                }
            }
            HeatmapScaleMode.CONSISTENT_THRESHOLD -> {
                when {
                    score >= CONSISTENT_HIGH_MAX -> ExposureBand.VERY_HIGH
                    score >= CONSISTENT_MODERATE_MAX -> ExposureBand.HIGH
                    score >= CONSISTENT_LOW_MAX -> ExposureBand.MODERATE
                    else -> ExposureBand.LOW
                }
            }
        }
    }

    private fun roundScore(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0

    data class SideMultipliers(
        val bilateral: Double,
        val left: Double,
        val right: Double
    )

    private class MuscleAccumulator(val muscle: Muscle) {
        var rawScore: Double = 0.0
        var leftScore: Double = 0.0
        var rightScore: Double = 0.0
        val setIds = linkedSetOf<String>()
        val sessionIds = linkedSetOf<String>()
        val exercises = linkedMapOf<Pair<String, String?>, ExerciseContributionAccumulator>()
    }

    private class ExerciseContributionAccumulator(
        val exerciseId: String,
        val exerciseName: String,
        val variantId: String?,
        val variantName: String?,
        val level: com.kernarix.kynetic.core.model.ContributionLevel,
        val confidence: com.kernarix.kynetic.core.model.ConfidenceLevel
    ) {
        val setIds = linkedSetOf<String>()
        val sessionIds = linkedSetOf<String>()
        var score: Double = 0.0
    }
}

object VolumeLoadCalculator {

    fun segmentExternalVolumeKg(segment: SetSegment): Double =
        WorkoutSummaryCalculator.externalVolumeLoadKg(segment)

    fun setExternalVolumeKg(
        set: PerformedSet,
        includeWarmups: Boolean = false
    ): Double {
        if (!set.isCompleted) return 0.0
        if (!includeWarmups && set.setType == SetType.WARMUP) return 0.0
        return set.segments.sumOf(::segmentExternalVolumeKg)
    }

    fun sessionExternalVolumeKg(
        session: WorkoutSession,
        includeWarmups: Boolean = false
    ): Double = session.entries
        .flatMap { it.sets }
        .sumOf { setExternalVolumeKg(it, includeWarmups) }

    fun periodExternalVolumeKg(
        sessions: List<WorkoutSession>,
        includeWarmups: Boolean = false
    ): Double = sessions
        .filter { it.status == WorkoutSessionStatus.COMPLETED }
        .sumOf { sessionExternalVolumeKg(it, includeWarmups) }

    fun workingSetCount(
        sessions: List<WorkoutSession>,
        includeWarmups: Boolean = false
    ): Int = sessions
        .filter { it.status == WorkoutSessionStatus.COMPLETED }
        .flatMap { it.entries }
        .flatMap { it.sets }
        .count { set ->
            set.isCompleted && (includeWarmups || set.setType != SetType.WARMUP)
        }

    fun totalReps(
        sessions: List<WorkoutSession>,
        includeWarmups: Boolean = false
    ): Int = sessions
        .filter { it.status == WorkoutSessionStatus.COMPLETED }
        .flatMap { it.entries }
        .flatMap { it.sets }
        .filter { set -> set.isCompleted && (includeWarmups || set.setType != SetType.WARMUP) }
        .flatMap { it.segments }
        .sumOf { (it.reps ?: 0).coerceAtLeast(0) }

    fun hasNonExternalSegments(sessions: List<WorkoutSession>): Boolean = sessions
        .filter { it.status == WorkoutSessionStatus.COMPLETED }
        .flatMap { it.entries }
        .flatMap { it.sets }
        .filter { it.isCompleted }
        .flatMap { it.segments }
        .any { it.loadKind != LoadKind.EXTERNAL_LOAD }
}

object TrainingFrequencyCalculator {

    fun trainingDaysCount(sessions: List<WorkoutSession>): Int = sessions
        .filter { it.status == WorkoutSessionStatus.COMPLETED }
        .map { it.localDateIso }
        .distinct()
        .size

    fun averageSessionDurationSeconds(sessions: List<WorkoutSession>): Int? {
        val validDurations = sessions
            .filter { it.status == WorkoutSessionStatus.COMPLETED }
            .mapNotNull { session ->
                val ended = session.endedAtEpochMillis ?: return@mapNotNull null
                val diffMillis = ended - session.startedAtEpochMillis
                if (diffMillis <= 0L || diffMillis > 24L * 3600L * 1000L) return@mapNotNull null
                (diffMillis / 1000L).toInt()
            }
        if (validDurations.isEmpty()) return null
        return validDurations.sum() / validDurations.size
    }

    fun averageRestSeconds(sessions: List<WorkoutSession>): Int? {
        val recordedRests = sessions
            .filter { it.status == WorkoutSessionStatus.COMPLETED }
            .flatMap { it.entries }
            .flatMap { it.sets }
            .filter { it.isCompleted }
            .mapNotNull { set -> set.restSecondsAfter?.takeIf { it > 0 } }
        if (recordedRests.isEmpty()) return null
        return recordedRests.sum() / recordedRests.size
    }

    fun summarizePeriod(
        range: AnalyticsDateRange,
        sessions: List<WorkoutSession>,
        includeWarmups: Boolean = false
    ): PeriodAnalyticsSummary {
        val scoped = sessions.filter {
            it.status == WorkoutSessionStatus.COMPLETED && DateRangeHelper.contains(range, it.localDateIso)
        }
        return PeriodAnalyticsSummary(
            range = range,
            sessionCount = scoped.size,
            trainingDaysCount = trainingDaysCount(scoped),
            workingSetCount = VolumeLoadCalculator.workingSetCount(scoped, includeWarmups),
            totalReps = VolumeLoadCalculator.totalReps(scoped, includeWarmups),
            externalVolumeKg = VolumeLoadCalculator.periodExternalVolumeKg(scoped, includeWarmups),
            hasNonExternalSegments = VolumeLoadCalculator.hasNonExternalSegments(scoped),
            averageSessionDurationSeconds = averageSessionDurationSeconds(scoped),
            averageRestSeconds = averageRestSeconds(scoped)
        )
    }

    fun comparePeriods(
        currentRange: AnalyticsDateRange,
        allCompletedSessions: List<WorkoutSession>,
        includeWarmups: Boolean = false
    ): PeriodComparison {
        val previousRange = DateRangeHelper.previousEquivalentPeriod(currentRange)
        val current = summarizePeriod(currentRange, allCompletedSessions, includeWarmups)
        val previous = summarizePeriod(previousRange, allCompletedSessions, includeWarmups)
        return PeriodComparison(
            current = current,
            previous = previous,
            sessionCountDelta = current.sessionCount - previous.sessionCount,
            trainingDaysDelta = current.trainingDaysCount - previous.trainingDaysCount,
            workingSetDelta = current.workingSetCount - previous.workingSetCount,
            totalRepsDelta = current.totalReps - previous.totalReps,
            externalVolumeKgDelta = current.externalVolumeKg - previous.externalVolumeKg
        )
    }
}

object PersonalRecordCalculator {

    private const val MAX_EPLEY_REPS = 12

    fun estimatedOneRmKg(loadKg: Double, reps: Int): Double? {
        if (!loadKg.isFinite() || loadKg <= 0.0 || reps <= 0 || reps > MAX_EPLEY_REPS) return null
        val raw = if (reps == 1) {
            loadKg
        } else {
            loadKg * (1.0 + reps / 30.0)
        }
        return kotlin.math.round(raw * 100.0) / 100.0
    }

    fun computeAllExercises(
        sessions: List<WorkoutSession>
    ): List<ExercisePersonalRecords> {
        val completedChronological = sessions
            .filter { it.status == WorkoutSessionStatus.COMPLETED }
            .sortedBy { it.startedAtEpochMillis }

        val entriesByExercise = linkedMapOf<String, MutableList<Pair<WorkoutSession, WorkoutExerciseEntry>>>()
        completedChronological.forEach { session ->
            session.entries.forEach { entry ->
                entriesByExercise.getOrPut(entry.exerciseId) { mutableListOf() }
                    .add(session to entry)
            }
        }

        return entriesByExercise.map { (exerciseId, pairs) ->
            computeExercise(exerciseId, pairs)
        }.sortedBy { it.exerciseName }
    }

    fun computeForExercise(
        exerciseId: String,
        sessions: List<WorkoutSession>
    ): ExercisePersonalRecords? {
        val pairs = sessions
            .filter { it.status == WorkoutSessionStatus.COMPLETED }
            .sortedBy { it.startedAtEpochMillis }
            .flatMap { session ->
                session.entries
                    .filter { it.exerciseId == exerciseId }
                    .map { entry -> session to entry }
            }
        if (pairs.isEmpty()) return null
        return computeExercise(exerciseId, pairs)
    }

    private fun computeExercise(
        exerciseId: String,
        chronologicalPairs: List<Pair<WorkoutSession, WorkoutExerciseEntry>>
    ): ExercisePersonalRecords {
        var maxLoadKg: Double? = null
        var maxLoadDateIso: String? = null
        var maxLoadVariantName: String? = null
        var bestRepsAtMaxLoad: Int? = null

        var bestEstOneRmKg: Double? = null
        var bestEstOneRmDateIso: String? = null
        var bestEstOneRmVariantName: String? = null

        var bestSetVolumeKg: Double? = null
        var bestSetVolumeDateIso: String? = null

        val variantSignatures = linkedSetOf<String?>()
        val trendPoints = mutableListOf<ExerciseTrendPoint>()
        val latestName = chronologicalPairs.last().second.exerciseNameSnapshot

        chronologicalPairs.forEach { (session, entry) ->
            val workingSets = entry.sets.filter { it.isCompleted && it.setType != SetType.WARMUP }
            if (workingSets.isNotEmpty()) {
                variantSignatures += entry.variantId
            }

            var sessionMaxLoad: Double? = null
            var sessionBestRepsAtMax: Int? = null
            var sessionBestOneRm: Double? = null
            var sessionVolume = 0.0

            workingSets.forEach { set ->
                val setVolume = VolumeLoadCalculator.setExternalVolumeKg(set, includeWarmups = false)
                sessionVolume += setVolume
                if (setVolume > 0.0 && (bestSetVolumeKg == null || setVolume > bestSetVolumeKg!!)) {
                    bestSetVolumeKg = setVolume
                    bestSetVolumeDateIso = session.localDateIso
                }

                set.segments
                    .filter { it.loadKind == LoadKind.EXTERNAL_LOAD }
                    .forEach { seg ->
                        val load = seg.loadKg ?: return@forEach
                        val reps = seg.reps
                        if (load > 0.0 && (reps == null || reps > 0)) {
                            if (sessionMaxLoad == null || load > sessionMaxLoad!!) {
                                sessionMaxLoad = load
                                sessionBestRepsAtMax = reps
                            } else if (load == sessionMaxLoad && reps != null && (sessionBestRepsAtMax == null || reps > sessionBestRepsAtMax!!)) {
                                sessionBestRepsAtMax = reps
                            }

                            if (maxLoadKg == null || load > maxLoadKg!!) {
                                maxLoadKg = load
                                maxLoadDateIso = session.localDateIso
                                maxLoadVariantName = entry.variantNameSnapshot
                                bestRepsAtMaxLoad = reps
                            } else if (load == maxLoadKg && reps != null && (bestRepsAtMaxLoad == null || reps > bestRepsAtMaxLoad!!)) {
                                bestRepsAtMaxLoad = reps
                            }

                            if (reps != null) {
                                val oneRm = estimatedOneRmKg(load, reps)
                                if (oneRm != null) {
                                    if (sessionBestOneRm == null || oneRm > sessionBestOneRm!!) {
                                        sessionBestOneRm = oneRm
                                    }
                                    if (bestEstOneRmKg == null || oneRm > bestEstOneRmKg!!) {
                                        bestEstOneRmKg = oneRm
                                        bestEstOneRmDateIso = session.localDateIso
                                        bestEstOneRmVariantName = entry.variantNameSnapshot
                                    }
                                }
                            }
                        }
                    }
            }

            if (workingSets.isNotEmpty()) {
                trendPoints += ExerciseTrendPoint(
                    sessionId = session.id,
                    localDateIso = session.localDateIso,
                    startedAtEpochMillis = session.startedAtEpochMillis,
                    variantId = entry.variantId,
                    variantName = entry.variantNameSnapshot,
                    maxLoadKg = sessionMaxLoad,
                    estimatedOneRmKg = sessionBestOneRm,
                    bestRepsAtMaxLoad = sessionBestRepsAtMax,
                    externalVolumeKg = sessionVolume,
                    completedWorkingSets = workingSets.size
                )
            }
        }

        return ExercisePersonalRecords(
            exerciseId = exerciseId,
            exerciseName = latestName,
            sessionCount = chronologicalPairs.map { it.first.id }.distinct().size,
            maxLoadKg = maxLoadKg,
            maxLoadDateIso = maxLoadDateIso,
            maxLoadVariantName = maxLoadVariantName,
            estimatedOneRmKg = bestEstOneRmKg,
            estimatedOneRmDateIso = bestEstOneRmDateIso,
            estimatedOneRmVariantName = bestEstOneRmVariantName,
            bestSetVolumeKg = bestSetVolumeKg,
            bestSetVolumeDateIso = bestSetVolumeDateIso,
            bestRepsAtMaxLoad = bestRepsAtMaxLoad,
            hasMixedVariants = variantSignatures.size > 1,
            trendPoints = trendPoints
        )
    }
}
