package com.datathecodie.witgrid.engine.shikaku.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import com.datathecodie.witgrid.engine.shikaku.ShikakuRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuRulesSpecTest {
    private val unique: ShikakuPuzzle = ShikakuSpecFixtures.uniquePuzzle()
    private val index = ShikakuSpecFixtures::index

    @Test
    fun validFullSolutionIsAccepted() {
        assertTrue(ShikakuRules.isValidSolution(unique))
        assertTrue(ShikakuRules.isValidSolution(unique, ShikakuSpecFixtures.uniqueSolution))
    }

    @Test
    fun rectangleWithNoClueIsRejected() {
        // Cell (0,6) moves to ID 2, whose clue is at (1,0). The cell becomes a region with no clue,
        // and the row 0 block drops to area 6 while its clue is 7.
        val broken = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(index(0, 6) to 2))
        assertFalse(ShikakuRules.isValidSolution(unique, broken))
    }

    @Test
    fun rectangleWithTwoCluesIsRejected() {
        // Cell (2,3) is the single-cell clue 1 (ID 10). Giving it ID 9 puts it in the 6-clue block
        // at rows 2-3, so that block holds two clues and ID 10 loses its clue cell.
        val broken = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(index(2, 3) to 9))
        assertFalse(ShikakuRules.isValidSolution(unique, broken))
    }

    @Test
    fun rectangleWithAreaNotEqualToClueIsRejected() {
        // Cell (6,2) moves to ID 23, the single-cell clue at (6,3). The lower-left block has area 5
        // (clue 6), and ID 23 has area 2 (clue 1).
        val broken = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(index(6, 2) to 23))
        assertFalse(ShikakuRules.isValidSolution(unique, broken))
    }

    @Test
    fun nonRectangularRegionIsRejected() {
        // Cell (3,2) moves to ID 10. The rows 2-3 block becomes an L-shape with five cells,
        // and ID 10 is split into two separated cells.
        val broken = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(index(3, 2) to 10))
        assertFalse(ShikakuRules.isValidSolution(unique, broken))
    }

    @Test
    fun uncoveredCellIsRejected() {
        // ID 0 is not a rectangle, so cell (4,4) is not covered by any rectangle.
        val zeroId = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(index(4, 4) to 0))
        assertFalse(ShikakuRules.isValidSolution(unique, zeroId))

        // ID 24 is past the last rectangle (23 clues), so it is not a valid rectangle either.
        val pastLast = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(index(4, 4) to 24))
        assertFalse(ShikakuRules.isValidSolution(unique, pastLast))
    }

    @Test
    fun uniqueBoardHasExactlyOneSolution() {
        assertEquals(1, ShikakuRules.countSolutions(unique, limit = 2))
    }

    @Test
    fun ambiguousBoardHasTwoSolutions() {
        val diagonal = ShikakuSpecFixtures.diagonalPuzzle()
        assertEquals(2, ShikakuRules.countSolutions(diagonal, limit = 2))
        assertTrue(ShikakuRules.isValidSolution(diagonal, ShikakuSpecFixtures.diagonalRowPartition))
        assertTrue(ShikakuRules.isValidSolution(diagonal, ShikakuSpecFixtures.diagonalColumnPartition))
    }

    @Test
    fun fullRowRectangleIsAcceptedAndRowZeroIsTheOnlyFullRowOfClueOne() {
        // The clue 7 at (0,0) is a full-row rectangle: all seven cells of row 0 share ID 1.
        val rowZero = (0 until ShikakuSpecFixtures.SIZE).map { column -> ShikakuSpecFixtures.uniqueSolution[column] }
        assertEquals(List(ShikakuSpecFixtures.SIZE) { 1 }, rowZero)
        assertTrue(ShikakuRules.isValidSolution(ShikakuSpecFixtures.diagonalPuzzle(), ShikakuSpecFixtures.diagonalRowPartition))
    }

    @Test
    fun solvedStateIsSolvedWithoutMistakes() {
        val state = ShikakuSpecFixtures.completeState(unique, ShikakuSpecFixtures.uniqueSolution)
        assertTrue(ShikakuRules.isSolved(unique, state))
        assertTrue(ShikakuRules.mistakes(unique, state).isEmpty())
    }

    @Test
    fun boardSizesOutsideTheSpecAreRejected() {
        // Plan 17.3 gives sizes 7, 10, 12 and 15 only, so a 5x5 board cannot be built.
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuPuzzle(
                id = "SK-SPEC-5",
                size = 5,
                clues = List(25) { null },
                solution = List(25) { 1 },
                pack = Pack.EASY,
                storedGrade = "single-fitting-rectangle:1",
            )
        }
    }
}
