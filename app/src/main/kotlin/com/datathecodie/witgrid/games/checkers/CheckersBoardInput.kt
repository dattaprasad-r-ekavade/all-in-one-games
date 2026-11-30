package com.datathecodie.witgrid.games.checkers

import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.checkers.CheckersPosition

/** Tap-to-move selection for whole-turn paths, including chained captures. */
internal object CheckersBoardInput {
    fun tap(state: CheckersPosition, selectedPath: List<Int>, square: Int): CheckersTapResult {
        require(square in 0 until BOARD_SIZE) { "Tapped square outside Checkers board" }
        val legalMoves = CheckersEngine.legalActions(state)
        val startsOwnMove = legalMoves.any { it.path.first() == square }
        if (startsOwnMove && (selectedPath.isEmpty() || square != selectedPath.last())) {
            return CheckersTapResult(selection = listOf(square))
        }

        if (selectedPath.isEmpty()) return CheckersTapResult()
        val extendedPath = selectedPath + square
        val matchingMoves = legalMoves.filter { move ->
            move.path.size >= extendedPath.size && move.path.take(extendedPath.size) == extendedPath
        }
        if (matchingMoves.isEmpty()) return CheckersTapResult()
        val completeMove = matchingMoves.singleOrNull { it.path == extendedPath }
        return if (completeMove != null) {
            CheckersTapResult(action = completeMove)
        } else {
            CheckersTapResult(selection = extendedPath)
        }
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
