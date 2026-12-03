package com.datathecodie.witgrid.ui.style

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MotionTest {
    @Test
    fun motionDurationIsZeroOnlyForReducedMotion() {
        assertEquals(220, motionDuration(220, reduceMotion = false))
        assertEquals(0, motionDuration(220, reduceMotion = true))
    }
}
