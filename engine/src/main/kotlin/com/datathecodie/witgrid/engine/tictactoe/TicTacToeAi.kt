package com.datathecodie.witgrid.engine.tictactoe

import com.datathecodie.witgrid.engine.core.MatchPlayer

internal object TicTacToeAi {
    fun evaluate(state: TicTacToeState, player: MatchPlayer): Int {
        val ownMark = markFor(player)
        val otherMark = opposite(ownMark)
        val ownScore = scoreWindows(state, ownMark)
        val otherScore = scoreWindows(state, otherMark)
        val centerScore = centerScore(state, ownMark) - centerScore(state, otherMark)
        return (ownScore - otherScore + centerScore).coerceIn(-EVALUATION_LIMIT, EVALUATION_LIMIT)
    }

    fun movePriority(state: TicTacToeState, action: TicTacToePosition): Int {
        val centerDistance = kotlin.math.abs(state.match.boardSize - 1 - action.row * 2) +
            kotlin.math.abs(state.match.boardSize - 1 - action.column * 2)
        return -centerDistance
    }

    /** Mixes the match seed with the full position so equal-turn positions do not share a stream. */
    fun seed(state: TicTacToeState): Long {
        var value = state.match.seed xor (state.turn.toLong() shl 61) xor
            (state.match.boardSize.toLong() shl 48) xor state.match.winLength.toLong()
        state.board.forEachIndexed { index, mark ->
            val code = mark?.code?.toLong() ?: 0L
            value = (value xor (code + index.toLong() * POSITION_MIX)) * POSITION_MULTIPLIER
            value = value xor (value ushr 29)
        }
        return value
    }

    private fun scoreWindows(state: TicTacToeState, mark: TicTacToeMark): Int {
        val size = state.match.boardSize
        val length = state.match.winLength
        val weights = IntArray(length + 1)
        var weight = 1
        for (count in 1..length) {
            weight *= WINDOW_WEIGHT_FACTOR
            weights[count] = weight
        }
        var score = 0
        for (row in 0 until size) {
            for (column in 0 until size) {
                score += scoreWindow(state, mark, row, column, 1, 0, weights)
                score += scoreWindow(state, mark, row, column, 0, 1, weights)
                score += scoreWindow(state, mark, row, column, 1, 1, weights)
                score += scoreWindow(state, mark, row, column, 1, -1, weights)
            }
        }
        return score
    }

    private fun scoreWindow(
        state: TicTacToeState,
        mark: TicTacToeMark,
        row: Int,
        column: Int,
        rowStep: Int,
        columnStep: Int,
        weights: IntArray,
    ): Int {
        val length = state.match.winLength
        val endRow = row + (length - 1) * rowStep
        val endColumn = column + (length - 1) * columnStep
        if (endRow !in 0 until state.match.boardSize || endColumn !in 0 until state.match.boardSize) return 0

        var ownCount = 0
        for (offset in 0 until length) {
            when (state.board[(row + offset * rowStep) * state.match.boardSize + column + offset * columnStep]) {
                mark -> ownCount++
                opposite(mark) -> return 0
                null -> Unit
            }
        }
        return if (ownCount == 0) 0 else weights[ownCount]
    }

    private fun centerScore(state: TicTacToeState, mark: TicTacToeMark): Int {
        val center = state.match.boardSize - 1
        return state.board.indices.sumOf { index ->
            if (state.board[index] != mark) return@sumOf 0
            val rowDistance = kotlin.math.abs(center - 2 * (index / state.match.boardSize))
            val columnDistance = kotlin.math.abs(center - 2 * (index % state.match.boardSize))
            state.match.boardSize * 2 - rowDistance - columnDistance
        }
    }

    private fun markFor(player: MatchPlayer): TicTacToeMark =
        if (player.id == HUMAN_PLAYER_ID) TicTacToeMark.X else TicTacToeMark.O

    private fun opposite(mark: TicTacToeMark): TicTacToeMark =
        if (mark == TicTacToeMark.X) TicTacToeMark.O else TicTacToeMark.X

    private const val HUMAN_PLAYER_ID = 0
    private const val WINDOW_WEIGHT_FACTOR = 8
    private const val EVALUATION_LIMIT = 1_000_000_000
    private const val POSITION_MIX = -7046029254386353131L
    private const val POSITION_MULTIPLIER = -4658895280553007687L
}
