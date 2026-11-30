package com.datathecodie.witgrid.engine.checkers.spec

import com.datathecodie.witgrid.engine.checkers.CheckersEngine
import com.datathecodie.witgrid.engine.checkers.CheckersMatch
import com.datathecodie.witgrid.engine.checkers.CheckersMove
import com.datathecodie.witgrid.engine.checkers.CheckersPiece
import com.datathecodie.witgrid.engine.checkers.CheckersPosition
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals

// Squares are row-major 0..63 with row = square / 8 and column = square % 8.
// Dark squares are those where row + column is odd, so square 56 (row 7, column 0) is dark
// and sits at the human's bottom-left, as in standard draughts. Human men start on rows 5 to 7
// and advance toward row 0. Computer men start on rows 0 to 2 and advance toward row 7.

internal val humanSeat = MatchPlayer(0, isHuman = true)
internal val computerSeat = MatchPlayer(1, isHuman = false)

internal fun standardStartPieces(): Map<Int, CheckersPiece> {
    val pieces = mutableMapOf<Int, CheckersPiece>()
    // Rows 0 to 2 hold twelve dark squares for the computer.
    listOf(1, 3, 5, 7, 8, 10, 12, 14, 17, 19, 21, 23)
        .forEach { pieces[it] = CheckersPiece.COMPUTER_MAN }
    // Rows 5 to 7 hold twelve dark squares for the human.
    listOf(40, 42, 44, 46, 49, 51, 53, 55, 56, 58, 60, 62)
        .forEach { pieces[it] = CheckersPiece.HUMAN_MAN }
    return pieces
}

internal fun positionWith(
    pieces: Map<Int, CheckersPiece>,
    turn: MatchPlayer = humanSeat,
    quietPlyCount: Int = 0,
    seed: Long = 4L,
    strength: Pack = Pack.EASY,
): CheckersPosition {
    val board = MutableList<CheckersPiece?>(64) { null }
    pieces.forEach { (square, piece) -> board[square] = piece }
    return CheckersPosition(CheckersMatch(seed, strength), board, turn, quietPlyCount)
}

// Checks that the legal actions are exactly these paths, with no extras and no duplicates.
internal fun assertExactlyLegal(state: CheckersPosition, vararg paths: List<Int>) {
    val legal = CheckersEngine.legalActions(state)
    assertEquals(paths.map { CheckersMove(it) }.toSet(), legal.toSet())
    assertEquals(paths.size, legal.size)
}
