package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuTechniqueSolverTest {
    @Test
    fun singleFittingRectanglesSolveTheUniqueFixtureAndProduceAGrade() {
        val puzzle = rowPartitionPuzzle()
        assertEquals(1, ShikakuRules.countSolutions(puzzle, limit = 2))

        var state = ShikakuState.initial(puzzle)
        val steps = ArrayList<String>()
        while (!ShikakuRules.isSolved(puzzle, state)) {
            val step = requireNotNull(ShikakuTechniqueSolver.nextStep(puzzle, state))
            assertEquals(step, ShikakuTechniqueSolver.nextStep(puzzle, state))
            assertTrue(step.explanation.trim().endsWith('.'))
            assertEquals(1, step.explanation.count { it == '.' || it == '!' || it == '?' })
            steps.add(step.technique.id)
            state = step.moves.fold(state, ShikakuState::withMove)
            assertTrue(ShikakuRules.mistakes(puzzle, state).isEmpty())
        }

        assertTrue(ShikakuRules.isSolved(puzzle, state))
        assertEquals(7, steps.size)
        assertTrue(steps.all { it == "single-fitting-rectangle" })
        val grade = ShikakuTechniqueSolver.grade(puzzle)
        assertEquals(steps.size, grade.stepCount)
        assertEquals("single-fitting-rectangle", grade.hardestTechnique?.id)
        assertEquals(Pack.EASY, grade.pack)
    }

    @Test
    fun ambiguousPuzzleStaysStuckAndCannotBeGraded() {
        val puzzle = twoPartitionPuzzle()

        assertEquals(2, ShikakuRules.countSolutions(puzzle, limit = 2))
        assertNull(ShikakuTechniqueSolver.nextStep(puzzle, ShikakuState.initial(puzzle)))
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuTechniqueSolver.grade(puzzle)
        }
    }

    @Test
    fun incorrectEntriesAndSolvedBoardsHaveNoHint() {
        val puzzle = rowPartitionPuzzle()
        val incorrect = ShikakuState.initial(puzzle).withMove(Move.SetDigit(Cell(1), 2))
        val solved = puzzle.solution.indices
            .filter { it !in puzzle.clueCellIndices }
            .fold(ShikakuState.initial(puzzle)) { state, cell ->
                state.withMove(Move.SetDigit(Cell(cell), puzzle.solution[cell]))
            }

        assertFalse(ShikakuRules.mistakes(puzzle, incorrect).isEmpty())
        assertNull(ShikakuTechniqueSolver.nextStep(puzzle, incorrect))
        assertTrue(ShikakuRules.isSolved(puzzle, solved))
        assertNull(ShikakuTechniqueSolver.nextStep(puzzle, solved))
    }

    @Test
    fun partialAssignmentForcesTheRectangleThatCoversThoseCells() {
        val puzzle = topRowPartialPuzzle()
        assertTrue(ShikakuRules.isValidSolution(puzzle))
        val state = ShikakuState.initial(puzzle).withMove(Move.SetDigit(Cell(3), 1))
        assertTrue(ShikakuRules.mistakes(puzzle, state).isEmpty())

        val step = requireNotNull(ShikakuTechniqueSolver.nextStep(puzzle, state))
        assertEquals("single-fitting-rectangle", step.technique.id)
        val moves = step.moves.filterIsInstance<Move.SetDigit>()
        assertEquals(listOf(1, 2), moves.map { it.cell.index })
        assertTrue(moves.all { it.digit == 1 })
        assertTrue(moves.none { it.cell.index == 8 })
    }

    @Test
    fun gradeCodecRoundTripsSupportedTechniquesAndRejectsMalformedValues() {
        val grade = ShikakuTechniqueSolver.grade(rowPartitionPuzzle())
        val encoded = ShikakuGradeCodec.encode(grade)

        assertEquals("single-fitting-rectangle:7", encoded)
        ShikakuGradeCodec.validate(encoded)
        ShikakuGradeCodec.validate("none:0")
        listOf("", "none", "none:1", "single-fitting-rectangle:0", "none:-1", "unknown:1", "none:0:1")
            .forEach { value ->
                assertThrows(IllegalArgumentException::class.java) {
                    ShikakuGradeCodec.validate(value)
                }
            }
    }

    /**
     * Clue 1 at (0,0) has area 4. Cell (0,3) is already assigned to it, so only the 1×4
     * along row 0 covers that cell. The 2×2 and the 4×1 do not.
     */
    private fun topRowPartialPuzzle(): ShikakuPuzzle {
        val size = 7
        val cellCount = size * size
        val clues = MutableList<Int?>(cellCount) { null }
        val solution = MutableList(cellCount) { 0 }
        clues[0] = 4
        clues[4] = 3
        for (row in 1..5) clues[row * size + 6] = 6
        clues[6 * size] = 6
        clues[6 * size + 1] = 6
        for (column in 0..3) solution[column] = 1
        for (column in 4..6) solution[column] = 2
        for (row in 1..6) solution[row * size] = 8
        for (row in 1..5) {
            for (column in 1..6) solution[row * size + column] = row + 2
        }
        for (column in 1..6) solution[6 * size + column] = 9
        return ShikakuPuzzle(
            id = "partial-top-row",
            size = size,
            clues = clues,
            solution = solution,
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:1",
        )
    }

    private fun rowPartitionPuzzle(): ShikakuPuzzle {
        val clues = MutableList<Int?>(49) { null }
        val solution = MutableList(49) { cell -> cell / 7 + 1 }
        for (row in 0 until 7) clues[row * 7] = 7
        return ShikakuPuzzle(
            id = "row-partition",
            size = 7,
            clues = clues,
            solution = solution,
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:7",
        )
    }

    private fun twoPartitionPuzzle(): ShikakuPuzzle {
        val clues = MutableList<Int?>(49) { 1 }
        clues[0] = 2
        clues[8] = 2
        clues[1] = null
        clues[7] = null
        val clueIds = clues.indices.filter { clues[it] != null }
            .mapIndexed { index, cell -> cell to (index + 1) }
            .toMap()
        val solution = MutableList(49) { cell -> clueIds[cell] ?: 0 }
        solution[0] = 1
        solution[1] = 1
        solution[7] = 7
        solution[8] = 7
        return ShikakuPuzzle(
            id = "two-partitions",
            size = 7,
            clues = clues,
            solution = solution,
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:1",
        )
    }
}
