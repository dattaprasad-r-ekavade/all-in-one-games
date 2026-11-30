package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SlidingBankValidatorTest {
    @Test
    fun registeredBankGameGeneratesAndValidatesEveryPack() {
        val game = registeredBankGames().single { it.id == "sliding" }
        for (pack in Pack.entries) {
            val line = game.generateLine(seed = 1L, pack = pack)
            val puzzle = SlidingEngine.decodePuzzle(line)
            val entry = game.validateLine(line, pack)

            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(SlidingGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun validatorRejectsAlreadyWonUnsolvableNonCanonicalWrongPackAndWrongDifficultyLines() {
        val game = registeredBankGames().single { it.id == "sliding" }
        val validLine = PlayBankLine.decode("SL-EASY-fixture|3|1,2,3,4,5,6,7,0,8|EASY|d1")
        val cases = listOf(
            validLine.copy(payload = "1,2,3,4,5,6,7,8,0") to Pack.EASY,
            validLine.copy(payload = "1,2,3,4,5,6,8,7,0") to Pack.EASY,
            validLine.copy(payload = "01,2,3,4,5,6,7,0,8") to Pack.EASY,
            validLine to Pack.MEDIUM,
            validLine.copy(difficulty = SlidingGenerator.configFor(Pack.MEDIUM).difficulty) to Pack.EASY,
        )

        for ((line, expectedPack) in cases) {
            assertThrows(
                IllegalArgumentException::class.java,
                { game.validateLine(line.encode(), expectedPack) },
                "${line.encode()} in $expectedPack",
            )
        }
    }

    @Test
    fun hintBudgetProvesAWinOnlyAfterTheFinalSlide() {
        val puzzle = SlidingEngine.decodePuzzle("SL-EASY-two-slides|3|1,2,3,4,5,6,0,7,8|EASY|d1")

        assertFalse(slidingHintsReachWin(puzzle, maxHintMoves = 1))
        assertTrue(slidingHintsReachWin(puzzle, maxHintMoves = 2))
    }
}
