package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeCellBankValidatorTest {
    @Test
    fun registeredValidatorChecksGeneratedWinningDealsAndPackDifficulty() {
        assertTrue(registeredBankGames().any { it.id == "freecell" })
        val validator = defaultFamilyBValidators.single { it.id == "freecell" }

        for (pack in Pack.entries) {
            val puzzle = FreeCellEngine.generate(SplitMix64(810L + pack.ordinal), pack)
            val entry = PlayEngineBankGame(validator).validateLine(
                FreeCellEngine.encodePuzzle(puzzle),
                pack,
            )

            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals("d${pack.ordinal + 1}", entry.grade)
        }
    }
}
