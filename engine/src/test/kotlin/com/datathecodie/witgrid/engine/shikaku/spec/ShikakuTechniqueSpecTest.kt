package com.datathecodie.witgrid.engine.shikaku.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.shikaku.ShikakuRules
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.engine.shikaku.ShikakuTechniqueSolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuTechniqueSpecTest {
    @Test
    fun easyUniqueBoardIsSolvedByTechniquesWithoutAGuess() {
        val puzzle = ShikakuSpecFixtures.uniquePuzzle()
        val solved = ShikakuSpecFixtures.solveWithTechniques(puzzle)
        assertTrue(ShikakuRules.isSolved(puzzle, solved))
        assertTrue(ShikakuRules.mistakes(puzzle, solved).isEmpty())
    }

    @Test
    fun firstStepOnTheUniqueBoardIsAnExplainedDeduction() {
        val puzzle = ShikakuSpecFixtures.uniquePuzzle()
        val step = ShikakuTechniqueSolver.nextStep(puzzle, ShikakuState.initial(puzzle))
        assertTrue(step != null)
        assertTrue(step!!.moves.isNotEmpty())
        assertTrue(step.explanation.isNotBlank())
    }

    @Test
    fun ambiguousBoardGivesNoTechniqueStep() {
        // Both the all-rows and the all-columns partitions fit every technique, so the solver
        // has no deduction and would have to guess. Plan 6.5 forbids that for bank puzzles.
        val puzzle = ShikakuSpecFixtures.diagonalPuzzle()
        assertNull(ShikakuTechniqueSolver.nextStep(puzzle, ShikakuState.initial(puzzle)))
    }

    @Test
    fun gradedUniqueBoardReportsTheEasyPack() {
        val grade = ShikakuTechniqueSolver.grade(ShikakuSpecFixtures.uniquePuzzle())
        assertEquals(Pack.EASY, grade.pack)
        assertTrue(grade.stepCount > 0)
    }
}
