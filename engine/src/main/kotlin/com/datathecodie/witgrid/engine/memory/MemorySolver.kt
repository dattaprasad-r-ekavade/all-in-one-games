package com.datathecodie.witgrid.engine.memory

/** Returns the next flip on a shortest possible win, using the seeded layout. */
object MemorySolver {
    fun hintAction(puzzle: MemoryPuzzle, state: MemoryState): Flip? {
        require(state.puzzle == puzzle) { "State belongs to a different deal" }
        MemoryRules.validateState(state)
        if (MemoryRules.isWon(state) || MemoryRules.isLost(state)) return null

        val symbols = MemoryRules.symbolsFor(puzzle)
        val visibleUnmatched = state.faceUp.indices.filter { state.faceUp[it] && !state.matched[it] }
        if (visibleUnmatched.size == 1) {
            val visible = visibleUnmatched.single()
            val mate = symbols.indices.first { symbols[it] == symbols[visible] && it != visible }
            return Flip(mate)
        }

        val firstUnmatched = state.matched.indices.firstOrNull { !state.matched[it] } ?: return null
        return Flip(firstUnmatched)
    }
}
