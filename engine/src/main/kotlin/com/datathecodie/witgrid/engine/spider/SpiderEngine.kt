package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Family B [PlayEngine] implementation for Spider Solitaire (`spider`).
 */
object SpiderEngine : PlayEngine<SpiderPuzzle, SpiderState, SpiderAction> {
    override val id: String = "spider"

    override fun decodePuzzle(line: String): SpiderPuzzle = SpiderCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: SpiderPuzzle): String = SpiderCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: SpiderPuzzle): SpiderState = SpiderDeal.deal(puzzle)

    override fun applyAction(state: SpiderState, action: SpiderAction): SpiderState =
        SpiderRules.applyAction(state, action)

    override fun isWon(puzzle: SpiderPuzzle, state: SpiderState): Boolean =
        SpiderRules.isWon(state)

    override fun isLost(puzzle: SpiderPuzzle, state: SpiderState): Boolean {
        if (state.moveCount == 0) return false
        if (isWon(puzzle, state)) return false
        if (state.extraUndos > 0) return false
        return SpiderRules.isDeadlocked(state)
    }

    override fun hintAction(puzzle: SpiderPuzzle, state: SpiderState): SpiderAction? =
        SpiderSolver.hintAction(state)

    override fun generate(rng: SplitMix64, pack: Pack): SpiderPuzzle =
        SpiderGenerator.generate(rng, pack)

    override fun encodeState(state: SpiderState): ByteArray = SpiderStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): SpiderState = SpiderStateCodec.decode(bytes)

    /**
     * Applies one rewarded Continue after failure by restoring [SpiderState.previousState]
     * and granting one fresh grace action. Spent grace on the restored position is not kept,
     * so a later fatal deal can be lost again and Continued again.
     */
    override fun applyContinue(state: SpiderState): SpiderState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        val target = state.previousState ?: state
        return target.copy(
            extraUndos = 1,
        )
    }
}
