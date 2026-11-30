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

    override fun hintAction(puzzle: FreeCellPuzzle, state: FreeCellState): CardMove? {
        if (isWon(puzzle, state) || isLost(puzzle, state)) return null
        return FreeCellSolver.solve(state)?.firstOrNull()
    }

    override fun generate(rng: SplitMix64, pack: Pack): FreeCellPuzzle =
        FreeCellGenerator.generate(rng, pack)

    override fun encodeState(state: FreeCellState): ByteArray = FreeCellStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): FreeCellState = FreeCellStateCodec.decode(bytes)

    /**
     * Restores one earlier position and grants one grace action.
     * A second call, before that grace is spent, steps back again. The saved chain is what makes
     * that possible after a reload.
     */
    override fun applyContinue(state: FreeCellState): FreeCellState {
        val target = state.previousState
        require(target != null && (isLost(state.puzzle, state) || state.extraUndos > 0)) {
            "Continue only applies after failure"
        }
        return target.copy(
            extraUndos = 1,
        )
    }
}
