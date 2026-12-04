package com.datathecodie.witgrid.games.mancala

import org.junit.Assert.assertEquals
import org.junit.Test

class MancalaMotionTest {
    @Test fun sowOrderSkipsTheOtherPlayersStore() {
        assertEquals(listOf(6, 8, 9, 10), MancalaMotion.sowOrder(5, 0, 4))
        assertEquals(listOf(13, 0, 1, 2), MancalaMotion.sowOrder(12, 1, 4))
    }

    @Test fun hopOffsetsAreSequentialAndMotionCanBeDisabled() {
        assertEquals(240, MancalaMotion.hopOffsetMillis(2))
        assertEquals(120, MancalaMotion.hopDurationMillis(false))
        assertEquals(0, MancalaMotion.hopDurationMillis(true))
    }
}
