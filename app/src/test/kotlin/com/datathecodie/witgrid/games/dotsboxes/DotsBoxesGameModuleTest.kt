package com.datathecodie.witgrid.games.dotsboxes

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.reversi.ReversiGameModule
import com.datathecodie.witgrid.ui.theme.Colourway
import com.datathecodie.witgrid.ui.theme.witgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DotsBoxesGameModuleTest {
    @Test
    fun exposesBoardCategoryAndMatchResources() {
        val module = DotsBoxesGameModule

        assertSame(DotsBoxesEngine, module.engine)
        assertEquals("dotsboxes", module.id)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_dotsboxes, module.nameResourceId)
        assertEquals(R.string.play_rules_dotsboxes, module.rulesResourceId)
        assertEquals(R.string.intro_coach_dotsboxes, module.introCoachLineResourceId)

        val opening = module.levelRef(Pack.EASY, 1L)
        assertEquals(R.string.intro_coach_dotsboxes, opening.introCoachLineResourceId)
        assertNull(module.nextLevelRef(opening).introCoachLineResourceId)
        for (pack in Pack.entries - Pack.EASY) {
            assertNull(module.levelRef(pack, 1L).introCoachLineResourceId)
        }
    }

    @Test
    fun keepsTheComputerMoveMarkUntilThePlayerMoves() {
        assertTrue(DotsBoxesGameModule.keepsComputerMoveMark)
        assertFalse(ReversiGameModule.keepsComputerMoveMark)
    }

    @Test
    fun scoreCountsBoxesOwnedByEachSide() {
        val state = DotsBoxesEngine.initialState(DotsBoxesGameModule.matchFor(DotsBoxesGameModule.levelRef(Pack.EASY, 1L)))
        assertEquals(0 to 0, DotsBoxesGameModule.scores(state))
    }

    @Test
    fun playerAndComputerLinesHaveDifferentColoursInEveryColourway() {
        for (colourway in Colourway.entries) {
            for (dark in listOf(false, true)) {
                val colors = witgridColors(colourway, dark)
                assertNotEquals(dotsBoxesHumanLineColor(colors), dotsBoxesComputerLineColor(colors), "$colourway dark=$dark")
            }
        }
    }
}
