package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object FreeCellEngine : PlayEngine<FreeCellPuzzle, FreeCellState, CardMove> {
    override val id: String = "freecell"

    override fun decodePuzzle(line: String): FreeCellPuzzle = FreeCellCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: FreeCellPuzzle): String = FreeCellCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: FreeCellPuzzle): FreeCellState = FreeCellDeal.deal(puzzle)

    override fun applyAction(state: FreeCellState, action: CardMove): FreeCellState =
        FreeCellRules.applyAction(state, action)

    override fun isWon(puzzle: FreeCellPuzzle, state: FreeCellState): Boolean =
        FreeCellRules.isWon(state)

    /**
     * True after at least one action when [state] is deadlocked.
     * Suppressed while the one-action Continue grace ([FreeCellState.extraUndos] > 0) is active.
     */
    override fun isLost(puzzle: FreeCellPuzzle, state: FreeCellState): Boolean {
        if (state.moveCount == 0) return false
        if (isWon(puzzle, state)) return false
        if (state.extraUndos > 0) return false
        return FreeCellRules.isDeadlocked(state)
    }

    /** Hints are deferred to FC2 (FreeCell solver and generator). */
    override fun hintAction(puzzle: FreeCellPuzzle, state: FreeCellState): CardMove? = null

    /** Puzzle generation is deferred to FC2 (FreeCell solver and generator). */
    override fun generate(rng: SplitMix64, pack: Pack): FreeCellPuzzle =
        throw UnsupportedOperationException("FreeCell generator is implemented in FC2")

    override fun encodeState(state: FreeCellState): ByteArray = FreeCellStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): FreeCellState = FreeCellStateCodec.decode(bytes)

    /**
     * Applies one rewarded Continue after failure by restoring [FreeCellState.previousState]
     * and granting a one-action grace in [FreeCellState.extraUndos] so [isLost] clears for the next action.
     */
    override fun applyContinue(state: FreeCellState): FreeCellState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        val target = state.previousState ?: state
        return target.copy(
            extraUndos = target.extraUndos + 1,
        )
    }
}
