package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object NumberMergeRules {
    fun boardSize(pack: Pack): Int = if (pack == Pack.EASY) 5 else 4

    fun targetTile(pack: Pack): Int = when (pack) {
        Pack.EASY -> 256
        Pack.MEDIUM -> 512
        Pack.HARD -> 1024
        Pack.EXPERT -> 4096
    }

    fun validateBoard(tiles: List<List<Int>>, size: Int) {
        require(tiles.size == size && tiles.all { it.size == size }) { "Board dimensions do not match the pack" }
        require(tiles.flatten().all { it == 0 || it in 2..4096 && it.countOneBits() == 1 }) {
            "Tiles must be zero or a supported power of two"
        }
    }

    fun swipe(tiles: List<List<Int>>, action: NumberMergeAction): List<List<Int>> =
        swipe(tiles.flatten().toIntArray(), tiles.size, action)?.asList()?.chunked(tiles.size) ?: tiles

    /** The board after the swipe, before the spawn, or null when nothing moves. */
    fun swipe(board: IntArray, size: Int, action: NumberMergeAction): IntArray? {
        val result = IntArray(board.size)
        for (line in 0 until size) {
            var used = 0
            var open = 0
            for (offset in 0 until size) {
                val value = board[cellAt(size, action, line, offset)]
                if (value == 0) continue
                if (value == open) {
                    result[cellAt(size, action, line, used - 1)] = value * 2
                    open = 0
                } else {
                    result[cellAt(size, action, line, used)] = value
                    used++
                    open = value
                }
            }
        }
        return if (result.contentEquals(board)) null else result
    }

    private fun cellAt(size: Int, action: NumberMergeAction, line: Int, offset: Int): Int = when (action) {
        NumberMergeAction.LEFT -> line * size + offset
        NumberMergeAction.RIGHT -> line * size + size - 1 - offset
        NumberMergeAction.UP -> offset * size + line
        NumberMergeAction.DOWN -> (size - 1 - offset) * size + line
    }

    fun hasMove(tiles: List<List<Int>>): Boolean {
        if (tiles.any { row -> row.any { it == 0 } }) return true
        for (row in tiles.indices) {
            for (column in tiles.indices) {
                val value = tiles[row][column]
                if (row + 1 < tiles.size && tiles[row + 1][column] == value) return true
                if (column + 1 < tiles.size && tiles[row][column + 1] == value) return true
            }
        }
        return false
    }

    fun spawn(
        tiles: List<List<Int>>,
        seed: Long,
        randomDrawCount: Int,
    ): Pair<List<List<Int>>, Int> {
        val board = tiles.flatten().toIntArray()
        if (!spawnInto(board, seed, randomDrawCount)) return tiles to randomDrawCount
        return board.asList().chunked(tiles.size) to (randomDrawCount + DRAWS_PER_SPAWN)
    }

    /** Puts the next tile of the seed's spawn sequence on [board]; false when no cell is empty. */
    fun spawnInto(board: IntArray, seed: Long, randomDrawCount: Int): Boolean {
        val emptyCells = board.count { it == 0 }
        if (emptyCells == 0) return false
        // SplitMix64 adds a constant for each draw, so a long game does not replay its old draws.
        val random = SplitMix64(seed + randomDrawCount * SPLIT_MIX_INCREMENT)
        var skip = (random.nextLong().toULong() % emptyCells.toULong()).toInt()
        val value = if (random.nextLong().toULong() % 10uL == 0uL) 4 else 2
        var cell = 0
        while (board[cell] != 0 || skip > 0) {
            if (board[cell] == 0) skip--
            cell++
        }
        board[cell] = value
        return true
    }

    fun hasWon(state: NumberMergeState): Boolean = state.tiles.flatten().any { it >= targetTile(state.puzzle.pack) }

    fun isLost(state: NumberMergeState): Boolean = state.moveCount > 0 && !hasWon(state) && !hasMove(state.tiles)

    const val DRAWS_PER_SPAWN: Int = 2
    private const val SPLIT_MIX_INCREMENT: Long = -7046029254386353131L
}
