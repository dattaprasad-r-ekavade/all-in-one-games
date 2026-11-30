package com.datathecodie.witgrid.engine.checkers

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.AlphaBeta
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import kotlin.math.abs

/** Checkers opponent search and its deterministic, state-derived tie breaking. */
internal object CheckersAi {
    private val search = AlphaBeta(
        engine = CheckersEngine,
        evaluate = ::evaluate,
        movePriority = ::movePriority,
    )

    /**
     * Chooses a legal action using the requested node-budget strength. The search seed is hashed
     * from the complete encoded position, so repeated decisions from the same match state replay.
     */
    fun chooseAction(state: CheckersPosition, strength: Pack): CheckersMove? =
        search.chooseAction(state, AiStrength.forPack(strength), stateSeed(state))

    private fun evaluate(state: CheckersPosition, player: MatchPlayer): Int {
        var score = 0
        state.board.forEachIndexed { square, piece ->
            if (piece == null) return@forEachIndexed
            val row = square / BOARD_WIDTH
            val column = square % BOARD_WIDTH
            val progress = when (piece.playerId) {
                HUMAN_ID -> BOARD_WIDTH - 1 - row
                else -> row
            }
            val centerControl = (if (row in 2..5) 4 else 0) + (if (column in 2..5) 4 else 0)
            val pieceValue = if (piece.isKing) KING_VALUE else MAN_VALUE + progress * ADVANCEMENT_VALUE
            val value = pieceValue + centerControl
            score += if (piece.playerId == player.id) value else -value
        }
        return score
    }

    private fun movePriority(state: CheckersPosition, action: CheckersMove): Int {
        val piece = state.board[action.path.first()] ?: return 0
        val captures = action.path.zipWithNext().count { (from, to) ->
            abs(to / BOARD_WIDTH - from / BOARD_WIDTH) == 2
        }
        val destinationRow = action.path.last() / BOARD_WIDTH
        val crowns = !piece.isKing && when (piece.playerId) {
            HUMAN_ID -> destinationRow == 0
            else -> destinationRow == BOARD_WIDTH - 1
        }
        return captures * CAPTURE_PRIORITY + if (crowns) CROWN_PRIORITY else 0
    }

    private fun stateSeed(state: CheckersPosition): Long {
        var hash = FNV_OFFSET_BASIS
        for (value in CheckersEngine.encodeState(state)) {
            hash = (hash xor (value.toLong() and BYTE_MASK)) * FNV_PRIME
        }
        return hash
    }

    private const val BOARD_WIDTH = 8
    private const val HUMAN_ID = 0
    private const val MAN_VALUE = 100
    private const val KING_VALUE = 180
    private const val ADVANCEMENT_VALUE = 5
    private const val CAPTURE_PRIORITY = 100
    private const val CROWN_PRIORITY = 30
    private const val BYTE_MASK = 0xffL
    private const val FNV_OFFSET_BASIS = -3750763034362895579L
    private const val FNV_PRIME = 1099511628211L
}
