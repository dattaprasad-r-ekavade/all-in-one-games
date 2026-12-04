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

        val opening = module.levelRef(Pack.EASY, 1L)
        for (pack in Pack.entries - Pack.EASY) {
        }
    }
}
