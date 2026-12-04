package com.datathecodie.witgrid.games.dotsboxes

import org.junit.Assert.assertEquals
import org.junit.Test

class DotsBoxesMotionTest {
    @Test fun lineGrowthInterpolatesAndClamps() {
        val start = DotsBoxesMotion.Point(2f, 4f)
        val end = DotsBoxesMotion.Point(12f, 24f)
        assertEquals(start, DotsBoxesMotion.lineEnd(start, end, -1f))
        assertEquals(DotsBoxesMotion.Point(7f, 14f), DotsBoxesMotion.lineEnd(start, end, 0.5f))
        assertEquals(end, DotsBoxesMotion.lineEnd(start, end, 2f))
    }

    @Test fun durationsRespectReduceMotion() {
        assertEquals(120, DotsBoxesMotion.lineDurationMillis(false))
        assertEquals(0, DotsBoxesMotion.lineDurationMillis(true))
        assertEquals(220, DotsBoxesMotion.boxDurationMillis(false))
        assertEquals(0, DotsBoxesMotion.boxDurationMillis(true))
    }
}
