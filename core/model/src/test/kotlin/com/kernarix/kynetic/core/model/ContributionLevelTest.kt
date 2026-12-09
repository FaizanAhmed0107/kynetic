package com.kernarix.kynetic.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ContributionLevelTest {

    @Test
    fun contributionLevelsMapToExpectedDefaultWeights() {
        assertEquals(0.00, ContributionLevel.NONE.defaultWeight, 0.0)
        assertEquals(0.25, ContributionLevel.STABILIZER.defaultWeight, 0.0)
        assertEquals(0.50, ContributionLevel.MODERATE_CONTRIBUTOR.defaultWeight, 0.0)
        assertEquals(0.75, ContributionLevel.STRONG_SYNERGIST.defaultWeight, 0.0)
        assertEquals(1.00, ContributionLevel.PRIME_MOVER.defaultWeight, 0.0)
    }

    @Test
    fun fromLevelFallsBackToNoneForUnknownValues() {
        assertEquals(ContributionLevel.PRIME_MOVER, ContributionLevel.fromLevel(4))
        assertEquals(ContributionLevel.NONE, ContributionLevel.fromLevel(99))
    }
}
