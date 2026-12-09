package com.kernarix.kynetic.core.common

import kotlin.math.roundToInt

object UnitConverter {
    private const val KG_TO_LB_FACTOR = 2.20462262185

    fun kgToLb(kg: Double): Double = kg * KG_TO_LB_FACTOR

    fun lbToKg(lb: Double): Double = lb / KG_TO_LB_FACTOR

    fun roundToIncrement(value: Double, increment: Double): Double {
        if (increment <= 0.0) return value
        return ((value / increment).roundToInt()) * increment
    }
}
