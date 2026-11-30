package com.datathecodie.witgrid.games.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperRules
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState

/** Maps a board tap or long press to an engine action when that action is legal. */
internal object MinesweeperBoardInput {
    fun actionForCell(state: MinesweeperState, cellIndex: Int, flag: Boolean): MinesweeperAction? {
        if (cellIndex !in 0 until state.puzzle.cellCount) return null
        val cell = Cell(cellIndex)
        return if (flag) {
            if (MinesweeperRules.isFlagLegal(state, cell)) MinesweeperAction.Flag(cell) else null
        } else {
            if (MinesweeperRules.isRevealLegal(state, cell)) MinesweeperAction.Reveal(cell) else null
        }
    }
}
