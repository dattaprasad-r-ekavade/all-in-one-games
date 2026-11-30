package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Makes seeded layouts whose exit blockers set the pack's shortest-solution length. */
object BlockEscapeGenerator {
    private const val ID_HEX_WIDTH = 16
    private const val MAX_ATTEMPTS = 64

    data class PackConfig(
        val boardSize: Int,
        val minExitBlockers: Int,
        val maxExitBlockers: Int,
        val difficulty: String,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(
            boardSize = 6,
            minExitBlockers = 1,
            maxExitBlockers = 1,
            difficulty = "d1",
        )
        Pack.MEDIUM -> PackConfig(
            boardSize = 6,
            minExitBlockers = 2,
            maxExitBlockers = 2,
            difficulty = "d2",
        )
        Pack.HARD -> PackConfig(
            boardSize = 6,
            minExitBlockers = 3,
            maxExitBlockers = 3,
            difficulty = "d3",
        )
        Pack.EXPERT -> PackConfig(
            boardSize = 7,
            minExitBlockers = 4,
            maxExitBlockers = 5,
            difficulty = "d4",
        )
    }

    fun generate(rng: SplitMix64, pack: Pack): BlockEscapePuzzle {
        val config = configFor(pack)
        repeat(MAX_ATTEMPTS) {
            val blocks = createRandomLayout(rng, config)
            val puzzle = BlockEscapePuzzle(
                bankId = "pending-${pack.name}",
                pack = pack,
                difficulty = config.difficulty,
                boardSize = config.boardSize,
                blocks = blocks,
            )
            val shortestPath = BlockEscapeSolver.shortestSolution(BlockEscapeEngine.initialState(puzzle))
            if (shortestPath != null && shortestPath.size in
                (config.minExitBlockers + 1)..(config.maxExitBlockers + 1)
            ) {
                val hex = rng.nextLong().toULong().toString(16).padStart(ID_HEX_WIDTH, '0')
                return puzzle.copy(bankId = "BE-${pack.name}-$hex")
            }
        }
        throw IllegalStateException("Failed to generate a valid Block Escape puzzle for pack $pack")
    }

    private fun createRandomLayout(rng: SplitMix64, config: PackConfig): List<BlockEscapeBlock> {
        val exitRow = BlockEscapeRules.exitRow(config.boardSize)
        val blockerCount = config.minExitBlockers +
            rng.nextInt(config.maxExitBlockers - config.minExitBlockers + 1)
        val availableColumns = (2 until config.boardSize).toMutableList()
        for (index in availableColumns.lastIndex downTo 1) {
            val swapIndex = rng.nextInt(index + 1)
            val current = availableColumns[index]
            availableColumns[index] = availableColumns[swapIndex]
            availableColumns[swapIndex] = current
        }

        val blocks = ArrayList<BlockEscapeBlock>(blockerCount + 2)
        blocks.add(
            BlockEscapeBlock(
                id = 0,
                row = exitRow,
                column = 0,
                length = 2,
                orientation = BlockOrientation.HORIZONTAL,
                isKey = true,
            ),
        )
        for (index in 0 until blockerCount) {
            blocks.add(
                BlockEscapeBlock(
                    id = index + 1,
                    row = exitRow - 1 + rng.nextInt(2),
                    column = availableColumns[index],
                    length = 2,
                    orientation = BlockOrientation.VERTICAL,
                ),
            )
        }
        blocks.add(
            BlockEscapeBlock(
                id = blockerCount + 1,
                row = 0,
                column = rng.nextInt(config.boardSize - 1),
                length = 2,
                orientation = BlockOrientation.HORIZONTAL,
            ),
        )
        return blocks
    }
}
