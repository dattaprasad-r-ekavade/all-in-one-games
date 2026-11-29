package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell

/**
 * In-progress play. [hitMine] is set after a legal Reveal on a mine; Continue flags that cell
 * so play can go on (plan 17.3).
 */
data class MinesweeperState(
    val puzzle: MinesweeperPuzzle,
    val mines: List<Boolean>,
    val revealed: List<Boolean>,
    val flagged: List<Boolean>,
    val hitMine: Cell? = null,
) {
    init {
        val cellCount = puzzle.cellCount
        require(mines.size == cellCount) { "Mine list length ${mines.size} does not match $cellCount" }
        require(revealed.size == cellCount) { "Revealed list length ${revealed.size} does not match $cellCount" }
        require(flagged.size == cellCount) { "Flagged list length ${flagged.size} does not match $cellCount" }
        require(mines.count { it } == puzzle.mineCount) {
            "Expected ${puzzle.mineCount} mines, got ${mines.count { it }}"
        }
        require((0 until cellCount).none { revealed[it] && flagged[it] }) {
            "A cell cannot be both revealed and flagged"
        }
        if (hitMine != null) {
            require(hitMine.index in 0 until cellCount) { "Hit mine is outside the board" }
            require(mines[hitMine.index] && revealed[hitMine.index]) {
                "Hit mine must be a revealed mine"
            }
        }
    }
}
