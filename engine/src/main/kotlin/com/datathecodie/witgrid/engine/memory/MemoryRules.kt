package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.SplitMix64

/** Seeded deal, flip rules and end-state checks for Memory Pairs. */
object MemoryRules {
    fun symbolsFor(puzzle: MemoryPuzzle): List<Int> {
        val symbols = ArrayList<Int>(puzzle.cellCount)
        repeat(puzzle.pairCount) { symbol ->
            symbols += symbol
            symbols += symbol
        }
        val rng = SplitMix64(puzzle.seed)
        for (index in symbols.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = symbols[index]
            symbols[index] = symbols[other]
            symbols[other] = temporary
        }
        return symbols.toList()
    }

    fun initialState(puzzle: MemoryPuzzle): MemoryState = MemoryState(
        puzzle = puzzle,
        faceUp = List(puzzle.cellCount) { false },
        matched = List(puzzle.cellCount) { false },
        flipCount = 0,
    )

    fun applyFlip(state: MemoryState, action: Flip): MemoryState {
        require(!isWon(state)) { "Cannot flip a card: deal is already won" }
        require(!isLost(state)) { "Cannot flip a card: deal is already lost" }
        require(action.cell in 0 until state.puzzle.cellCount) { "Card index is outside the board" }
        require(!state.matched[action.cell]) { "Cannot flip a matched card" }

        val symbols = symbolsFor(state.puzzle)
        val nextFaceUp = state.faceUp.toMutableList()
        val visibleUnmatched = nextFaceUp.indices.filter { nextFaceUp[it] && !state.matched[it] }
        if (visibleUnmatched.size == 1) {
            require(visibleUnmatched.single() != action.cell) { "Card is already face up" }
        }
        if (visibleUnmatched.size == 2) {
            visibleUnmatched.forEach { nextFaceUp[it] = false }
        }

        nextFaceUp[action.cell] = true
        val nextMatched = state.matched.toMutableList()
        val otherVisible = nextFaceUp.indices.firstOrNull { it != action.cell && nextFaceUp[it] && !nextMatched[it] }
        if (otherVisible != null && symbols[otherVisible] == symbols[action.cell]) {
            nextMatched[otherVisible] = true
            nextMatched[action.cell] = true
        }

        return MemoryState(
            puzzle = state.puzzle,
            faceUp = nextFaceUp.toList(),
            matched = nextMatched.toList(),
            flipCount = state.flipCount + 1,
            extraFlips = state.extraFlips,
        )
    }

    fun isWon(state: MemoryState): Boolean = state.matched.all { it }

    fun isLost(state: MemoryState): Boolean =
        state.puzzle.flipLimit?.let { state.flipCount >= it + state.extraFlips && !isWon(state) } ?: false

    fun validateState(state: MemoryState) {
        val cellCount = state.puzzle.cellCount
        require(state.faceUp.size == cellCount && state.matched.size == cellCount) {
            "State card lists do not match the board"
        }
        require(state.flipCount >= 0) { "Flip count must not be negative" }
        require(state.extraFlips >= 0) { "Extra flips must not be negative" }
        require(state.matched.indices.all { !state.matched[it] || state.faceUp[it] }) {
            "Matched cards must remain face up"
        }
        val visibleUnmatched = state.faceUp.indices.filter { state.faceUp[it] && !state.matched[it] }
        require(visibleUnmatched.size <= 2) { "More than two unmatched cards are face up" }
        if (visibleUnmatched.size == 2) {
            val symbols = symbolsFor(state.puzzle)
            require(symbols[visibleUnmatched[0]] != symbols[visibleUnmatched[1]]) {
                "Matching face-up cards must be marked matched"
            }
        }
    }
}
