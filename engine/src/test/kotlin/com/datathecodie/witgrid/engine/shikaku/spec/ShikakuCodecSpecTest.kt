package com.datathecodie.witgrid.engine.shikaku.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.shikaku.ShikakuCodec
import com.datathecodie.witgrid.engine.shikaku.ShikakuGenerator
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.engine.shikaku.ShikakuStateCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuCodecSpecTest {
    @Test
    fun handMadeBoardsRoundTripThroughTheBankCodec() {
        listOf(ShikakuSpecFixtures.uniquePuzzle(), ShikakuSpecFixtures.diagonalPuzzle()).forEach { puzzle ->
            val decoded = ShikakuCodec.decode(ShikakuCodec.encode(puzzle))
            assertEquals(puzzle, decoded)
            assertEquals(ShikakuCodec.encode(puzzle), ShikakuCodec.encode(decoded))
        }
    }

    @Test
    fun generatedBoardRoundTripsThroughTheBankCodec() {
        val puzzle = ShikakuGenerator.generate(SplitMix64(1), Pack.EASY)
        assertEquals(puzzle, ShikakuCodec.decode(ShikakuCodec.encode(puzzle)))
    }

    @Test
    fun encodingRejectsAStoredSolutionThatBreaksTheRules() {
        // Cell (0,6) moves to ID 2, which breaks the rectangle rules (see the rules spec).
        // A bank line must never store such a solution.
        val broken = ShikakuPuzzle(
            id = "SK-SPEC-BROKEN",
            size = ShikakuSpecFixtures.SIZE,
            clues = ShikakuSpecFixtures.uniqueClues,
            solution = ShikakuSpecFixtures.uniqueSolutionWith(mapOf(ShikakuSpecFixtures.index(0, 6) to 2)),
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:1",
        )
        assertThrows(IllegalArgumentException::class.java) { ShikakuCodec.encode(broken) }
    }

    @Test
    fun playerStatesRoundTripThroughTheStateCodec() {
        val puzzle = ShikakuSpecFixtures.uniquePuzzle()
        val initial = ShikakuState.initial(puzzle)
        assertEquals(initial, ShikakuStateCodec.decode(ShikakuStateCodec.encode(initial)))

        val assigned = initial.withMove(Move.SetDigit(Cell(ShikakuSpecFixtures.index(0, 1)), 1))
        assertEquals(assigned, ShikakuStateCodec.decode(ShikakuStateCodec.encode(assigned)))

        val solved = ShikakuSpecFixtures.completeState(puzzle, ShikakuSpecFixtures.uniqueSolution)
        assertTrue(solved == ShikakuStateCodec.decode(ShikakuStateCodec.encode(solved)))
    }
}
