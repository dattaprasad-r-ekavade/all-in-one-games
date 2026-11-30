package com.datathecodie.witgrid.engine.numbermerge

/**
 * Beam search over the real spawn sequence. It keeps the best boards after each swipe, so the work
 * is at most four boards for each kept board and swipe. Ties keep the first board found.
 */
internal object NumberMergePlanner {
    const val PROOF_WIDTH: Int = 60
    const val PROOF_MOVES: Int = 2_600
    const val HINT_WIDTH: Int = 20
    const val HINT_MOVES: Int = 30

    /** Number of swipes in a line that reaches the pack target, or null when the beam finds none. */
    fun winningLength(state: NumberMergeState): Int? {
        val line = search(state, PROOF_WIDTH, PROOF_MOVES)
        return if (line.won) line.moves else null
    }

    /** First swipe of the best line that the look-ahead finds; null only when no swipe is legal. */
    fun bestSwipe(state: NumberMergeState): NumberMergeAction? =
        search(state, HINT_WIDTH, HINT_MOVES).firstAction

    private fun search(state: NumberMergeState, width: Int, moveLimit: Int): Line {
        val size = state.tiles.size
        val target = NumberMergeRules.targetTile(state.puzzle.pack)
        var drawCount = state.randomDrawCount
        var beam = listOf(Node(state.tiles.flatten().toIntArray(), null, 0L))
        for (move in 1..moveLimit) {
            val next = ArrayList<Node>(beam.size * ACTIONS.size)
            for (node in beam) {
                for (action in ACTIONS) {
                    val board = NumberMergeRules.swipe(node.board, size, action) ?: continue
                    val firstAction = node.firstAction ?: action
                    if (board.any { it >= target }) return Line(firstAction, move, won = true)
                    NumberMergeRules.spawnInto(board, state.puzzle.seed, drawCount)
                    next.add(Node(board, firstAction, evaluate(board, size)))
                }
            }
            if (next.isEmpty()) break
            next.sortByDescending { it.score }
            val seen = HashSet<List<Int>>()
            beam = next.asSequence().filter { seen.add(it.board.asList()) }.take(width).toList()
            drawCount += NumberMergeRules.DRAWS_PER_SPAWN
        }
        return Line(beam.first().firstAction, moveLimit, won = false)
    }

    /** Large tiles score most along a snake from the top-left corner; empty cells add a little. */
    private fun evaluate(board: IntArray, size: Int): Long {
        var score = 0L
        for (cell in board.indices) {
            if (board[cell] == 0) {
                score += EMPTY_CELL_SCORE
                continue
            }
            val row = cell / size
            val column = cell % size
            val snakeColumn = if (row % 2 == 0) column else size - 1 - column
            score += board[cell].toLong() shl (board.size - 1 - (row * size + snakeColumn))
        }
        return score
    }

    private val ACTIONS = NumberMergeAction.entries
    private const val EMPTY_CELL_SCORE: Long = 65_536L

    private class Node(val board: IntArray, val firstAction: NumberMergeAction?, val score: Long)

    private class Line(val firstAction: NumberMergeAction?, val moves: Int, val won: Boolean)
}
