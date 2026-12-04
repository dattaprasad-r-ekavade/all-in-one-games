package com.datathecodie.witgrid.ui.howtoplay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HowToPlayPolicyTest {
    @Test
    fun firstUnseenGameShowsOnlyAfterPlayerDataLoads() {
        assertFalse(shouldAutoShow("crowns", emptySet(), false))
        assertTrue(shouldAutoShow("crowns", emptySet(), true))
        assertFalse(shouldAutoShow("crowns", setOf("crowns"), true))
    }
}
