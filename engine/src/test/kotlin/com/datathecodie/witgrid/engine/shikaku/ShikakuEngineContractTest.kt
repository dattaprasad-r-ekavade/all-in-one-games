package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuEngineContractTest {
    @Test
    fun delegatesTheSharedEngineContract() {
        val puzzle = oneRectanglePuzzle()
        val encodedPuzzle = ShikakuEngine.encodePuzzle(puzzle)

        assertEquals("shikaku", ShikakuEngine.id)
        assertEquals(puzzle, ShikakuEngine.decodePuzzle(encodedPuzzle))
        assertEquals(1, ShikakuEngine.countSolutions(puzzle))

        val initial = ShikakuEngine.initialState(puzzle)
        assertFalse(ShikakuEngine.isSolved(puzzle, initial))
        assertTrue(ShikakuEngine.mistakes(puzzle, initial).isEmpty())
        assertTrue(ShikakuEngine.nextStep(puzzle, initial) != null)
        assertEquals(Pack.EASY, ShikakuEngine.grade(puzzle).pack)

        val moved = ShikakuEngine.applyMove(initial, Move.SetDigit(Cell(1), 1))
        assertEquals(moved, ShikakuEngine.decodeState(ShikakuEngine.encodeState(moved)))
    }

    @Test
    fun generatesThroughTheSharedEngineContract() {
        val puzzle = ShikakuEngine.generate(SplitMix64(1), Pack.EASY)

        assertEquals(Pack.EASY, puzzle.pack)
        assertEquals(1, ShikakuEngine.countSolutions(puzzle))
        assertEquals(ShikakuGradeCodec.encode(ShikakuEngine.grade(puzzle)), puzzle.storedGrade)
    }

    private fun oneRectanglePuzzle(): ShikakuPuzzle = ShikakuPuzzle(
        id = "one-rectangle",
        size = 7,
        clues = List(49) { if (it == 0) 49 else null },
        solution = List(49) { 1 },
        pack = Pack.EASY,
        storedGrade = "single-fitting-rectangle:1",
    )
}
