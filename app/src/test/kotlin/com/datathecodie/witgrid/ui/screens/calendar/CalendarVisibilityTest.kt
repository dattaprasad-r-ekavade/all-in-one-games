package com.datathecodie.witgrid.ui.screens.calendar

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CalendarVisibilityTest {
    @Test
    fun hidesStreakLineWithoutAStreak() {
        assertEquals(CalendarStreakLine.HIDDEN, calendarStreakLine(0, 0))
        assertEquals(CalendarStreakLine.HIDDEN, calendarStreakLine(0, 1))
    }

    @Test
    fun showsDaysOnlyWhenNoFreezeIsLeft() {
        assertEquals(CalendarStreakLine.DAYS_ONLY, calendarStreakLine(3, 0))
    }

    @Test
    fun showsDaysAndFreezesWhenBothArePositive() {
        assertEquals(CalendarStreakLine.DAYS_AND_FREEZES, calendarStreakLine(3, 1))
    }
}
