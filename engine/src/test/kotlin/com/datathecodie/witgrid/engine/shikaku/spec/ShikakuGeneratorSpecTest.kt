package com.datathecodie.witgrid.engine.shikaku.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.shikaku.ShikakuGenerator
import com.datathecodie.witgrid.engine.shikaku.ShikakuPackBands
import com.datathecodie.witgrid.engine.shikaku.ShikakuRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShikakuGeneratorSpecTest {
    @Test
    fun packsUseTheSpecBoardSizes() {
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

    @Test
    fun seedOneGivesOneUniqueTechniqueSolvedPuzzlePerPackAtSpecSize() {
        val expectedSizes = mapOf(
            Pack.EASY to 7,
            Pack.MEDIUM to 10,
            Pack.HARD to 12,
            Pack.EXPERT to 15,
        )
        expectedSizes.forEach { (pack, size) ->
            val puzzle = ShikakuGenerator.generate(SplitMix64(1), pack)
            assertEquals(size, puzzle.size, "$pack board size")
            assertEquals(pack, puzzle.pack)
            assertTrue(ShikakuRules.isValidSolution(puzzle), "$pack stored solution")
            assertEquals(1, ShikakuRules.countSolutions(puzzle, limit = 2), "$pack uniqueness")
            ShikakuSpecFixtures.solveWithTechniques(puzzle)
        }
    }

    @Test
    fun sameSeedGivesTheSamePuzzle() {
        val first = ShikakuGenerator.generate(SplitMix64(1), Pack.EASY)
        val second = ShikakuGenerator.generate(SplitMix64(1), Pack.EASY)
        assertEquals(first, second)
    }
}
