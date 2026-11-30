package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Builds reproducible, solvable boards by reversing a bounded walk from the goal. */
object SlidingGenerator {
    data class PackConfig(
        val size: Int,
        val scrambleMoves: Int,
        val difficulty: String,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(size = 3, scrambleMoves = 8, difficulty = "d1")
        Pack.MEDIUM -> PackConfig(size = 4, scrambleMoves = 10, difficulty = "d2")
        Pack.HARD -> PackConfig(size = 5, scrambleMoves = 12, difficulty = "d3")
        Pack.EXPERT -> PackConfig(size = 6, scrambleMoves = 14, difficulty = "d4")
    }

    fun generate(rng: SplitMix64, pack: Pack): SlidingPuzzle {
        val config = configFor(pack)
        val tiles = (1 until config.size * config.size).toMutableList().apply { add(0) }
        var blank = tiles.lastIndex
        var previousBlank = -1

        repeat(config.scrambleMoves) {
            val candidates = adjacentCells(blank, config.size).filter { it != previousBlank }
            val nextBlank = candidates[rng.nextInt(candidates.size)]
            tiles[blank] = tiles[nextBlank]
            tiles[nextBlank] = 0
            previousBlank = blank
            blank = nextBlank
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
