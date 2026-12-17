package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.model.AnalyticsDateRange
import com.kernarix.kynetic.core.model.DateRangePreset
import com.kernarix.kynetic.core.model.ExerciseImprovementSummary
import com.kernarix.kynetic.core.model.ExerciseMetricProgress
import com.kernarix.kynetic.core.model.ExerciseProgressMetric
import com.kernarix.kynetic.core.model.ExerciseSessionMetricPoint
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.MuscleProgressSummary
import com.kernarix.kynetic.core.model.PerformanceReport
import com.kernarix.kynetic.core.model.PerformanceSummaryStats
import com.kernarix.kynetic.core.model.PerformanceTimeframe
import com.kernarix.kynetic.core.model.PerformanceTimelineBucket
import com.kernarix.kynetic.core.model.PeriodMuscleExposureSummary
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WorkoutExerciseEntry
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.round

object PerformanceAnalyticsCalculator {

    private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd")

    fun percentChange(baseline: Double, current: Double): Double? {
        if (!baseline.isFinite() || !current.isFinite() || baseline <= 0.0) return null
        val raw = ((current - baseline) / baseline) * 100.0
        val rounded = round(raw * 10.0) / 10.0
        return if (rounded == -0.0) 0.0 else rounded
    }

    fun rangesForTimeframe(
        timeframe: PerformanceTimeframe,
        anchorLocalDateIso: String,
        allCompletedSessions: List<WorkoutSession>
    ): Pair<AnalyticsDateRange, AnalyticsDateRange?> {
        val anchor = LocalDate.parse(anchorLocalDateIso)
        return when (timeframe) {
            PerformanceTimeframe.SEVEN_DAYS -> {
                val current = AnalyticsDateRange(
                    preset = DateRangePreset.WEEK,
                    startLocalDateIso = anchor.minusDays(6).toString(),
                    endLocalDateIso = anchor.toString()
                )
                current to DateRangeHelper.previousEquivalentPeriod(current)
            }
            PerformanceTimeframe.THIRTY_DAYS -> {
                val current = AnalyticsDateRange(
                    preset = DateRangePreset.MONTH,
                    startLocalDateIso = anchor.minusDays(29).toString(),
                    endLocalDateIso = anchor.toString()
                )
                current to DateRangeHelper.previousEquivalentPeriod(current)
            }
            PerformanceTimeframe.NINETY_DAYS -> {
                val current = AnalyticsDateRange(
                    preset = DateRangePreset.CUSTOM,
                    startLocalDateIso = anchor.minusDays(89).toString(),
                    endLocalDateIso = anchor.toString()
                )
                current to DateRangeHelper.previousEquivalentPeriod(current)
            }
            PerformanceTimeframe.ALL_TIME -> {
                val completedDates = allCompletedSessions
                    .filter { it.status == WorkoutSessionStatus.COMPLETED }
                    .map { it.localDateIso }
                val earliest = completedDates.minOrNull() ?: anchorLocalDateIso
                val latest = completedDates.maxOrNull()?.let { maxOf(it, anchorLocalDateIso) } ?: anchorLocalDateIso
                val current = AnalyticsDateRange(
                    preset = DateRangePreset.CUSTOM,
                    startLocalDateIso = earliest,
                    endLocalDateIso = latest
                )
                current to null
            }
        }
    }

    fun buildReport(
        timeframe: PerformanceTimeframe,
        anchorLocalDateIso: String,
        allSessions: List<WorkoutSession>,
        includeWarmups: Boolean,
        currentExposure: PeriodMuscleExposureSummary? = null,
        previousExposure: PeriodMuscleExposureSummary? = null
    ): PerformanceReport {
        val allCompleted = allSessions
            .filter { it.status == WorkoutSessionStatus.COMPLETED }
            .sortedBy { it.startedAtEpochMillis }

        val (currentRange, comparisonRange) = rangesForTimeframe(
            timeframe = timeframe,
            anchorLocalDateIso = anchorLocalDateIso,
            allCompletedSessions = allCompleted
        )

        val scopedSessions = allCompleted.filter {
            DateRangeHelper.contains(currentRange, it.localDateIso)
        }

        val currentSummary = TrainingFrequencyCalculator.summarizePeriod(
            range = currentRange,
            sessions = allCompleted,
            includeWarmups = includeWarmups
        )

        val previousSummary = comparisonRange?.let { prev ->
            TrainingFrequencyCalculator.summarizePeriod(
                range = prev,
                sessions = allCompleted,
                includeWarmups = includeWarmups
            )
        }

        val exerciseImprovements = computeExerciseImprovements(
            scopedSessions = scopedSessions,
            includeWarmups = includeWarmups
        )

        val strengthTrackedGains = exerciseImprovements.mapNotNull { improvement ->
            when {
                improvement.estimatedOneRmProgress.percentChange != null ->
                    improvement.estimatedOneRmProgress.percentChange
                improvement.maxLoadProgress.percentChange != null ->
                    improvement.maxLoadProgress.percentChange
                else -> null
            }
        }
        val avgStrengthPercent = if (strengthTrackedGains.isNotEmpty()) {
            val rawAvg = strengthTrackedGains.average()
            val rounded = round(rawAvg * 10.0) / 10.0
            if (rounded == -0.0) 0.0 else rounded
        } else {
            null
        }

        val comparisonLabel = when (timeframe) {
            PerformanceTimeframe.SEVEN_DAYS -> "vs prior 7d"
            PerformanceTimeframe.THIRTY_DAYS -> "vs prior 30d"
            PerformanceTimeframe.NINETY_DAYS -> "vs prior 90d"
            PerformanceTimeframe.ALL_TIME -> "All-time totals"
        }

        val summaryStats = PerformanceSummaryStats(
            timeframe = timeframe,
            currentRange = currentRange,
            comparisonRange = comparisonRange,
            comparisonLabel = comparisonLabel,
            sessionCount = currentSummary.sessionCount,
            previousSessionCount = previousSummary?.sessionCount ?: 0,
            sessionCountPercentChange = previousSummary?.let {
                percentChange(it.sessionCount.toDouble(), currentSummary.sessionCount.toDouble())
            },
            trainingDaysCount = currentSummary.trainingDaysCount,
            previousTrainingDaysCount = previousSummary?.trainingDaysCount ?: 0,
            workingSetCount = currentSummary.workingSetCount,
            previousWorkingSetCount = previousSummary?.workingSetCount ?: 0,
            workingSetPercentChange = previousSummary?.let {
                percentChange(it.workingSetCount.toDouble(), currentSummary.workingSetCount.toDouble())
            },
            totalReps = currentSummary.totalReps,
            previousTotalReps = previousSummary?.totalReps ?: 0,
            totalRepsPercentChange = previousSummary?.let {
                percentChange(it.totalReps.toDouble(), currentSummary.totalReps.toDouble())
            },
            externalVolumeKg = roundTwo(currentSummary.externalVolumeKg),
            previousExternalVolumeKg = roundTwo(previousSummary?.externalVolumeKg ?: 0.0),
            volumePercentChange = previousSummary?.let {
                percentChange(it.externalVolumeKg, currentSummary.externalVolumeKg)
            },
            avgStrengthPercentChange = avgStrengthPercent,
            strengthTrackedExerciseCount = strengthTrackedGains.size,
            hasNonExternalSegments = currentSummary.hasNonExternalSegments,
            totalCompletedSessionsAllTime = allCompleted.size
        )

        val timelineBuckets = buildTimelineBuckets(
            range = currentRange,
            timeframe = timeframe,
            scopedSessions = scopedSessions,
            includeWarmups = includeWarmups
        )

        val muscleProgress = buildMuscleProgress(
            currentExposure = currentExposure,
            previousExposure = previousExposure
        )

        return PerformanceReport(
            summary = summaryStats,
            timelineBuckets = timelineBuckets,
            exerciseImprovements = exerciseImprovements,
            muscleProgress = muscleProgress
        )
    }

    fun buildTimelineBuckets(
        range: AnalyticsDateRange,
        timeframe: PerformanceTimeframe,
        scopedSessions: List<WorkoutSession>,
        includeWarmups: Boolean
    ): List<PerformanceTimelineBucket> {
        if (scopedSessions.isEmpty()) return emptyList()

        val startDate = LocalDate.parse(range.startLocalDateIso)
        val endDate = LocalDate.parse(range.endLocalDateIso)
        val spanDays = (ChronoUnit.DAYS.between(startDate, endDate) + 1L).coerceAtLeast(1L)

        if (timeframe == PerformanceTimeframe.SEVEN_DAYS && spanDays <= 7L) {
            return buildDailyBuckets(startDate, endDate, scopedSessions, includeWarmups)
        }

        if (spanDays > 10L) {
            val weekly = buildWeeklyBuckets(startDate, endDate, scopedSessions, includeWarmups)
            val nonEmptyWeeks = weekly.count { it.sessionCount > 0 }
            if (nonEmptyWeeks >= 2) {
                return weekly
            }
        }

        // Fallback to active-day progression when sessions are clustered within a short window
        val byDate = scopedSessions.groupBy { it.localDateIso }.toSortedMap()
        return byDate.map { (dateIso, daySessions) ->
            val date = LocalDate.parse(dateIso)
            summarizeBucket(
                label = date.format(shortDateFormatter),
                startDateIso = dateIso,
                endDateIso = dateIso,
                sessions = daySessions,
                includeWarmups = includeWarmups
            )
        }
    }

    private fun buildDailyBuckets(
        startDate: LocalDate,
        endDate: LocalDate,
        scopedSessions: List<WorkoutSession>,
        includeWarmups: Boolean
    ): List<PerformanceTimelineBucket> {
        val byDate = scopedSessions.groupBy { it.localDateIso }
        val result = mutableListOf<PerformanceTimelineBucket>()
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val iso = cursor.toString()
            result += summarizeBucket(
                label = cursor.format(shortDateFormatter),
                startDateIso = iso,
                endDateIso = iso,
                sessions = byDate[iso].orEmpty(),
                includeWarmups = includeWarmups
            )
            cursor = cursor.plusDays(1L)
        }
        return result
    }

    private fun buildWeeklyBuckets(
        startDate: LocalDate,
        endDate: LocalDate,
        scopedSessions: List<WorkoutSession>,
        includeWarmups: Boolean
    ): List<PerformanceTimelineBucket> {
        val firstSessionDate = scopedSessions.minOf { LocalDate.parse(it.localDateIso) }
        val effectiveStart = if (firstSessionDate.isAfter(startDate)) firstSessionDate else startDate
        var weekStart = effectiveStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val buckets = mutableListOf<PerformanceTimelineBucket>()

        while (!weekStart.isAfter(endDate)) {
            val weekEnd = minOf(weekStart.plusDays(6L), endDate)
            val clampedStart = maxOf(weekStart, startDate)
            val startIso = clampedStart.toString()
            val endIso = weekEnd.toString()
            val weekSessions = scopedSessions.filter {
                it.localDateIso >= startIso && it.localDateIso <= endIso
            }
            buckets += summarizeBucket(
                label = clampedStart.format(shortDateFormatter),
                startDateIso = startIso,
                endDateIso = endIso,
                sessions = weekSessions,
                includeWarmups = includeWarmups
            )
            weekStart = weekStart.plusWeeks(1L)
        }
        return buckets
    }

    private fun summarizeBucket(
        label: String,
        startDateIso: String,
        endDateIso: String,
        sessions: List<WorkoutSession>,
        includeWarmups: Boolean
    ): PerformanceTimelineBucket {
        val volume = VolumeLoadCalculator.periodExternalVolumeKg(sessions, includeWarmups)
        val workingSets = VolumeLoadCalculator.workingSetCount(sessions, includeWarmups)
        val totalReps = VolumeLoadCalculator.totalReps(sessions, includeWarmups)
        return PerformanceTimelineBucket(
            label = label,
            startDateIso = startDateIso,
            endDateIso = endDateIso,
            sessionCount = sessions.size,
            externalVolumeKg = roundTwo(volume),
            workingSetCount = workingSets,
            totalReps = totalReps
        )
    }

    fun computeExerciseImprovements(
        scopedSessions: List<WorkoutSession>,
        includeWarmups: Boolean = false
    ): List<ExerciseImprovementSummary> {
        val completedChronological = scopedSessions
            .filter { it.status == WorkoutSessionStatus.COMPLETED }
            .sortedBy { it.startedAtEpochMillis }

        val entriesByExercise = linkedMapOf<String, MutableList<Pair<WorkoutSession, WorkoutExerciseEntry>>>()
        completedChronological.forEach { session ->
            session.entries.forEach { entry ->
                entriesByExercise.getOrPut(entry.exerciseId) { mutableListOf() }
                    .add(session to entry)
            }
        }

        return entriesByExercise.mapNotNull { (exerciseId, pairs) ->
            computeExerciseImprovement(exerciseId, pairs, includeWarmups)
        }.sortedWith(
            compareByDescending<ExerciseImprovementSummary> { it.primaryPercentChange != null }
                .thenByDescending { it.primaryPercentChange ?: Double.NEGATIVE_INFINITY }
                .thenByDescending { it.sessionCount }
                .thenBy { it.exerciseName }
        )
    }

    private fun computeExerciseImprovement(
        exerciseId: String,
        chronologicalPairs: List<Pair<WorkoutSession, WorkoutExerciseEntry>>,
        includeWarmups: Boolean
    ): ExerciseImprovementSummary? {
        val variantSignatures = linkedSetOf<String?>()
        val points = mutableListOf<ExerciseSessionMetricPoint>()
        val latestName = chronologicalPairs.last().second.exerciseNameSnapshot

        chronologicalPairs.forEach { (session, entry) ->
            val relevantSets = entry.sets.filter { set ->
                set.isCompleted && (includeWarmups || set.setType != SetType.WARMUP)
            }
            if (relevantSets.isEmpty()) return@forEach

            variantSignatures += entry.variantId
            var sessionMaxLoad: Double? = null
            var sessionBestRepsAtMax: Int? = null
            var sessionBestOneRm: Double? = null
            var sessionVolume = 0.0
            var sessionReps = 0

            relevantSets.forEach { set ->
                sessionVolume += VolumeLoadCalculator.setExternalVolumeKg(set, includeWarmups)
                sessionReps += set.segments.sumOf { (it.reps ?: 0).coerceAtLeast(0) }

                if (set.setType == SetType.WARMUP) return@forEach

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

                            if (reps != null) {
                                val oneRm = PersonalRecordCalculator.estimatedOneRmKg(load, reps)
                                if (oneRm != null && (sessionBestOneRm == null || oneRm > sessionBestOneRm!!)) {
                                    sessionBestOneRm = oneRm
                                }
                            }
                        }
                    }
            }

            points += ExerciseSessionMetricPoint(
                sessionId = session.id,
                localDateIso = session.localDateIso,
                startedAtEpochMillis = session.startedAtEpochMillis,
                variantId = entry.variantId,
                variantName = entry.variantNameSnapshot,
                estimatedOneRmKg = sessionBestOneRm,
                maxLoadKg = sessionMaxLoad,
                externalVolumeKg = roundTwo(sessionVolume),
                totalReps = sessionReps,
                completedWorkingSets = relevantSets.size,
                bestRepsAtMaxLoad = sessionBestRepsAtMax
            )
        }

        if (points.isEmpty()) return null

        val oneRmProgress = buildMetricProgress(
            metric = ExerciseProgressMetric.ESTIMATED_ONE_RM,
            points = points,
            extractor = { it.estimatedOneRmKg }
        )
        val maxLoadProgress = buildMetricProgress(
            metric = ExerciseProgressMetric.MAX_LOAD,
            points = points,
            extractor = { it.maxLoadKg }
        )
        val volumeProgress = buildMetricProgress(
            metric = ExerciseProgressMetric.SESSION_VOLUME,
            points = points,
            extractor = { it.externalVolumeKg.takeIf { v -> v > 0.0 } }
        )
        val repsProgress = buildMetricProgress(
            metric = ExerciseProgressMetric.TOTAL_REPS,
            points = points,
            extractor = { it.totalReps.takeIf { r -> r > 0 }?.toDouble() }
        )

        val primaryProgress = when {
            oneRmProgress.percentChange != null -> oneRmProgress
            maxLoadProgress.percentChange != null -> maxLoadProgress
            volumeProgress.percentChange != null -> volumeProgress
            repsProgress.percentChange != null -> repsProgress
            oneRmProgress.latestValue != null -> oneRmProgress
            maxLoadProgress.latestValue != null -> maxLoadProgress
            volumeProgress.latestValue != null -> volumeProgress
            else -> repsProgress
        }

        return ExerciseImprovementSummary(
            exerciseId = exerciseId,
            exerciseName = latestName,
            sessionCount = points.map { it.sessionId }.distinct().size,
            firstDateIso = points.firstOrNull()?.localDateIso,
            latestDateIso = points.lastOrNull()?.localDateIso,
            hasMixedVariants = variantSignatures.size > 1,
            primaryMetric = primaryProgress.metric,
            primaryPercentChange = primaryProgress.percentChange,
            estimatedOneRmProgress = oneRmProgress,
            maxLoadProgress = maxLoadProgress,
            volumeProgress = volumeProgress,
            repsProgress = repsProgress,
            points = points
        )
    }

    private fun buildMetricProgress(
        metric: ExerciseProgressMetric,
        points: List<ExerciseSessionMetricPoint>,
        extractor: (ExerciseSessionMetricPoint) -> Double?
    ): ExerciseMetricProgress {
        val datedValues = points.mapNotNull { point ->
            val value = extractor(point)?.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
            point.localDateIso to value
        }
        if (datedValues.isEmpty()) {
            return ExerciseMetricProgress(
                metric = metric,
                baselineValue = null,
                latestValue = null,
                bestValue = null,
                bestDateIso = null,
                absoluteDelta = null,
                percentChange = null
            )
        }
        val baseline = datedValues.first().second
        val latest = datedValues.last().second
        val best = datedValues.maxBy { it.second }
        val delta = if (datedValues.size >= 2) roundTwo(latest - baseline) else null
        val pct = if (datedValues.size >= 2) percentChange(baseline, latest) else null
        return ExerciseMetricProgress(
            metric = metric,
            baselineValue = roundTwo(baseline),
            latestValue = roundTwo(latest),
            bestValue = roundTwo(best.second),
            bestDateIso = best.first,
            absoluteDelta = delta,
            percentChange = pct
        )
    }

    fun buildMuscleProgress(
        currentExposure: PeriodMuscleExposureSummary?,
        previousExposure: PeriodMuscleExposureSummary?
    ): List<MuscleProgressSummary> {
        if (currentExposure == null) return emptyList()
        val prevById = previousExposure?.muscles?.associateBy { it.muscle.id }.orEmpty()
        return currentExposure.muscles
            .mapNotNull { current ->
                val prev = prevById[current.muscle.id]
                val prevScore = prev?.rawExposureScore ?: 0.0
                if (current.rawExposureScore <= 0.0 && prevScore <= 0.0) return@mapNotNull null
                MuscleProgressSummary(
                    muscleId = current.muscle.id,
                    displayName = current.muscle.commonName ?: current.muscle.name,
                    anatomicalName = current.muscle.name,
                    currentExposureScore = current.rawExposureScore,
                    previousExposureScore = prevScore,
                    percentChange = percentChange(prevScore, current.rawExposureScore),
                    currentSetCount = current.contributingSetCount,
                    previousSetCount = prev?.contributingSetCount ?: 0
                )
            }
            .sortedWith(
                compareByDescending<MuscleProgressSummary> { it.currentExposureScore }
                    .thenByDescending { it.percentChange ?: Double.NEGATIVE_INFINITY }
                    .thenBy { it.displayName }
            )
    }

    private fun roundTwo(value: Double): Double {
        val rounded = round(value * 100.0) / 100.0
        return if (rounded == -0.0) 0.0 else rounded
    }
}
