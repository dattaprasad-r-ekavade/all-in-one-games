package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpiderBankValidatorTest {
    @Test
    fun registeredValidatorAcceptsGeneratedWinnableDealsInEveryPack() {
        assertTrue(registeredBankGames().any { it.id == "spider" })

        val validator = defaultFamilyBValidators.single { it.id == "spider" }
        val bankGame = PlayEngineBankGame(validator)
        for (pack in Pack.entries) {
            val puzzle = SpiderEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val line = SpiderEngine.encodePuzzle(puzzle)
            val entry = bankGame.validateLine(line, pack)

            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(SpiderGenerator.configFor(pack).difficulty, entry.grade)
        }
    }
}
