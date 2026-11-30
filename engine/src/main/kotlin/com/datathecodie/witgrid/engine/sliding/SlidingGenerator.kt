package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Builds reproducible solvable boards by walking legal moves away from the goal. */
object SlidingGenerator {
    data class PackConfig(
        val size: Int,
        val minManhattan: Int,
        val difficulty: String,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(size = 3, minManhattan = 8, difficulty = "d1")
        Pack.MEDIUM -> PackConfig(size = 4, minManhattan = 18, difficulty = "d2")
        Pack.HARD -> PackConfig(size = 5, minManhattan = 34, difficulty = "d3")
        Pack.EXPERT -> PackConfig(size = 6, minManhattan = 56, difficulty = "d4")
    }

    fun generate(rng: SplitMix64, pack: Pack): SlidingPuzzle {
        val config = configFor(pack)
        val tiles = (1 until config.size * config.size).toMutableList().apply { add(0) }
        var blank = tiles.lastIndex
        var previousBlank = -1
        var steps = 0
        // A walk that stops at the first far enough board reaches only a few boards on 3x3.
        val minimumSteps = config.size * config.size * 4 + rng.nextInt(config.size * config.size * 2)
        while (
            steps < MAX_SCRAMBLE_STEPS &&
            (steps < minimumSteps || SlidingRules.isWon(config.size, tiles) || SlidingRules.manhattanDistance(config.size, tiles) < config.minManhattan)
        ) {
            val neighbors = adjacentCells(blank, config.size)
            val forward = neighbors.filter { it != previousBlank }
            // Every fifth step may reverse, so a 2×2 cycle cannot trap the walk on the solved board.
            val candidates = if (forward.isNotEmpty() && steps % 5 != 0) forward else neighbors
            val nextBlank = candidates[rng.nextInt(candidates.size)]
            tiles[blank] = tiles[nextBlank]
            tiles[nextBlank] = 0
            previousBlank = blank
            blank = nextBlank
            steps++
        }
        check(!SlidingRules.isWon(config.size, tiles)) { "Scramble ended on the solved board" }
        check(SlidingRules.manhattanDistance(config.size, tiles) >= config.minManhattan) {
            "Scramble did not reach the pack distance"
        }

        val id = "SL-${pack.name}-${rng.nextLong().toULong().toString(16).padStart(16, '0')}"
        return SlidingPuzzle(
            bankId = id,
            pack = pack,
            difficulty = config.difficulty,
            size = config.size,
            initialTiles = tiles.toList(),
        )
    }

    /** True when the board is solvable and at least the pack's distance from the goal. */
    fun isInPack(puzzle: SlidingPuzzle): Boolean {
        val config = configFor(puzzle.pack)
        return puzzle.size == config.size &&
            SlidingRules.isSolvable(puzzle.size, puzzle.initialTiles) &&
            SlidingRules.manhattanDistance(puzzle.size, puzzle.initialTiles) >= config.minManhattan
    }

    private const val MAX_SCRAMBLE_STEPS: Int = 200_000

    private fun adjacentCells(cell: Int, size: Int): List<Int> {
        val row = cell / size
        val column = cell % size
        val cells = ArrayList<Int>(4)
        if (row > 0) cells.add(cell - size)
        if (column > 0) cells.add(cell - 1)
        if (column + 1 < size) cells.add(cell + 1)
        if (row + 1 < size) cells.add(cell + size)
        return cells
    }
}
