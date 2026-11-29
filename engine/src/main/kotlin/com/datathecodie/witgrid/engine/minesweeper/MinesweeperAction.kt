package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell

/** Family B player actions: reveal a hidden cell, or toggle a flag on a hidden cell. */
sealed interface MinesweeperAction {
    data class Reveal(val cell: Cell) : MinesweeperAction

    data class Flag(val cell: Cell) : MinesweeperAction
}
