package com.datathecodie.witgrid.engine.blockescape

/** Finds a shortest sequence of block slides from a state to the exit. */
object BlockEscapeSolver {
    /** Returns the shortest winning path, an empty path when already won, or null if stuck. */
    fun shortestSolution(state: BlockEscapeState): List<SlideBlock>? {
        if (BlockEscapeRules.isWon(state)) return emptyList()
        return BlockEscapeSearch(state.puzzle.boardSize, state.blocks).shortestPath()
    }
}
