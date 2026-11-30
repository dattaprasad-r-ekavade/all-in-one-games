package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object BlockEscapeEngine : PlayEngine<BlockEscapePuzzle, BlockEscapeState, SlideBlock> {
    override val id: String = "blockescape"

    override fun decodePuzzle(line: String): BlockEscapePuzzle = BlockEscapeCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: BlockEscapePuzzle): String = BlockEscapeCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: BlockEscapePuzzle): BlockEscapeState =
        BlockEscapeState(puzzle, puzzle.blocks.map { it.copy() })

    override fun applyAction(state: BlockEscapeState, action: SlideBlock): BlockEscapeState =
        BlockEscapeRules.applyMove(state, action)

    override fun isWon(puzzle: BlockEscapePuzzle, state: BlockEscapeState): Boolean =
        state.puzzle == puzzle && BlockEscapeRules.isWon(state)

    override fun isLost(puzzle: BlockEscapePuzzle, state: BlockEscapeState): Boolean =
        state.puzzle == puzzle && BlockEscapeRules.isLost(state)

    override fun hintAction(puzzle: BlockEscapePuzzle, state: BlockEscapeState): SlideBlock? {
        if (isWon(puzzle, state) || isLost(puzzle, state)) return null
        return BlockEscapeSolver.shortestSolution(state)?.firstOrNull()
    }

    override fun generate(rng: SplitMix64, pack: Pack): BlockEscapePuzzle =
        BlockEscapeGenerator.generate(rng, pack)

    override fun encodeState(state: BlockEscapeState): ByteArray = BlockEscapeStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): BlockEscapeState = BlockEscapeStateCodec.decode(bytes)

    override fun applyContinue(state: BlockEscapeState): BlockEscapeState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        return state
    }
}
