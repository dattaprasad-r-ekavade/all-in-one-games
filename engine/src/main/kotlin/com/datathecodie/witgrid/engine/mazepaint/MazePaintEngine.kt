package com.datathecodie.witgrid.engine.mazepaint

/** Family B x1 rules and persistence. Generation and hints are added by the x2 card. */
object MazePaintEngine {
    fun decodePuzzle(line: String): MazePaintPuzzle = MazePaintCodec.decodeLine(line)

    fun encodePuzzle(puzzle: MazePaintPuzzle): String = MazePaintCodec.encodePuzzle(puzzle)

    fun initialState(puzzle: MazePaintPuzzle): MazePaintState =
        MazePaintState(
            puzzle = puzzle,
            ballCell = puzzle.startCell,
            paintedCells = setOf(puzzle.startCell),
            rollCount = 0,
        )

    fun applyAction(state: MazePaintState, action: Roll): MazePaintState {
        val traversed = MazePaintRules.cellsAlongRoll(state.puzzle, state.ballCell, action.direction)
        require(traversed.isNotEmpty()) { "Roll must move the ball" }
        return state.copy(
            ballCell = traversed.last(),
            paintedCells = state.paintedCells + traversed,
            rollCount = state.rollCount + 1,
        )
    }

    fun isWon(puzzle: MazePaintPuzzle, state: MazePaintState): Boolean =
        MazePaintRules.isWon(puzzle, state.paintedCells)

    /** Maze Paint has no failure state; rolls cannot remove paint or make a maze unwinnable. */
    fun isLost(puzzle: MazePaintPuzzle, state: MazePaintState): Boolean = false

    fun encodeState(state: MazePaintState): ByteArray = MazePaintStateCodec.encode(state)

    fun decodeState(bytes: ByteArray): MazePaintState = MazePaintStateCodec.decode(bytes)
}
