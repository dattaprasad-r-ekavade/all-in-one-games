package com.datathecodie.witgrid.games.chess

import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.cellToSquare
import com.datathecodie.witgrid.engine.tactics.squareToCell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChessBoardInputTest {
    @Test
    fun tapsPlayFoolsMateToTheEnd() {
        var state = ChessEngine.initialState(ChessEngine.newMatch(seed = 1L, strength = Pack.EASY))
        var selectedFrom: Cell? = null

        for (uci in listOf("f2f3", "e7e5", "g2g4", "d8h4")) {
            val from = squareToCell(uci.substring(0, 2))
            val to = squareToCell(uci.substring(2, 4))
            val select = ChessBoardInput.tap(state, selectedFrom, ChessBoardInput.displayCellForEngineCell(PieceColor.WHITE, from))
            assertEquals(from, select.selectedFrom)
            assertNull(select.action)
            selectedFrom = select.selectedFrom

            val move = ChessBoardInput.tap(state, selectedFrom, ChessBoardInput.displayCellForEngineCell(PieceColor.WHITE, to))
            assertNull(move.selectedFrom)
            assertNotNull(move.action)
            assertEquals(uci, "${cellToSquare(move.action!!.from)}${cellToSquare(move.action.to)}")
            state = ChessEngine.applyAction(state, move.action)
            selectedFrom = move.selectedFrom
        }

        assertTrue(ChessEngine.legalActions(state).isEmpty())
        assertEquals(PieceColor.WHITE, state.board.sideToMove)
        assertEquals(com.datathecodie.witgrid.engine.core.MatchOutcome.LOSS, ChessEngine.outcome(state))
    }

    @Test
    fun blackHumanSeesTheirBackRankAtTheBottom() {
        assertEquals(Cell(63), ChessBoardInput.displayCellToEngineCell(PieceColor.BLACK, Cell(0)))
        assertEquals(Cell(0), ChessBoardInput.displayCellToEngineCell(PieceColor.BLACK, Cell(63)))
        assertEquals(Cell(0), ChessBoardInput.displayCellForEngineCell(PieceColor.BLACK, Cell(63)))
    }
}
