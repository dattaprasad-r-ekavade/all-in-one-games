package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Family B engine facade for Memory Pairs. */
object MemoryEngine : PlayEngine<MemoryPuzzle, MemoryState, Flip> {
    override val id: String = "memory"

    override fun decodePuzzle(line: String): MemoryPuzzle = MemoryCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: MemoryPuzzle): String = MemoryCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: MemoryPuzzle): MemoryState = MemoryRules.initialState(puzzle)

    override fun applyAction(state: MemoryState, action: Flip): MemoryState = MemoryRules.applyFlip(state, action)

    override fun isWon(puzzle: MemoryPuzzle, state: MemoryState): Boolean =
        puzzle == state.puzzle && MemoryRules.isWon(state)

    override fun isLost(puzzle: MemoryPuzzle, state: MemoryState): Boolean =
        puzzle == state.puzzle && MemoryRules.isLost(state)

    override fun hintAction(puzzle: MemoryPuzzle, state: MemoryState): Flip? =
        MemorySolver.hintAction(puzzle, state)

    override fun generate(rng: SplitMix64, pack: Pack): MemoryPuzzle = MemoryGenerator.generate(rng, pack)

    override fun encodeState(state: MemoryState): ByteArray = MemoryCodec.encodeState(state)

    override fun decodeState(bytes: ByteArray): MemoryState = MemoryCodec.decodeState(bytes)

    override fun applyContinue(state: MemoryState): MemoryState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        val currentLimit = state.puzzle.flipLimit ?: 0
        return state.copy(puzzle = state.puzzle.copy(flipLimit = currentLimit + CONTINUE_EXTRA_FLIPS))
    }

    const val CONTINUE_EXTRA_FLIPS: Int = 5
}
