package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.yatzy.YatzyCodec
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine
import com.datathecodie.witgrid.engine.yatzy.YatzyPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class YatzyBankValidatorTest {
    private val game = registeredBankGames().single { it.id == "yatzy" }

    @Test
    fun acceptsGeneratedLevelsInEveryPack() {
        for (pack in Pack.entries) {
            val puzzle = YatzyEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val entry = game.validateLine(YatzyEngine.encodePuzzle(puzzle), pack)
            assertEquals(puzzle.bankId, entry.id)
            assertEquals("d${pack.ordinal + 1}", entry.grade)
        }
    }

    @Test
    fun rejectsNonCanonicalWrongPackWrongDifficultyAndUnprovenLines() {
        val line = game.generateLine(42L, Pack.EASY)
        val parts = PlayBankLine.decode(line)
        val unproven = (1L..5_000L).map { seed ->
            YatzyPuzzle("YA-unproven", Pack.EXPERT, "d4", seed, YatzyCodec.targetFor(Pack.EXPERT))
        }.first { !YatzyEngine.isWinnable(it) }

        assertThrows(IllegalArgumentException::class.java) {
            game.validateLine(parts.copy(payload = "+${parts.payload}").encode(), Pack.EASY)
        }
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(line, Pack.MEDIUM) }
        assertThrows(IllegalArgumentException::class.java) {
            game.validateLine(parts.copy(difficulty = "d2").encode(), Pack.EASY)
        }
        assertThrows(IllegalArgumentException::class.java) {
            game.validateLine(YatzyEngine.encodePuzzle(unproven), Pack.EXPERT)
        }
    }
}
