package com.datathecodie.witgrid.ui.screens.home

import com.datathecodie.witgrid.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeLabelsTest {
    @Test
    fun streakChipIsHiddenOnlyWhenThereAreNoStreakDays() {
        assertFalse(shouldShowHomeStreak(0))
        assertTrue(shouldShowHomeStreak(1))
        assertTrue(shouldShowHomeStreak(7))
    }

    @Test
    fun gameSubtitleUsesNewForIntroAndLevelForStartedGames() {
        assertEquals(R.string.home_game_new, homeGameSubtitleResourceId(isIntro = true))
        assertEquals(R.string.home_next_level, homeGameSubtitleResourceId(isIntro = false))
    }
}
