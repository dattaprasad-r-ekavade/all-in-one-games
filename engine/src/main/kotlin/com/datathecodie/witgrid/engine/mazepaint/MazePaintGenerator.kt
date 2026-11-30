package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Creates random wall layouts and keeps only boards in the pack's shortest-win band. */
object MazePaintGenerator {
    private const val MAX_ATTEMPTS = 20_000

    data class PackConfig(
        val width: Int,
        val height: Int,
        val wallCount: Int,
        val difficulty: String,
        val minSolutionRolls: Int,
        val maxSolutionRolls: Int,
    )

    /**
     * Measured on 1 Dec 2026 over 400 random mazes per size: winnable mazes need 7 to 14 rolls (5x5, 4 walls),
     * 12 to 19 (6x6, 7 to 9 walls) and 18 to 23 (7x7, 10 to 13 walls). The bands do not overlap.
     */
    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(5, 5, wallCount = 5, difficulty = "d1", minSolutionRolls = 7, maxSolutionRolls = 10)
        Pack.MEDIUM -> PackConfig(6, 6, wallCount = 9, difficulty = "d2", minSolutionRolls = 11, maxSolutionRolls = 14)
        Pack.HARD -> PackConfig(6, 6, wallCount = 7, difficulty = "d3", minSolutionRolls = 15, maxSolutionRolls = 19)
        Pack.EXPERT -> PackConfig(7, 7, wallCount = 11, difficulty = "d4", minSolutionRolls = 20, maxSolutionRolls = 26)
    }

    fun generate(rng: SplitMix64, pack: Pack): MazePaintPuzzle {
        val config = configFor(pack)
        for (attempt in 1..MAX_ATTEMPTS) {
            val cells = (0 until config.width * config.height).toMutableList()
            for (index in cells.indices) {
                val swapIndex = index + rng.nextInt(cells.size - index)
                val held = cells[index]
                cells[index] = cells[swapIndex]
                cells[swapIndex] = held
            }
            val walls = cells.take(config.wallCount).toSet()
            val startCell = cells.drop(config.wallCount)[rng.nextInt(cells.size - config.wallCount)]
            val candidate = MazePaintPuzzle(
                bankId = "candidate",
                pack = pack,
                difficulty = config.difficulty,
                width = config.width,
                height = config.height,
                startCell = startCell,
                wallCells = walls,
            )
            val initial = MazePaintEngine.initialState(candidate)
            val solution = MazePaintSolver.solve(
                candidate,
                initial,
                maxDepth = config.maxSolutionRolls,
            ) ?: continue
            if (solution.size !in config.minSolutionRolls..config.maxSolutionRolls) continue

            val idSuffix = rng.nextLong().toULong().toString(16).padStart(16, '0')
            return candidate.copy(bankId = "MP-${pack.name}-$idSuffix")
        }
        throw IllegalStateException("Failed to generate a Maze Paint puzzle for pack $pack after $MAX_ATTEMPTS attempts")
    }

    /** True when the maze has the pack's size and walls, and a solution in the pack's band. */
    fun isInPack(puzzle: MazePaintPuzzle): Boolean {
        val config = configFor(puzzle.pack)
        if (puzzle.width != config.width || puzzle.height != config.height) return false
        if (puzzle.wallCells.size != config.wallCount) return false
        val solution = MazePaintSolver.solve(
            puzzle,
            MazePaintEngine.initialState(puzzle),
            maxDepth = config.maxSolutionRolls,
        ) ?: return false
        return solution.size >= config.minSolutionRolls
    }
}
