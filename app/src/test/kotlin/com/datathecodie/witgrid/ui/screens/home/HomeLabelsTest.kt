package com.datathecodie.witgrid.ui.screens.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeLabelsTest {
    @Test
    fun dailySummaryStacksWhenWidthIsTightForTheFontScale() {
        assertFalse(shouldStackDailySummary(264f, 1f))
        assertTrue(shouldStackDailySummary(264f, 1.15f))
        assertFalse(shouldStackDailySummary(307f, 1.15f))
        assertTrue(shouldStackDailySummary(355f, 2f))
    }

    @Test
    fun streakChipIsHiddenOnlyWhenThereAreNoStreakDays() {
        assertFalse(shouldShowHomeStreak(0))
        assertTrue(shouldShowHomeStreak(1))
        assertTrue(shouldShowHomeStreak(7))
    }

    @Test
    fun onlyGamesAtTheirIntroShowTheNewBadge() {
        assertTrue(isNewHomeGame(isIntro = true))
        assertFalse(isNewHomeGame(isIntro = false))
    }

    @Test
    fun dailySummaryCountsCompletedGamesAndChoosesFirstUnfinished() {
        assertEquals(
            DailySummary(done = 2, total = 4, firstUnfinished = "binary"),
            dailySummary(
                dailyGameIds = listOf("crowns", "binary", "path", "sudoku"),
                completedIds = setOf("crowns", "sudoku"),
            ),
        )
    }

    @Test
    fun dailySummaryHasNoFirstUnfinishedWhenAllAreDone() {
        assertEquals(
            DailySummary(done = 2, total = 2, firstUnfinished = null),
            dailySummary(listOf("crowns", "binary"), setOf("crowns", "binary")),
        )
    }
}
