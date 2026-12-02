package com.datathecodie.witgrid.ui.screens.game

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class GamePagePlayLabelTest {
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
            LevelRef("binary", "BI-EASY-001", Pack.EASY, levelNumber = 1L),
        )

        assertEquals(R.string.gamepage_play, label.buttonResourceId)
        assertEquals(1L, label.levelNumber)
    }
}
