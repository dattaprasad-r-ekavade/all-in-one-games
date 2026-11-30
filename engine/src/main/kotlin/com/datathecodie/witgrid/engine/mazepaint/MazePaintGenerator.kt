package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Creates random wall layouts and keeps only boards in the pack's shortest-win band. */
object MazePaintGenerator {
    private const val MAX_ATTEMPTS = 5_000

    data class PackConfig(
        val width: Int,
        val height: Int,
        val wallCount: Int,
        val difficulty: String,
        val minSolutionRolls: Int,
        val maxSolutionRolls: Int,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(
            width = 4,
            height = 4,
            wallCount = 2,
            difficulty = "d1",
            minSolutionRolls = 2,
            maxSolutionRolls = 6,
        )
        Pack.MEDIUM -> PackConfig(
            width = 5,
            height = 5,
            wallCount = 4,
            difficulty = "d2",
            minSolutionRolls = 4,
            maxSolutionRolls = 9,
        )
        Pack.HARD -> PackConfig(
            width = 6,
            height = 6,
            wallCount = 7,
            difficulty = "d3",
            minSolutionRolls = 5,
            maxSolutionRolls = 12,
        )
        Pack.EXPERT -> PackConfig(
            width = 6,
            height = 6,
            wallCount = 10,
            difficulty = "d4",
            minSolutionRolls = 6,
            maxSolutionRolls = 15,
        )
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
