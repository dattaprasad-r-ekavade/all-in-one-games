package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Places random blocks, explores every position of the layout, and starts the level at a random
 * position whose shortest win is in the pack's band. A layout with too many positions is dropped,
 * so a hint never searches more than [MAX_STATES] positions.
 */
object BlockEscapeGenerator {
    const val MAX_STATES: Int = 20_000
    private const val ID_HEX_WIDTH = 16
    private const val MAX_ATTEMPTS = 5_000
    private const val PLACEMENT_TRIES = 300

    data class PackConfig(
        val boardSize: Int,
        val blockCounts: IntRange,
        val minMoves: Int,
        val maxMoves: Int,
        val difficulty: String,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(boardSize = 6, blockCounts = 7..10, minMoves = 4, maxMoves = 5, difficulty = "d1")
        Pack.MEDIUM -> PackConfig(boardSize = 6, blockCounts = 9..12, minMoves = 6, maxMoves = 8, difficulty = "d2")
        Pack.HARD -> PackConfig(boardSize = 6, blockCounts = 10..13, minMoves = 9, maxMoves = 12, difficulty = "d3")
        Pack.EXPERT -> PackConfig(boardSize = 7, blockCounts = 16..20, minMoves = 13, maxMoves = 24, difficulty = "d4")
    }

    fun generate(rng: SplitMix64, pack: Pack): BlockEscapePuzzle {
        val config = configFor(pack)
        repeat(MAX_ATTEMPTS) {
            val layout = randomLayout(rng, config)
            if (layout.size !in config.blockCounts) return@repeat
            val search = BlockEscapeSearch(config.boardSize, layout)
            val component = search.explore(MAX_STATES) ?: return@repeat
            val starts = component.states.indices.filter { component.distances[it] in config.minMoves..config.maxMoves }
            if (starts.isEmpty()) return@repeat
            val start = component.states[starts[rng.nextInt(starts.size)]]
            val hex = rng.nextLong().toULong().toString(16).padStart(ID_HEX_WIDTH, '0')
            return BlockEscapePuzzle(
                bankId = "BE-${pack.name}-$hex",
                pack = pack,
                difficulty = config.difficulty,
                boardSize = config.boardSize,
                blocks = search.blocksAt(start),
            )
        }
        throw IllegalStateException("Failed to generate a valid Block Escape puzzle for pack $pack")
    }

    /** True when all positions fit the search limit and the shortest win is in the pack's band. */
    fun isInPack(puzzle: BlockEscapePuzzle): Boolean {
        val config = configFor(puzzle.pack)
        if (puzzle.boardSize != config.boardSize || puzzle.blocks.size !in config.blockCounts) return false
        val component = BlockEscapeSearch(puzzle.boardSize, puzzle.blocks).explore(MAX_STATES) ?: return false
        return component.distances[0] in config.minMoves..config.maxMoves
    }

    private fun randomLayout(rng: SplitMix64, config: PackConfig): List<BlockEscapeBlock> {
        val size = config.boardSize
        val exitRow = BlockEscapeRules.exitRow(size)
        val count = config.blockCounts.first + rng.nextInt(config.blockCounts.last - config.blockCounts.first + 1)
        val key = BlockEscapeBlock(0, exitRow, rng.nextInt(2), 2, BlockOrientation.HORIZONTAL, isKey = true)
        val blocks = arrayListOf(key)
        val occupied = cellsOf(key).toHashSet()
        repeat(PLACEMENT_TRIES) {
            if (blocks.size == count) return blocks
            val horizontal = rng.nextInt(2) == 0
            val length = if (rng.nextInt(3) == 0) 3 else 2
            val line = rng.nextInt(size)
            val position = rng.nextInt(size - length + 1)
            val block = if (horizontal) {
                BlockEscapeBlock(blocks.size, line, position, length, BlockOrientation.HORIZONTAL)
            } else {
                BlockEscapeBlock(blocks.size, position, line, length, BlockOrientation.VERTICAL)
            }
            // A second horizontal block on the exit row could never let the key block pass.
            val closesExit = horizontal && line == exitRow
            val cells = cellsOf(block)
            if (!closesExit && cells.none { it in occupied }) {
                blocks.add(block)
                occupied.addAll(cells)
            }
        }
        return blocks
    }

    private fun cellsOf(block: BlockEscapeBlock): List<Pair<Int, Int>> = List(block.length) { part ->
        if (block.orientation == BlockOrientation.HORIZONTAL) block.row to block.column + part
        else block.row + part to block.column
    }
}
