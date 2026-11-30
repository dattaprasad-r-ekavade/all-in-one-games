package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object NutsBoltsEngine : PlayEngine<NutsBoltsPuzzle, NutsBoltsState, NutsBoltsAction> {
    override val id: String = "nutsbolts"

    override fun decodePuzzle(line: String): NutsBoltsPuzzle = NutsBoltsCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: NutsBoltsPuzzle): String = NutsBoltsCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: NutsBoltsPuzzle): NutsBoltsState =
        NutsBoltsState(
            puzzle = puzzle,
            bolts = puzzle.initialBolts.map { it.toList() },
            moveCount = 0,
        )

    override fun applyAction(state: NutsBoltsState, action: NutsBoltsAction): NutsBoltsState {
        val capacity = NutsBoltsRules.capacityFor(state.puzzle.pack)
        val nextBolts = NutsBoltsRules.applyMove(state.bolts, action.from, action.to, capacity)
        return state.copy(bolts = nextBolts, moveCount = state.moveCount + 1)
    }

    override fun isWon(puzzle: NutsBoltsPuzzle, state: NutsBoltsState): Boolean =
        NutsBoltsRules.isWon(state.bolts, NutsBoltsRules.capacityFor(puzzle.pack))

    override fun isLost(puzzle: NutsBoltsPuzzle, state: NutsBoltsState): Boolean =
        NutsBoltsRules.isStuckAfterPlay(
            state.bolts,
            state.moveCount,
            NutsBoltsRules.capacityFor(puzzle.pack),
        )

    override fun hintAction(puzzle: NutsBoltsPuzzle, state: NutsBoltsState): NutsBoltsAction? =
        hintAction(puzzle, state, maxShortestExploredStates = NutsBoltsSolver.MAX_EXPLORED_STATES)

    internal fun hintAction(
        puzzle: NutsBoltsPuzzle,
        state: NutsBoltsState,
        maxShortestExploredStates: Int,
        maxGreedyExploredStates: Int = NutsBoltsSolver.MAX_GREEDY_EXPLORED_STATES,
    ): NutsBoltsAction? {
        if (isWon(puzzle, state) || isLost(puzzle, state)) return null
        val capacity = NutsBoltsRules.capacityFor(puzzle.pack)
        return NutsBoltsSolver.hintAction(
            bolts = state.bolts,
            capacity = capacity,
            maxShortestExploredStates = maxShortestExploredStates,
            maxGreedyExploredStates = maxGreedyExploredStates,
        )
    }

    override fun generate(rng: SplitMix64, pack: Pack): NutsBoltsPuzzle =
        NutsBoltsGenerator.generate(rng, pack)

    override fun encodeState(state: NutsBoltsState): ByteArray = NutsBoltsStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): NutsBoltsState = NutsBoltsStateCodec.decode(bytes)

    override fun applyContinue(state: NutsBoltsState): NutsBoltsState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        return state.copy(bolts = state.bolts + listOf(emptyList()), moveCount = 0)
    }
}
