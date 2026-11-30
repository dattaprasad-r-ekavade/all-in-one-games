package com.datathecodie.witgrid.engine.coloursort

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object ColourSortEngine : PlayEngine<ColourSortPuzzle, ColourSortState, ColourSortAction> {
    override val id: String = "coloursort"

    override fun decodePuzzle(line: String): ColourSortPuzzle = ColourSortCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: ColourSortPuzzle): String = ColourSortCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: ColourSortPuzzle): ColourSortState =
        ColourSortState(
            puzzle = puzzle,
            tubes = puzzle.initialTubes.map { it.toList() },
            pourCount = 0,
        )

    override fun applyAction(state: ColourSortState, action: ColourSortAction): ColourSortState {
        val nextTubes = ColourSortRules.applyPour(state.tubes, action.from, action.to)
        return state.copy(tubes = nextTubes, pourCount = state.pourCount + 1)
    }

    override fun isWon(puzzle: ColourSortPuzzle, state: ColourSortState): Boolean =
        ColourSortRules.isWon(state.tubes)

    override fun isLost(puzzle: ColourSortPuzzle, state: ColourSortState): Boolean =
        ColourSortRules.isStuckAfterPlay(state.tubes, state.pourCount)

    override fun hintAction(puzzle: ColourSortPuzzle, state: ColourSortState): ColourSortAction? =
        hintAction(puzzle, state, maxShortestExploredStates = ColourSortSolver.MAX_EXPLORED_STATES)

    internal fun hintAction(
        puzzle: ColourSortPuzzle,
        state: ColourSortState,
        maxShortestExploredStates: Int,
        maxGreedyExploredStates: Int = ColourSortSolver.MAX_GREEDY_EXPLORED_STATES,
    ): ColourSortAction? {
        if (isWon(puzzle, state) || isLost(puzzle, state)) return null
        return ColourSortSolver.hintAction(
            tubes = state.tubes,
            maxShortestExploredStates = maxShortestExploredStates,
            maxGreedyExploredStates = maxGreedyExploredStates,
        )
    }

    override fun generate(rng: SplitMix64, pack: Pack): ColourSortPuzzle =
        ColourSortGenerator.generate(rng, pack)

    override fun encodeState(state: ColourSortState): ByteArray = ColourSortStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): ColourSortState = ColourSortStateCodec.decode(bytes)

    override fun applyContinue(state: ColourSortState): ColourSortState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        return state.copy(tubes = state.tubes + listOf(emptyList()), pourCount = 0)
    }
}