package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object MazePaintEngine : PlayEngine<MazePaintPuzzle, MazePaintState, Roll> {
    override val id: String = "mazepaint"

    override fun decodePuzzle(line: String): MazePaintPuzzle = MazePaintCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: MazePaintPuzzle): String = MazePaintCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: MazePaintPuzzle): MazePaintState =
        MazePaintState(
            puzzle = puzzle,
            ballCell = puzzle.startCell,
            paintedCells = setOf(puzzle.startCell),
            rollCount = 0,
        )

    override fun applyAction(state: MazePaintState, action: Roll): MazePaintState {
        val traversed = MazePaintRules.cellsAlongRoll(state.puzzle, state.ballCell, action.direction)
        require(traversed.isNotEmpty()) { "Roll must move the ball" }
        return state.copy(
            ballCell = traversed.last(),
            paintedCells = state.paintedCells + traversed,
            rollCount = state.rollCount + 1,
        )
    }

    override fun isWon(puzzle: MazePaintPuzzle, state: MazePaintState): Boolean =
        MazePaintRules.isWon(puzzle, state.paintedCells)

    /** Maze Paint has no failure state; rolls cannot remove paint or make a maze unwinnable. */
    override fun isLost(puzzle: MazePaintPuzzle, state: MazePaintState): Boolean = false

    override fun hintAction(puzzle: MazePaintPuzzle, state: MazePaintState): Roll? {
        if (isWon(puzzle, state)) return null
        return MazePaintSolver.solve(puzzle, state)?.firstOrNull()
    }

    override fun generate(rng: SplitMix64, pack: Pack): MazePaintPuzzle =
        MazePaintGenerator.generate(rng, pack)

    override fun encodeState(state: MazePaintState): ByteArray = MazePaintStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): MazePaintState = MazePaintStateCodec.decode(bytes)

    override fun applyContinue(state: MazePaintState): MazePaintState {
        throw IllegalArgumentException("Maze Paint has no failure state")
    }
}
