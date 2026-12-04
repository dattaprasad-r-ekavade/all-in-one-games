package com.datathecodie.witgrid.games.mancala

import org.junit.Assert.assertEquals
import org.junit.Test

class MancalaMotionTest {
    @Test fun sowOrderSkipsTheOtherPlayersStore() {
        assertEquals(listOf(6, 7, 8, 9), MancalaMotion.sowOrder(5, 0, 4))
        assertEquals(listOf(0, 1), MancalaMotion.sowOrder(12, 0, 2))
        assertEquals(listOf(13, 0, 1, 2), MancalaMotion.sowOrder(12, 1, 4))
        assertEquals(listOf(7, 8), MancalaMotion.sowOrder(5, 1, 2))
    }

    @Test fun hopOffsetsAreSequentialAndMotionCanBeDisabled() {
        assertEquals(240, MancalaMotion.hopOffsetMillis(2))
        assertEquals(120, MancalaMotion.hopDurationMillis(false))
        assertEquals(0, MancalaMotion.hopDurationMillis(true))
    }
}
