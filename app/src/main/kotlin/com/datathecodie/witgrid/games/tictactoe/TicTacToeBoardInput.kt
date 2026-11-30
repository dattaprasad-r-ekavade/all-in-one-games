package com.datathecodie.witgrid.games.tictactoe

import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState

object TicTacToeBoardInput {
    fun tapCell(state: TicTacToeState, cellIndex: Int): TicTacToePosition? {
        require(cellIndex in state.board.indices) { "Cell is outside the board" }
        val action = TicTacToePosition(
            row = cellIndex / state.match.boardSize,
            column = cellIndex % state.match.boardSize,
        )
        return action.takeIf { it in TicTacToeEngine.legalActions(state) }
    }
}
