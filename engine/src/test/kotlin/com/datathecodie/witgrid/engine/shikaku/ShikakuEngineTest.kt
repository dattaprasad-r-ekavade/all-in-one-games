package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuEngineTest {
    @Test
    fun codecAndStateRoundTripPreservePuzzleAndAssignments() {
        val puzzle = singleRectanglePuzzle()
        val encoded = ShikakuCodec.encode(puzzle)
        assertEquals(puzzle, ShikakuCodec.decode(encoded))

        val initial = ShikakuState.initial(puzzle)
        assertEquals(initial, ShikakuStateCodec.decode(ShikakuStateCodec.encode(initial)))
        val assigned = initial.withMove(Move.SetDigit(Cell(1), 1))
        assertEquals(assigned, ShikakuStateCodec.decode(ShikakuStateCodec.encode(assigned)))
        var complete = initial
        for (cell in 1 until puzzle.grid.cellCount) {
            complete = complete.withMove(Move.SetDigit(Cell(cell), 1))
        }
        assertTrue(ShikakuRules.isSolved(puzzle, complete))
    }

    @Test
    fun validatesRectangleGeometryAndReportsMistakes() {
        val puzzle = twoPartitionPuzzle()
        val solution = puzzle.solution.toMutableList()
        solution[1] = 2
        assertFalse(ShikakuRules.isValidSolution(puzzle, solution))

        val state = ShikakuState.initial(puzzle).withMove(Move.SetDigit(Cell(1), 2))
        assertEquals(listOf(Cell(1)), ShikakuRules.mistakes(puzzle, state))
        assertThrows(IllegalArgumentException::class.java) {
            state.withMove(Move.SetDigit(Cell(0), 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            state.withMove(Move.SetDigit(Cell(1), puzzle.rectangleCount + 1))
        }
    }

    @Test
    fun countsPartitionsIndependentlyAndStopsAtLimit() {
        val puzzle = twoPartitionPuzzle()
        assertTrue(ShikakuRules.isValidSolution(puzzle))
        assertEquals(2, ShikakuRules.countSolutions(puzzle))
        assertEquals(1, ShikakuRules.countSolutions(puzzle, limit = 1))
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuRules.countSolutions(puzzle, limit = 0)
        }
    }

    @Test
    fun stateCodecRejectsCorruptTruncatedWrongMagicAndOutOfRangeIds() {
        val puzzle = singleRectanglePuzzle()
        val encoded = ShikakuStateCodec.encode(ShikakuState.initial(puzzle))
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuStateCodec.decode(byteArrayOf(1, 2, 3))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuStateCodec.decode(ByteArray(0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuStateCodec.decode(encoded.copyOf(encoded.size / 2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuStateCodec.decode(VersionedStateCodec.encode(0x00000000) { output ->
                output.writeUTF(ShikakuCodec.encode(puzzle))
                output.writeInt(puzzle.grid.cellCount)
                repeat(puzzle.grid.cellCount) { output.writeByte(0) }
            })
        }
        val outOfRange = VersionedStateCodec.encode(0x5753484B) { output ->
            output.writeUTF(ShikakuCodec.encode(puzzle))
            output.writeInt(puzzle.grid.cellCount)
            repeat(puzzle.grid.cellCount) { index ->
                val id = when (index) {
                    0 -> 1
                    1 -> puzzle.rectangleCount + 1
                    else -> 0
                }
                output.writeByte(id)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            ShikakuStateCodec.decode(outOfRange)
        }
    }

    @Test
    fun mapsTheFourPacksToTheirSpecifiedBoardSizes() {
        assertEquals(7, ShikakuPackBands.sizeForPack(Pack.EASY))
        assertEquals(10, ShikakuPackBands.sizeForPack(Pack.MEDIUM))
        assertEquals(12, ShikakuPackBands.sizeForPack(Pack.HARD))
        assertEquals(15, ShikakuPackBands.sizeForPack(Pack.EXPERT))
        assertEquals(Pack.EASY, ShikakuPackBands.packForSize(7))
        assertEquals(Pack.MEDIUM, ShikakuPackBands.packForSize(10))
        assertEquals(Pack.HARD, ShikakuPackBands.packForSize(12))
        assertEquals(Pack.EXPERT, ShikakuPackBands.packForSize(15))
        assertThrows(IllegalArgumentException::class.java) { ShikakuPackBands.packForSize(8) }
    }

    private fun twoPartitionPuzzle(): ShikakuPuzzle {
        val clues = MutableList<Int?>(49) { 1 }
        clues[0] = 2
        clues[8] = 2 // (1,1), diagonally opposite (0,0); the 2x2 has two domino tilings.
        clues[1] = null
        clues[7] = null
        val clueIds = clues.indices.filter { clues[it] != null }
            .mapIndexed { index, cell -> cell to (index + 1) }
            .toMap()
        val ids = MutableList(49) { cell -> clueIds[cell] ?: 0 }
        ids[0] = 1
        ids[1] = 1
        ids[7] = 7
        ids[8] = 7
        return ShikakuPuzzle(
            id = "two-partitions",
            size = 7,
            clues = clues,
            solution = ids,
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:1",
        )
    }

    private fun singleRectanglePuzzle(): ShikakuPuzzle = ShikakuPuzzle(
        id = "one-rectangle",
        size = 7,
        clues = List(49) { if (it == 0) 49 else null },
        solution = List(49) { 1 },
        pack = Pack.EASY,
        storedGrade = "single-fitting-rectangle:1",
    )
}
