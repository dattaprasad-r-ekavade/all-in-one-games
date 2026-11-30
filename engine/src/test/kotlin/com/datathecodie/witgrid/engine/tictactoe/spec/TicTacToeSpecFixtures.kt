package com.datathecodie.witgrid.engine.tictactoe.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMark
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMatch
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull

/**
 * Reads hand-made boards row by row. X is the human mark, O the computer mark, a dot is empty.
 * Every row must have the same length as the board is wide.
 */
internal fun boardOf(vararg rows: String): List<TicTacToeMark?> =
    rows.flatMap { row ->
        row.map { symbol ->
            when (symbol) {
                'X' -> TicTacToeMark.X
                'O' -> TicTacToeMark.O
                '.' -> null
                else -> throw IllegalArgumentException("Unknown cell symbol $symbol")
            }
        }
    }

/**
 * Builds a position from a hand-made board. The human moves first, so the side to move follows
 * from the mark counts: equal counts mean the human (seat 0) is to move.
 */
internal fun positionOf(match: TicTacToeMatch, board: List<TicTacToeMark?>): TicTacToeState {
    val xCount = board.count { it == TicTacToeMark.X }
    val oCount = board.count { it == TicTacToeMark.O }
    return TicTacToeState(match, board, if (xCount == oCount) 0 else 1)
}

/** Plays the given cells in order from the empty board, alternating seats through the engine. */
internal fun playCells(match: TicTacToeMatch, vararg cells: Pair<Int, Int>): TicTacToeState {
    var state = TicTacToeEngine.initialState(match)
    cells.forEach { (row, column) ->
        state = TicTacToeEngine.applyAction(state, TicTacToePosition(row, column))
    }
    return state
}

internal fun allCells(size: Int): List<TicTacToePosition> =
    (0 until size).flatMap { row -> (0 until size).map { column -> TicTacToePosition(row, column) } }

/** Checks the outcome only, for positions that are still in play or already decided. */
internal fun assertOutcome(state: TicTacToeState, expected: MatchOutcome) {
    assertEquals(expected, TicTacToeEngine.outcome(state))
}

/** Checks that the match is over: outcome, no side to move and no legal action. */
internal fun assertFinished(state: TicTacToeState, expected: MatchOutcome) {
    assertOutcome(state, expected)
    assertNull(TicTacToeEngine.sideToMove(state))
    assertEquals(emptyList<TicTacToePosition>(), TicTacToeEngine.legalActions(state))
}

/** Checks that the match is still running and a seat is to move. */
internal fun assertOngoing(state: TicTacToeState) {
    assertOutcome(state, MatchOutcome.ONGOING)
    assertNotNull(TicTacToeEngine.sideToMove(state))
}
