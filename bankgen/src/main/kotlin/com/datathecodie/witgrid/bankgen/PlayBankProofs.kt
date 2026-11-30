package com.datathecodie.witgrid.bankgen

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
