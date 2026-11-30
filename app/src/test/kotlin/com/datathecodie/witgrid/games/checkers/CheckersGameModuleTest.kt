package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CheckersGameModuleTest {
    @Test
    fun exposesTheCheckersMatchEngineAndBoardPresentation() {
        val module = CheckersGameModule
        val first = module.levelRef(Pack.EASY, 1L)
        val next = module.nextLevelRef(first)
        val match = module.matchFor(first)
        val state = module.engine.initialState(match)

        assertSame(CheckersEngine, module.engine)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_unknown, module.nameResourceId)
        assertEquals(R.string.play_rules, module.rulesResourceId)
        assertEquals("checkers", module.id)
        assertEquals(first, module.levelRef(Pack.EASY, 1L))
        assertEquals(2L, next.levelNumber)
        assertNotEquals(match.seed, module.matchFor(next).seed)
        assertEquals(64, state.board.size)
        assertTrue(module.engine.legalActions(state).isNotEmpty())
        assertEquals(64, module.engine.initialState(module.engine.newMatch(0L, Pack.EASY)).board.size)
    }
}
