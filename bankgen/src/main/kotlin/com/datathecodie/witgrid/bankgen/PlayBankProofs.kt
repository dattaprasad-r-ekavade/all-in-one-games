package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeSolver
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemorySolver

/**
 * Plays [MemorySolver.hintAction] from the fresh deal.
 * A hint line that ends, loses, or hits the step cap without a win is not a proof.
 * Perfect play flips each card once, so the cap is one step per cell.
 */
internal fun memoryDealIsProvenWin(puzzle: MemoryPuzzle): Boolean {
    var state = MemoryEngine.initialState(puzzle)
    val stepLimit = puzzle.cellCount
    var steps = 0
    while (!MemoryEngine.isWon(puzzle, state)) {
        if (steps >= stepLimit || MemoryEngine.isLost(puzzle, state)) {
            return false
        }
        val hint = MemorySolver.hintAction(puzzle, state) ?: return false
        state = MemoryEngine.applyAction(state, hint)
        steps++
    }
    return true
}

/**
 * Proves a win by replaying the solver's shortest path from the fresh deal.
 * Null is not proof: the search either returns a path or reports that it found none.
 * An empty path is the already-escaped state, which is not a fresh-deal win.
 */
internal fun blockEscapeCanWin(puzzle: BlockEscapePuzzle): Boolean {
    val start = BlockEscapeEngine.initialState(puzzle)
    val path = BlockEscapeSolver.shortestSolution(start) ?: return false
    if (path.isEmpty()) return false
    var state = start
    for (action in path) {
        if (!BlockEscapeRules.isLegalMove(state, action)) return false
        state = BlockEscapeEngine.applyAction(state, action)
    }
    return BlockEscapeEngine.isWon(puzzle, state)
}
