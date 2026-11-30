package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Family B rules and persistence for numbered sliding-tile levels. */
object SlidingEngine : PlayEngine<SlidingPuzzle, SlidingState, SlideTile> {
    override val id: String = "sliding"

    override fun decodePuzzle(line: String): SlidingPuzzle = SlidingCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: SlidingPuzzle): String = SlidingCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: SlidingPuzzle): SlidingState {
        SlidingCodec.encodePuzzle(puzzle)
        return SlidingState(puzzle, puzzle.initialTiles.toList(), moveCount = 0)
    }

    override fun applyAction(state: SlidingState, action: SlideTile): SlidingState {
        SlidingCodec.encodePuzzle(state.puzzle)
        require(state.moveCount >= 0) { "Invalid move count" }
        require(state.moveCount < Int.MAX_VALUE) { "Move count is exhausted" }
        require(!isWon(state.puzzle, state)) { "Cannot slide a tile after the level is won" }
        val nextTiles = SlidingRules.applySlide(state.tiles, state.puzzle.size, action)
        return state.copy(tiles = nextTiles, moveCount = state.moveCount + 1)
    }

    override fun isWon(puzzle: SlidingPuzzle, state: SlidingState): Boolean {
        require(puzzle == state.puzzle) { "State belongs to another puzzle" }
        return SlidingRules.isWon(puzzle.size, state.tiles)
    }

    /** Sliding levels have no fail state; every valid permutation can reach the goal. */
    override fun isLost(puzzle: SlidingPuzzle, state: SlidingState): Boolean = false

    override fun hintAction(puzzle: SlidingPuzzle, state: SlidingState): SlideTile? {
        require(puzzle == state.puzzle) { "State belongs to another puzzle" }
        if (isWon(puzzle, state)) return null
        return SlidingSolver.hintAction(state.tiles, puzzle.size)
    }

    override fun generate(rng: SplitMix64, pack: Pack): SlidingPuzzle = SlidingGenerator.generate(rng, pack)

    override fun encodeState(state: SlidingState): ByteArray = SlidingStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): SlidingState = SlidingStateCodec.decode(bytes)

    override fun applyContinue(state: SlidingState): SlidingState =
        throw IllegalArgumentException("Sliding levels cannot fail and do not support Continue")
}
