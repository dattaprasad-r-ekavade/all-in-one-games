package com.datathecodie.witgrid.games.chess

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class ChessGameModuleTest {
    @Test
    fun exposesChessAsAnUnregisteredBoardMatchModule() {
        assertSame(ChessEngine, ChessGameModule.engine)
        assertEquals("chess", ChessGameModule.id)
        assertEquals(GameCategory.BOARD, ChessGameModule.category)
        assertEquals(R.string.game_unknown, ChessGameModule.nameResourceId)
        assertEquals(R.string.play_rules, ChessGameModule.rulesResourceId)

        val reference = ChessGameModule.levelRef(Pack.EASY, 1L)
        val match = ChessGameModule.matchFor(reference)
        val initial = ChessGameModule.engine.initialState(match)
        assertEquals(PieceColor.WHITE, initial.board.sideToMove)
    }
}
