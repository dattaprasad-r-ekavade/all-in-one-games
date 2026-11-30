package com.datathecodie.witgrid.engine.checkers

import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import java.util.ArrayList
import java.util.Collections

/** Seed and opponent strength saved with an English draughts match. */
data class CheckersMatch(val seed: Long, val strength: Pack)

/** The side and rank of a piece on the 8x8 board. */
enum class CheckersPiece(val playerId: Int, val isKing: Boolean) {
    HUMAN_MAN(0, false),
    HUMAN_KING(0, true),
    COMPUTER_MAN(1, false),
    COMPUTER_KING(1, true),
}

/** A whole turn. A capture path includes every landing square in a forced jump sequence. */
data class CheckersMove(val path: List<Int>)

/** Immutable match position. Squares use row-major indices from 0 through 63. */
class CheckersPosition(
    val match: CheckersMatch,
    board: List<CheckersPiece?>,
    val turn: MatchPlayer,
    val quietPlyCount: Int = 0,
) {
    val board: List<CheckersPiece?> = Collections.unmodifiableList(ArrayList(board))

    override fun equals(other: Any?): Boolean =
        other is CheckersPosition && match == other.match && board == other.board &&
            turn == other.turn && quietPlyCount == other.quietPlyCount

    override fun hashCode(): Int {
        var result = match.hashCode()
        result = 31 * result + board.hashCode()
        result = 31 * result + turn.hashCode()
        result = 31 * result + quietPlyCount
        return result
    }
}
