package com.datathecodie.witgrid.games.tictactoe

import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState
import com.datathecodie.witgrid.ui.board.BoardGeometry

object TicTacToeBoardInput {
    fun cellIndexAt(
        x: Float,
        y: Float,
        boardWidth: Float,
        boardHeight: Float,
        gridSize: Int,
    ): Int? = BoardGeometry.cellAt(x, y, boardWidth, boardHeight, gridSize)?.index

    fun tapAt(
        state: TicTacToeState,
        x: Float,
        y: Float,
        boardWidth: Float,
        boardHeight: Float,
        enabled: Boolean,
    ): TicTacToePosition? {
        val cellIndex = cellIndexAt(x, y, boardWidth, boardHeight, state.match.boardSize) ?: return null
        return if (isCellClickable(state, cellIndex, enabled)) tapCell(state, cellIndex) else null
    }

    fun tapCell(state: TicTacToeState, cellIndex: Int): TicTacToePosition? {
        require(cellIndex in state.board.indices) { "Cell is outside the board" }
        if (TicTacToeEngine.sideToMove(state)?.isHuman != true) return null
        val action = TicTacToePosition(
            row = cellIndex / state.match.boardSize,
            column = cellIndex % state.match.boardSize,
        )
        return action.takeIf { it in TicTacToeEngine.legalActions(state) }
    }

    fun isCellClickable(state: TicTacToeState, cellIndex: Int, enabled: Boolean): Boolean =
        enabled && tapCell(state, cellIndex) != null
}
