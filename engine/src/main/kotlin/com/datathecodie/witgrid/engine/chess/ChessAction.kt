package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.core.Cell

/** A move from one square to another; a pawn reaching the last rank promotes to a queen. */
data class Move(val from: Cell, val to: Cell) {
    init {
        require(from.index in 0 until 64) { "Move from-cell outside chessboard" }
        require(to.index in 0 until 64) { "Move to-cell outside chessboard" }
        require(from != to) { "Move squares must be different" }
    }
}
