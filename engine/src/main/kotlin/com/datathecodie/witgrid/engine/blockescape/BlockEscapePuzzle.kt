package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack

data class BlockEscapePuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val boardSize: Int,
    val blocks: List<BlockEscapeBlock>,
) {
    init {
        require(bankId.isNotBlank() && bankId.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid bank id"
        }
        require(difficulty.isNotBlank() && difficulty.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid difficulty"
        }
        require(boardSize == BlockEscapeRules.boardSizeFor(pack)) {
            "Board size does not match pack $pack"
        }
        BlockEscapeRules.validateLayout(boardSize, blocks)
    }
}
