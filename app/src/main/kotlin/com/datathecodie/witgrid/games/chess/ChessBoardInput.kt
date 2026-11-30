package com.datathecodie.witgrid.games.chess

import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.chess.ChessState
import com.datathecodie.witgrid.engine.chess.Move
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.tactics.PieceColor

/** Selection or move produced by one board tap. */
internal data class ChessBoardTap(
    val selectedFrom: Cell?,
    val action: Move? = null,
)

/** Maps screen taps to legal chess actions while keeping the human's pieces nearest. */
internal object ChessBoardInput {
    fun displayCellToEngineCell(humanColor: PieceColor, displayCell: Cell): Cell {
        require(displayCell.index in 0 until BOARD_SQUARES) { "Tap cell outside chessboard" }
        return if (humanColor == PieceColor.WHITE) displayCell else Cell(BOARD_SQUARES - 1 - displayCell.index)
    }

    fun tap(state: ChessState, selectedFrom: Cell?, displayCell: Cell): ChessBoardTap {
        val target = displayCellToEngineCell(state.match.humanColor, displayCell)
        if (ChessEngine.outcome(state) != MatchOutcome.ONGOING) return ChessBoardTap(selectedFrom = null)
        val piece = state.board.pieceAt(target)
        val sideToMove = state.board.sideToMove

        if (selectedFrom == target) return ChessBoardTap(selectedFrom = null)
        val legalMove = ChessEngine.legalActions(state).firstOrNull { it.from == selectedFrom && it.to == target }
        if (selectedFrom != null && legalMove != null) {
            return ChessBoardTap(selectedFrom = null, action = legalMove)
        }
        return if (piece?.color == sideToMove) ChessBoardTap(selectedFrom = target) else ChessBoardTap(selectedFrom = null)
    }

    fun displayCellForEngineCell(humanColor: PieceColor, engineCell: Cell): Cell {
        require(engineCell.index in 0 until BOARD_SQUARES) { "Engine cell outside chessboard" }
        return if (humanColor == PieceColor.WHITE) engineCell else Cell(BOARD_SQUARES - 1 - engineCell.index)
    }

    private const val BOARD_SQUARES = 64
}
