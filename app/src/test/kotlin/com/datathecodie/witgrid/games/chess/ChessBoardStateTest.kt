package com.datathecodie.witgrid.games.chess

import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.chess.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.squareToCell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ChessBoardStateTest {
    @Test
    fun identifiesAndMarksTheKingWhoseSideIsInCheck() {
        var state = ChessEngine.initialState(ChessEngine.newMatch(12L, Pack.EASY))
        assertNull(chessCheckedKingCell(state))
        listOf("f2f3", "e7e5", "g2g4", "d8h4").forEach { move ->
            state = ChessEngine.applyAction(
                state,
                Move(squareToCell(move.substring(0, 2)), squareToCell(move.substring(2, 4))),
            )
        }

        assertEquals(squareToCell("e1"), chessCheckedKingCell(state))
    }
}
