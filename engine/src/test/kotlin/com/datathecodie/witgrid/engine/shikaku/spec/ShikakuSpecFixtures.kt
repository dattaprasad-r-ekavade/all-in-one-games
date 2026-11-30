package com.datathecodie.witgrid.engine.shikaku.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import com.datathecodie.witgrid.engine.shikaku.ShikakuRules
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.engine.shikaku.ShikakuTechniqueSolver

/**
 * Hand-made 7x7 Shikaku boards for independent plan 17.3 checks.
 * The smallest supported board is 7x7, so every hand-made board uses that size.
 * Answers were worked out by hand from the rules, not copied from the solver.
 */
internal object ShikakuSpecFixtures {
    const val SIZE = 7
    const val CELL_COUNT = 49

    /** Row-major index of a cell. */
    fun index(row: Int, column: Int): Int = row * SIZE + column

    /**
     * Unique board. Rows 1 and 4 are all single-cell clues (area 1), and column 3 has
     * single-cell clues in rows 2, 3, 5 and 6. Those cells split the board into five blocks:
     * row 0 (7 cells, clue 7), and four 3x2 blocks of 6 cells (rows 2-3 and 5-6, columns 0-2
     * and 4-6). Each block holds one clue equal to its area, and no block touches another.
     * Because every single-cell clue is forced and no rectangle can cross a single-cell clue,
     * each block must be exactly its own rectangle, so the answer is unique.
     */
    private val uniqueClueRows: List<List<Int?>> = listOf(
        listOf(7, null, null, null, null, null, null),
        listOf(1, 1, 1, 1, 1, 1, 1),
        listOf(6, null, null, 1, 6, null, null),
        listOf(null, null, null, 1, null, null, null),
        listOf(1, 1, 1, 1, 1, 1, 1),
        listOf(6, null, null, 1, 6, null, null),
        listOf(null, null, null, 1, null, null, null),
    )

    /**
     * Rectangle IDs in row-major order. IDs follow the clue cells in row-major order, so
     * row 0 is ID 1, the clue at (2,0) is ID 9, and the clue at (6,3) is ID 23.
     */
    private val uniqueSolutionRows: List<List<Int>> = listOf(
        listOf(1, 1, 1, 1, 1, 1, 1),
        listOf(2, 3, 4, 5, 6, 7, 8),
        listOf(9, 9, 9, 10, 11, 11, 11),
        listOf(9, 9, 9, 12, 11, 11, 11),
        listOf(13, 14, 15, 16, 17, 18, 19),
        listOf(20, 20, 20, 21, 22, 22, 22),
        listOf(20, 20, 20, 23, 22, 22, 22),
    )

    val uniqueClues: List<Int?> = uniqueClueRows.flatten()
    val uniqueSolution: List<Int> = uniqueSolutionRows.flatten()

    fun uniquePuzzle(): ShikakuPuzzle = ShikakuPuzzle(
        id = "SK-SPEC-UNIQUE",
        size = SIZE,
        clues = uniqueClues,
        solution = uniqueSolution,
        pack = Pack.EASY,
        storedGrade = "single-fitting-rectangle:1",
    )

    /** Same unique board with some rectangle IDs changed, one entry per changed cell index. */
    fun uniqueSolutionWith(changes: Map<Int, Int>): List<Int> =
        uniqueSolution.mapIndexed { cell, id -> changes[cell] ?: id }

    /**
     * Diagonal board: a clue of area 7 at each of (0,0), (1,1) ... (6,6). A 7-cell rectangle in
     * a 7x7 board is a full row or a full column. Row 0 is forced to be a row or a column, and
     * the rest follows, so the board has exactly two solutions: all rows, or all columns.
     */
    val diagonalClues: List<Int?> = List(CELL_COUNT) { cell ->
        if (cell / SIZE == cell % SIZE) 7 else null
    }

    /** All rows: cell (r,c) belongs to rectangle r+1, which is clue (r,r). */
    val diagonalRowPartition: List<Int> = List(CELL_COUNT) { cell -> cell / SIZE + 1 }

    /** All columns: cell (r,c) belongs to rectangle c+1, which is clue (c,c). */
    val diagonalColumnPartition: List<Int> = List(CELL_COUNT) { cell -> cell % SIZE + 1 }

    fun diagonalPuzzle(): ShikakuPuzzle = ShikakuPuzzle(
        id = "SK-SPEC-DIAGONAL",
        size = SIZE,
        clues = diagonalClues,
        solution = diagonalRowPartition,
        pack = Pack.EASY,
        storedGrade = "single-fitting-rectangle:1",
    )

    /** A state where every non-clue cell is set to the given solution. */
    fun completeState(puzzle: ShikakuPuzzle, solution: List<Int>): ShikakuState {
        val clueCells = puzzle.clueCellIndices.toSet()
        return (0 until puzzle.grid.cellCount)
            .filter { cell -> cell !in clueCells }
            .fold(ShikakuState.initial(puzzle)) { state, cell ->
                state.withMove(Move.SetDigit(Cell(cell), solution[cell]))
            }
    }

    /**
     * Applies technique steps until the board is solved. Fails if the solver needs a guess,
     * if a step makes a mistake, or if it takes more steps than there are cells.
     */
    fun solveWithTechniques(puzzle: ShikakuPuzzle): ShikakuState {
        var state = ShikakuState.initial(puzzle)
        var steps = 0
        while (!ShikakuRules.isSolved(puzzle, state)) {
            val step = ShikakuTechniqueSolver.nextStep(puzzle, state)
            check(step != null) { "Technique solver needs a guess after $steps steps" }
            steps += 1
            check(steps <= puzzle.grid.cellCount) { "Technique solver took more steps than cells" }
            state = step.moves.fold(state, ShikakuState::withMove)
            check(ShikakuRules.mistakes(puzzle, state).isEmpty()) { "Technique step made a mistake" }
        }
        return state
    }
}
