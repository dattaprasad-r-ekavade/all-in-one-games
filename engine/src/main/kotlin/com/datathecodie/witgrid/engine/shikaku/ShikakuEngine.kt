package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.GameEngine
import com.datathecodie.witgrid.engine.core.Grade
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Shikaku rules and codecs exposed through the shared engine contract. */
object ShikakuEngine : GameEngine<ShikakuPuzzle, ShikakuState> {
    override val id: String = "shikaku"

    override fun decodePuzzle(line: String): ShikakuPuzzle = ShikakuCodec.decode(line)

    override fun encodePuzzle(puzzle: ShikakuPuzzle): String = ShikakuCodec.encode(puzzle)

    override fun initialState(puzzle: ShikakuPuzzle): ShikakuState = ShikakuState.initial(puzzle)

    override fun applyMove(state: ShikakuState, move: Move): ShikakuState = state.withMove(move)

    override fun isSolved(puzzle: ShikakuPuzzle, state: ShikakuState): Boolean =
        ShikakuRules.isSolved(puzzle, state)

    override fun mistakes(puzzle: ShikakuPuzzle, state: ShikakuState): List<Cell> =
        ShikakuRules.mistakes(puzzle, state)

    override fun countSolutions(puzzle: ShikakuPuzzle, limit: Int): Int =
        ShikakuRules.countSolutions(puzzle, limit)

    override fun nextStep(puzzle: ShikakuPuzzle, state: ShikakuState): HintStep? =
        ShikakuTechniqueSolver.nextStep(puzzle, state)

    override fun grade(puzzle: ShikakuPuzzle): Grade = ShikakuTechniqueSolver.grade(puzzle)

    override fun generate(rng: SplitMix64, pack: Pack): ShikakuPuzzle =
        ShikakuGenerator.generate(rng, pack)

    override fun encodeState(state: ShikakuState): ByteArray = ShikakuStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): ShikakuState = ShikakuStateCodec.decode(bytes)
}
