package com.datathecodie.witgrid.games.tictactoe

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class TicTacToeGameModuleTest {
    @Test
    fun exposesBoardCategoryAndMatchResources() {
        val module = TicTacToeGameModule

        assertSame(TicTacToeEngine, module.engine)
        assertEquals("tictactoe", module.id)
        assertEquals(GameCategory.BOARD, module.category)
        assertEquals(R.string.game_tictactoe, module.nameResourceId)
        assertEquals(R.string.play_rules_tictactoe, module.rulesResourceId)
        assertEquals(R.string.intro_coach_tictactoe, module.introCoachLineResourceId)

        val opening = module.levelRef(Pack.EASY, 1L)
        assertEquals(R.string.intro_coach_tictactoe, opening.introCoachLineResourceId)
        assertNull(module.nextLevelRef(opening).introCoachLineResourceId)
        for (pack in Pack.entries - Pack.EASY) {
            assertNull(module.levelRef(pack, 1L).introCoachLineResourceId)
        }
    }
}
