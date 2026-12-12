package com.kernarix.kynetic.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterTest {

    @Test
    fun kgToLbAndBackPreservesValue() {
        val kg = 100.0
        val lb = UnitConverter.kgToLb(kg)
        assertEquals(220.46226, lb, 0.001)
        assertEquals(kg, UnitConverter.lbToKg(lb), 0.0001)
    }

    @Test
    fun roundToIncrementRoundsNearestStep() {
        assertEquals(62.5, UnitConverter.roundToIncrement(62.3, 2.5), 0.0001)
        assertEquals(60.0, UnitConverter.roundToIncrement(61.1, 2.5), 0.0001)
    }
}
