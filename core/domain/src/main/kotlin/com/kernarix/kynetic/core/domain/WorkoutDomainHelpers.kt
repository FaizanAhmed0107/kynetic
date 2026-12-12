package com.kernarix.kynetic.core.domain

import com.kernarix.kynetic.core.common.UnitConverter
import com.kernarix.kynetic.core.model.LoadKind
import com.kernarix.kynetic.core.model.PerformedSet
import com.kernarix.kynetic.core.model.SetSegment
import com.kernarix.kynetic.core.model.SetType
import com.kernarix.kynetic.core.model.WeightUnit
import com.kernarix.kynetic.core.model.WorkoutSession
import com.kernarix.kynetic.core.model.WorkoutSessionSummary
import kotlin.math.roundToInt

object WeightDisplayConverter {

    fun kgToDisplay(kg: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> roundToTwoDecimals(kg)
        WeightUnit.LB -> roundToTwoDecimals(UnitConverter.kgToLb(kg))
    }

    fun displayToKg(displayValue: Double, unit: WeightUnit): Double {
        val raw = when (unit) {
            WeightUnit.KG -> displayValue
            WeightUnit.LB -> UnitConverter.lbToKg(displayValue)
        }
        return raw.coerceAtLeast(0.0)
    }

    fun stepIncrementDisplay(unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> 2.5
        WeightUnit.LB -> 5.0
    }

    fun stepWeightKg(currentKg: Double?, deltaSteps: Int, unit: WeightUnit): Double {
        val step = stepIncrementDisplay(unit)
        val currentDisplay = currentKg?.let { kgToDisplay(it, unit) } ?: 0.0
        val steppedDisplay = (currentDisplay + deltaSteps * step).coerceAtLeast(0.0)
        val roundedDisplay = UnitConverter.roundToIncrement(steppedDisplay, 0.5)
        return displayToKg(roundedDisplay, unit)
    }

    fun formatWeight(kg: Double, unit: WeightUnit): String {
        val display = kgToDisplay(kg, unit)
        val formatted = if (display % 1.0 == 0.0) {
            display.roundToInt().toString()
        } else if ((display * 10.0) % 1.0 == 0.0) {
            String.format(java.util.Locale.US, "%.1f", display)
        } else {
            String.format(java.util.Locale.US, "%.2f", display)
        }
        return formatted
    }

    private fun roundToTwoDecimals(value: Double): Double =
        (value * 100.0).roundToInt() / 100.0
}

object WorkoutValidation {

    fun validateSegmentValues(
        loadKg: Double?,
        reps: Int?,
        durationSeconds: Int?,
        distanceMeters: Double?,
        assistanceKg: Double?
    ): String? {
        if (loadKg != null && (!loadKg.isFinite() || loadKg < 0.0 || loadKg > 2000.0)) {
            return "Load must be between 0 and 2000 kg."
        }
        if (reps != null && (reps < 0 || reps > 1000)) {
            return "Reps must be between 0 and 1000."
        }
        if (durationSeconds != null && (durationSeconds < 0 || durationSeconds > 86_400)) {
            return "Duration must be between 0 and 86,400 seconds."
        }
        if (distanceMeters != null && (!distanceMeters.isFinite() || distanceMeters < 0.0)) {
            return "Distance cannot be negative."
        }
        if (assistanceKg != null && (!assistanceKg.isFinite() || assistanceKg < 0.0 || assistanceKg > 500.0)) {
            return "Assistance load must be between 0 and 500 kg."
        }
        return null
    }

    fun validateSetMetrics(rpe: Double?, rir: Int?, restSecondsAfter: Int?): String? {
        if (rpe != null && (!rpe.isFinite() || rpe < 1.0 || rpe > 10.0)) {
            return "RPE must be between 1.0 and 10.0."
        }
        if (rir != null && (rir < 0 || rir > 10)) {
            return "RIR must be between 0 and 10."
        }
        if (restSecondsAfter != null && (restSecondsAfter < 0 || restSecondsAfter > 7200)) {
            return "Rest duration must be non-negative."
        }
        return null
    }
}

object WorkoutSummaryCalculator {

    fun externalVolumeLoadKg(segment: SetSegment): Double {
        if (segment.loadKind != LoadKind.EXTERNAL_LOAD) return 0.0
        val load = segment.loadKg ?: return 0.0
        val reps = segment.reps ?: return 0.0
        if (load <= 0.0 || reps <= 0) return 0.0
        return load * reps
    }

    fun externalVolumeLoadKg(set: PerformedSet): Double {
        if (!set.isCompleted) return 0.0
        return set.segments.sumOf(::externalVolumeLoadKg)
    }

    fun summarize(session: WorkoutSession): WorkoutSessionSummary {
        val completedSets = session.entries.flatMap { it.sets }.filter { it.isCompleted }
        val totalSegments = completedSets.sumOf { it.segments.size }
        val volumeKg = completedSets.sumOf(::externalVolumeLoadKg)
        return WorkoutSessionSummary(
            id = session.id,
            name = session.name?.takeIf { it.isNotBlank() } ?: "Workout",
            startedAtEpochMillis = session.startedAtEpochMillis,
            endedAtEpochMillis = session.endedAtEpochMillis,
            localDateIso = session.localDateIso,
            status = session.status,
            exerciseCount = session.entries.size,
            completedSetCount = completedSets.size,
            totalSegmentCount = totalSegments,
            externalVolumeKg = volumeKg
        )
    }

    fun resolveDefaultSetTypeForExercise(
        isBodyweight: Boolean,
        isTimed: Boolean,
        segmentCount: Int,
        requested: SetType?
    ): SetType {
        if (requested != null) return requested
        if (segmentCount > 1) return SetType.DROP
        if (isTimed) return SetType.TIMED
        if (isBodyweight) return SetType.BODYWEIGHT
        return SetType.WORKING
    }
}
