package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Makes seeded layouts whose interlocking blockers set the pack's shortest-solution length. */
object BlockEscapeGenerator {
    private const val ID_HEX_WIDTH = 16
    private const val MAX_ATTEMPTS = 64

    data class PackConfig(
        val boardSize: Int,
        val minMoves: Int,
        val maxMoves: Int,
        val difficulty: String,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(boardSize = 6, minMoves = 2, maxMoves = 2, difficulty = "d1")
        Pack.MEDIUM -> PackConfig(boardSize = 6, minMoves = 3, maxMoves = 3, difficulty = "d2")
        Pack.HARD -> PackConfig(boardSize = 6, minMoves = 4, maxMoves = 4, difficulty = "d3")
        Pack.EXPERT -> PackConfig(boardSize = 7, minMoves = 5, maxMoves = 6, difficulty = "d4")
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
            if (shortestPath != null && shortestPath.size in config.minMoves..config.maxMoves) {
                val hex = rng.nextLong().toULong().toString(16).padStart(ID_HEX_WIDTH, '0')
                return puzzle.copy(bankId = "BE-${pack.name}-$hex")
            }
        }
        throw IllegalStateException("Failed to generate a valid Block Escape puzzle for pack $pack")
    }

    private fun createRandomLayout(rng: SplitMix64, config: PackConfig): List<BlockEscapeBlock> {
        val exitRow = BlockEscapeRules.exitRow(config.boardSize)
        val targetMoves = config.minMoves + rng.nextInt(config.maxMoves - config.minMoves + 1)
        val hasInterlock = targetMoves > 2
        val exitBlockerCount = targetMoves - (if (hasInterlock) 2 else 1)
        val availableColumns = (2 until config.boardSize - 1).toMutableList()
        for (index in availableColumns.lastIndex downTo 1) {
            val swapIndex = rng.nextInt(index + 1)
            val current = availableColumns[index]
            availableColumns[index] = availableColumns[swapIndex]
            availableColumns[swapIndex] = current
        }
        val blockerColumns = availableColumns.take(exitBlockerCount)
        val interlockedColumn = if (hasInterlock) blockerColumns[rng.nextInt(blockerColumns.size)] else -1

        val blocks = ArrayList<BlockEscapeBlock>(exitBlockerCount + (if (hasInterlock) 2 else 0) + 1)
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
        blockerColumns.forEach { column ->
            blocks.add(
                BlockEscapeBlock(
                    id = blocks.size,
                    row = exitRow - 1,
                    column = column,
                    length = 2,
                    orientation = BlockOrientation.VERTICAL,
                ),
            )
            if (hasInterlock && column == interlockedColumn) {
                blocks.add(
                    BlockEscapeBlock(
                        id = blocks.size,
                        row = 0,
                        column = column,
                        length = 2,
                        orientation = BlockOrientation.HORIZONTAL,
                    ),
                )
                blocks.add(
                    BlockEscapeBlock(
                        id = blocks.size,
                        row = exitRow + 1,
                        column = column,
                        length = 2,
                        orientation = BlockOrientation.HORIZONTAL,
                    ),
                )
            }
        }
        return blocks
    }
}
