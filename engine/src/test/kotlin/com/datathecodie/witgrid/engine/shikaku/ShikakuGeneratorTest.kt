package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuGeneratorTest {
    @Test
    fun sameSeedGeneratesTheSameValidUniqueTechniqueSolvedPuzzleForEveryPack() {
        Pack.values().forEach { pack ->
            val puzzle = ShikakuGenerator.generate(SplitMix64(1), pack)
            val repeated = ShikakuGenerator.generate(SplitMix64(1), pack)

            assertEquals(puzzle, repeated, "$pack generation must be deterministic")
            assertEquals(ShikakuPackBands.sizeForPack(pack), puzzle.size)
            assertEquals(pack, puzzle.pack)
            assertTrue(ShikakuRules.isValidSolution(puzzle))
            assertEquals(1, ShikakuRules.countSolutions(puzzle, limit = 2))

            val grade = ShikakuTechniqueSolver.grade(puzzle)
            assertEquals(ShikakuGradeCodec.encode(grade), puzzle.storedGrade)
            assertEquals("single-fitting-rectangle", grade.hardestTechnique?.id)
            assertTrue(grade.stepCount > 1, "$pack should need multiple hint steps")
            assertEquals(
                puzzle.clues.count { area -> area != null && area > 1 },
                grade.stepCount,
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
