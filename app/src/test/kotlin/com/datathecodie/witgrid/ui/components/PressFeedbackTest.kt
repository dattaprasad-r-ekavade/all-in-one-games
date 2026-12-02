package com.datathecodie.witgrid.ui.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PressFeedbackTest {
    @Test
    fun pressedScaleUsesPressedAndRestingValues() {
        assertEquals(0.96f, pressedScale(isPressed = true, reduceMotion = false))
        assertEquals(1f, pressedScale(isPressed = false, reduceMotion = false))
    }

    @Test
    fun reduceMotionKeepsPressedScaleAtRest() {
        assertEquals(1f, pressedScale(isPressed = true, reduceMotion = true))
        assertEquals(1f, pressedScale(isPressed = false, reduceMotion = true))
    }
}
