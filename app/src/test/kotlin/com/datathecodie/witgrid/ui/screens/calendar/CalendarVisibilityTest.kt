package com.datathecodie.witgrid.ui.screens.calendar

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CalendarVisibilityTest {
    @Test
    fun hidesStreakStatusWhenEitherCountWouldBeZero() {
        assertFalse(shouldShowCalendarStreakStatus(0, 0))
        assertFalse(shouldShowCalendarStreakStatus(3, 0))
        assertFalse(shouldShowCalendarStreakStatus(0, 1))
    }

    @Test
    fun showsStreakStatusWhenBothCountsArePositive() {
        assertTrue(shouldShowCalendarStreakStatus(3, 1))
    }
}
