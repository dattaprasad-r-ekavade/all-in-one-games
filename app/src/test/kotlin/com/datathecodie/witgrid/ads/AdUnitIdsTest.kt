package com.datathecodie.witgrid.ads

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** AGENTS.md rule 2: builds made by `check` (no production flag) must carry only Google's test ad IDs. */
class AdUnitIdsTest {
    @Test
    fun buildsWithoutTheProductionFlagUseGoogleTestIds() {
        assertEquals(TestAdIds.APPLICATION, AdUnitIds.APPLICATION)
        assertEquals(TestAdIds.INTERSTITIAL, AdUnitIds.INTERSTITIAL)
        assertEquals(TestAdIds.REWARDED, AdUnitIds.REWARDED)
        assertEquals(TestAdIds.BANNER, AdUnitIds.BANNER)
    }
}
