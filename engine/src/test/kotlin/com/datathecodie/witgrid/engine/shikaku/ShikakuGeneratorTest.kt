package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuGeneratorTest {
    @Test
    fun seedOneGeneratesTenDistinctValidUniqueTechniqueSolvedPuzzlesPerPack() {
        Pack.values().forEach { pack ->
            val rng = SplitMix64(1)
            val puzzles = List(10) { ShikakuGenerator.generate(rng, pack) }

            assertEquals(
                puzzles.first(),
                ShikakuGenerator.generate(SplitMix64(1), pack),
                "$pack generation must be deterministic",
            )
            assertEquals(10, puzzles.map { it.clues }.toSet().size, "$pack puzzles must be distinct")
            puzzles.forEach { puzzle ->
                assertEquals(ShikakuPackBands.sizeForPack(pack), puzzle.size)
                assertEquals(pack, puzzle.pack)
                assertTrue(ShikakuRules.isValidSolution(puzzle))
                assertEquals(1, ShikakuRules.countSolutions(puzzle, limit = 2))

                val grade = ShikakuTechniqueSolver.grade(puzzle)
                assertEquals(ShikakuGradeCodec.encode(grade), puzzle.storedGrade)
                assertTrue(grade.stepCount > 1, "$pack should need multiple hint steps")
                val minimumRank = when (pack) {
                    Pack.EASY -> 0
                    Pack.MEDIUM -> 1
                    Pack.HARD, Pack.EXPERT -> 2
                }
                assertTrue(
                    (grade.hardestTechnique?.difficultyRank ?: 0) >= minimumRank,
                    "$pack should use its minimum technique difficulty",
                )

                var state = ShikakuState.initial(puzzle)
                while (!ShikakuRules.isSolved(puzzle, state)) {
                    val step = requireNotNull(ShikakuTechniqueSolver.nextStep(puzzle, state)) {
                        "$pack generated puzzle must be solvable with supported techniques"
                    }
                    state = step.moves.fold(state, ShikakuState::withMove)
                }
            }
        }
    }
}
