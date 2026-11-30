package com.datathecodie.witgrid.games.sliding

import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingState

/** Maps a tapped tile to the sole legal action available from that cell. */
internal object SlidingBoardInput {
    fun tapCell(state: SlidingState, cell: Int): SlideTile? {
        require(cell in state.tiles.indices) { "Tapped cell $cell outside board" }
        if (SlidingEngine.isWon(state.puzzle, state)) return null
        val blank = state.tiles.indexOf(0)
        val size = state.puzzle.size
        val rowDistance = kotlin.math.abs(cell / size - blank / size)
        val columnDistance = kotlin.math.abs(cell % size - blank % size)
        return if (rowDistance + columnDistance == 1) SlideTile(cell) else null
    }

    fun isHinted(cell: Int, hintedCell: Int?): Boolean = cell == hintedCell
}
