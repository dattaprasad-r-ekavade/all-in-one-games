package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack

/**
 * Deal specification: mine-layout seed, opening cell, and pack size.
 * The bank stores the seed and the opening cell; mines are placed at deal time.
 */
data class MinesweeperPuzzle(
    val bankId: String,
    val pack: Pack,
    val difficulty: String,
    val seed: Long,
    val opening: Cell,
) {
    val board: MinesweeperBoard = MinesweeperRules.boardFor(pack)
    val mineCount: Int = MinesweeperRules.mineCountFor(pack)
    val cellCount: Int get() = board.cellCount

    init {
        require(bankId.isNotBlank() && bankId.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid bankId: $bankId"
        }
        require(difficulty.isNotBlank() && difficulty.none { it == '|' || it == '\n' || it == '\r' }) {
            "Invalid difficulty: $difficulty"
        }
        require(opening.index in 0 until cellCount) {
            "Opening cell ${opening.index} is outside a $cellCount-cell board"
        }
    }
}
