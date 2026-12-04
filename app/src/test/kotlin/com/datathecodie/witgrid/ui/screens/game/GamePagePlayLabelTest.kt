package com.datathecodie.witgrid.ui.screens.game

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GamePagePlayLabelTest {
    @Test
    fun packChipsKeepOneRowWhenMeasuredLabelsAndGapsFit() {
        assertEquals(4, packChipColumnCount(332, chipWidth = 80, spacing = 4, packCount = 4))
        assertEquals(2, packChipColumnCount(331, chipWidth = 80, spacing = 4, packCount = 4))
        assertEquals(1, packChipColumnCount(163, chipWidth = 80, spacing = 4, packCount = 4))
        assertEquals(1, packChipColumnCount(332, chipWidth = 80, spacing = 4, packCount = 1))
    }

    @Test
    fun introPlayButtonUsesPlainPlayLabelWithoutLevelText() {
        val label = gamePagePlayLabel(
            LevelRef("binary", "BI-INTRO-001", Pack.EASY, introCoachLineResourceId = 1),
        )

        assertEquals(R.string.gamepage_play, label.buttonResourceId)
        assertNull(label.levelNumber)
    }

    @Test
    fun numberedLevelKeepsItsLevelNumber() {
        val label = gamePagePlayLabel(
            LevelRef("binary", "BI-EASY-9999", Pack.EASY, levelNumber = 9999L),
        )

        assertEquals(R.string.gamepage_play, label.buttonResourceId)
        assertEquals(9999L, label.levelNumber)
    }

    @Test
    fun englishWordsNoticeIsLimitedToWordGamesInNonEnglishLocales() {
        assertTrue(shouldShowEnglishWordsNotice("wordsearch", "fr"))
        assertTrue(shouldShowEnglishWordsNotice("hangman", "ja"))
        assertFalse(shouldShowEnglishWordsNotice("wordsearch", "en"))
        assertFalse(shouldShowEnglishWordsNotice("hangman", "en"))
        assertFalse(shouldShowEnglishWordsNotice("binary", "fr"))
    }
}
