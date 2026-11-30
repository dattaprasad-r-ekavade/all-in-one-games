package com.datathecodie.witgrid.engine.nutsbolts.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsCodec
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsGenerator
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsSolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plan 17.3 packs: 4, 6, 8, 10 bolts; capacity 4 on Easy and Medium, 5 on Hard and Expert.
 */
class NutsBoltsPackSpecTest {
    @Test
    fun boltCountPerPackMatchesPlan() {
        assertEquals(4, NutsBoltsCodec.expectedBoltCount(Pack.EASY))
        assertEquals(6, NutsBoltsCodec.expectedBoltCount(Pack.MEDIUM))
        assertEquals(8, NutsBoltsCodec.expectedBoltCount(Pack.HARD))
        assertEquals(10, NutsBoltsCodec.expectedBoltCount(Pack.EXPERT))
    }

    @Test
    fun capacityPerPackMatchesPlan() {
        assertEquals(4, NutsBoltsRules.capacityFor(Pack.EASY))
        assertEquals(4, NutsBoltsRules.capacityFor(Pack.MEDIUM))
        assertEquals(5, NutsBoltsRules.capacityFor(Pack.HARD))
        assertEquals(5, NutsBoltsRules.capacityFor(Pack.EXPERT))
    }

    @Test
    fun generatedPuzzlesHaveThePlanBoltCountAndFitCapacity() {
        // Seed 1 matches the seed in the Done-when line. Each generated deal must have the
        // pack's bolt count, and no bolt may hold more nuts than the pack's capacity.
        val expectations = listOf(
            Pack.EASY to 4,
            Pack.MEDIUM to 6,
            Pack.HARD to 8,
            Pack.EXPERT to 10,
        )
        for ((pack, boltCount) in expectations) {
            val capacity = if (pack == Pack.HARD || pack == Pack.EXPERT) 5 else 4
            val puzzle = NutsBoltsGenerator.generate(SplitMix64(1L), pack)
            assertEquals(pack, puzzle.pack)
            assertEquals(boltCount, puzzle.initialBolts.size)
            assertTrue(puzzle.initialBolts.all { it.size <= capacity })
        }
    }

    @Test
    fun shortestSolutionLengthsDoNotOverlapAndTenDealsStayInTheirBand() {
        val bands = Pack.entries.map(NutsBoltsGenerator::solutionLengths)
        for (index in 0 until bands.lastIndex) {
            assertTrue(bands[index].last < bands[index + 1].first)
        }
        for (pack in Pack.entries) {
            val rng = SplitMix64(1L)
            repeat(10) {
                val puzzle = NutsBoltsGenerator.generate(rng, pack)
                val shortest = NutsBoltsSolver.solve(puzzle.initialBolts, NutsBoltsRules.capacityFor(pack))
                assertTrue(shortest!!.size in NutsBoltsGenerator.solutionLengths(pack))
            }
        }
    }
}
