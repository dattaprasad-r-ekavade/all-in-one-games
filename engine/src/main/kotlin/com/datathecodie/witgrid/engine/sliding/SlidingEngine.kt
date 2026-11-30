package com.datathecodie.witgrid.engine.sliding

/** Family B rules and persistence for numbered sliding-tile levels. */
object SlidingEngine {
    val id: String = "sliding"

    fun decodePuzzle(line: String): SlidingPuzzle = SlidingCodec.decodeLine(line)

    fun encodePuzzle(puzzle: SlidingPuzzle): String = SlidingCodec.encodePuzzle(puzzle)

    fun initialState(puzzle: SlidingPuzzle): SlidingState {
        SlidingCodec.encodePuzzle(puzzle)
        return SlidingState(puzzle, puzzle.initialTiles.toList(), moveCount = 0)
    }

    fun applyAction(state: SlidingState, action: SlideTile): SlidingState {
        SlidingCodec.encodePuzzle(state.puzzle)
        require(state.moveCount >= 0) { "Invalid move count" }
        require(state.moveCount < Int.MAX_VALUE) { "Move count is exhausted" }
        require(!isWon(state.puzzle, state)) { "Cannot slide a tile after the level is won" }
        val nextTiles = SlidingRules.applySlide(state.tiles, state.puzzle.size, action)
        return state.copy(tiles = nextTiles, moveCount = state.moveCount + 1)
    }

    fun isWon(puzzle: SlidingPuzzle, state: SlidingState): Boolean {
        require(puzzle == state.puzzle) { "State belongs to another puzzle" }
        return SlidingRules.isWon(puzzle.size, state.tiles)
    }

    /** Sliding levels have no fail state; every valid permutation can reach the goal. */
    fun isLost(puzzle: SlidingPuzzle, state: SlidingState): Boolean = false

    fun encodeState(state: SlidingState): ByteArray = SlidingStateCodec.encode(state)

    fun decodeState(bytes: ByteArray): SlidingState = SlidingStateCodec.decode(bytes)
}
