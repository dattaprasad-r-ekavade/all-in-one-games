package com.datathecodie.witgrid.engine.blockescape

data class BlockEscapeState(
    val puzzle: BlockEscapePuzzle,
    val blocks: List<BlockEscapeBlock>,
    val escaped: Boolean = false,
    val moveCount: Int = 0,
) {
    init {
        require(moveCount >= 0) { "Move count must not be negative" }
        require(blocks.map { it.id }.toSet() == puzzle.blocks.map { it.id }.toSet()) {
            "State blocks must match the puzzle blocks"
        }
        for (block in blocks) {
            val original = puzzle.blocks.single { it.id == block.id }
            require(block.length == original.length && block.orientation == original.orientation &&
                block.isKey == original.isKey
            ) { "State block properties must match the puzzle" }
        }
        val keyBlock = blocks.singleOrNull { it.isKey }
        require(keyBlock != null) { "State must contain one key block" }
        if (escaped) {
            require(keyBlock.column == puzzle.boardSize && keyBlock.row == BlockEscapeRules.exitRow(puzzle.boardSize)) {
                "Escaped key block must be beyond the exit"
            }
            BlockEscapeRules.validateBlocks(puzzle.boardSize, blocks.filterNot { it.isKey }, requireKey = false)
        } else {
            BlockEscapeRules.validateLayout(puzzle.boardSize, blocks)
        }
    }
}
