package com.datathecodie.witgrid.games.checkers

import org.junit.Assert.assertEquals
import org.junit.Test

class CheckersMotionTest {
    @Test fun discPositionInterpolatesAndClamps() {
        val from = CheckersMotion.Point(0f, 4f)
        val to = CheckersMotion.Point(8f, 12f)
        assertEquals(from, CheckersMotion.position(from, to, -1f))
        assertEquals(CheckersMotion.Point(4f, 8f), CheckersMotion.position(from, to, 0.5f))
        assertEquals(to, CheckersMotion.position(from, to, 2f))
    }

    @Test fun allMotionTimingsHonorReducedMotion() {
        assertEquals(120, CheckersMotion.moveDurationMillis(false))
        assertEquals(220, CheckersMotion.captureDurationMillis(false))
        assertEquals(220, CheckersMotion.crownDurationMillis(false))
        assertEquals(0, CheckersMotion.moveDurationMillis(true))
        assertEquals(0, CheckersMotion.captureDurationMillis(true))
    }
}
