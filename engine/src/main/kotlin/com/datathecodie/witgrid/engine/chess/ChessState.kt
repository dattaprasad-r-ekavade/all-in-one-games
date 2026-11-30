package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.tactics.TacticsBoard
import java.util.ArrayList
import java.util.Collections

/** One immutable position and the history needed to recognize chess draws. */
class ChessState internal constructor(
    val match: ChessMatch,
    val board: TacticsBoard,
    val halfmoveClock: Int,
    positionHistory: List<String>,
    internal val currentPositionKey: String = ChessEngine.positionKey(board),
) {
    val positionHistory: List<String> = Collections.unmodifiableList(ArrayList(positionHistory))
    internal val legalMoves by lazy { board.legalMoves() }
    internal val outcome by lazy { ChessEngine.calculateOutcome(this) }

    init {
        require(halfmoveClock >= 0) { "Halfmove clock must not be negative" }
        require(positionHistory.isNotEmpty()) { "Position history must contain the current position" }
        require(positionHistory.last() == currentPositionKey) {
            "Position history must end with the current position"
        }
    }

    override fun equals(other: Any?): Boolean = other is ChessState &&
        match == other.match && board == other.board && halfmoveClock == other.halfmoveClock &&
        positionHistory == other.positionHistory

    override fun hashCode(): Int = listOf(match, board, halfmoveClock, positionHistory).hashCode()
}
