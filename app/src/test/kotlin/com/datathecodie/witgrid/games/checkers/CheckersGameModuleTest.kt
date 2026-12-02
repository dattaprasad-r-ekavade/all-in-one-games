package com.datathecodie.witgrid.games.checkers

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CheckersGameModuleTest {
    @Test
    fun scoreCountsPiecesRemainingForEachSide() {
        val state = CheckersEngine.initialState(CheckersEngine.newMatch(1L, Pack.EASY))
        assertEquals(12 to 12, CheckersGameModule.scores(state))
    }

    @Test
    fun exposesTheCheckersMatchEngineAndBoardPresentation() {
        val module = CheckersGameModule
        val first = module.levelRef(Pack.EASY, 1L)
        val next = module.nextLevelRef(first)
        val match = module.matchFor(first)
        val state = module.engine.initialState(match)

        assertSame(CheckersEngine, module.engine)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_checkers, module.nameResourceId)
        assertEquals(R.string.play_rules_checkers, module.rulesResourceId)
        assertEquals(R.string.intro_coach_checkers, module.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_checkers, first.introCoachLineResourceId)
        assertEquals(null, module.levelRef(Pack.MEDIUM, 1L).introCoachLineResourceId)
        assertEquals("checkers", module.id)
        assertEquals(first, module.levelRef(Pack.EASY, 1L))
        assertEquals(2L, next.levelNumber)
        assertNotEquals(match.seed, module.matchFor(next).seed)
        assertEquals(64, state.board.size)
        assertTrue(module.engine.legalActions(state).isNotEmpty())
        assertEquals(64, module.engine.initialState(module.engine.newMatch(0L, Pack.EASY)).board.size)
        val motif: DrawScope.(WitgridColors) -> Unit = { colors -> drawCheckersMotif(colors) }
        assertNotNull(motif)
    }
}
