package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.checkers.CheckersPosition

/** Tap-to-move selection for whole-turn paths, including chained captures. */
internal object CheckersBoardInput {
    fun tap(state: CheckersPosition, selectedPath: List<Int>, square: Int): CheckersTapResult {
        require(square in 0 until BOARD_SIZE) { "Tapped square outside Checkers board" }
        if (!state.turn.isHuman) return CheckersTapResult()
        val legalMoves = CheckersEngine.legalActions(state)
        if (selectedPath.isNotEmpty()) {
            val extendedPath = selectedPath + square
            val matchingMoves = legalMoves.filter { move ->
                move.path.size >= extendedPath.size && move.path.take(extendedPath.size) == extendedPath
            }
            val completeMove = matchingMoves.singleOrNull { it.path == extendedPath }
            if (completeMove != null) return CheckersTapResult(action = completeMove)
            if (matchingMoves.isNotEmpty()) return CheckersTapResult(selection = extendedPath)
        }

        val startsOwnMove = legalMoves.any { it.path.first() == square }
        if (startsOwnMove && (selectedPath.isEmpty() || square != selectedPath.last())) {
            return CheckersTapResult(selection = listOf(square))
        }

        return CheckersTapResult()
    }

    fun pieceAt(state: CheckersPosition, square: Int): CheckersPiece? {
        require(square in 0 until BOARD_SIZE) { "Square outside Checkers board" }
        return state.board[square]
    }

    private const val BOARD_SIZE = 64
}

internal data class CheckersTapResult(
    val selection: List<Int> = emptyList(),
    val action: CheckersMove? = null,
)
