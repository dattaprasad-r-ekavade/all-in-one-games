package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class MazePaintBankValidatorTest {
    private val game = registeredBankGames().single { it.id == "mazepaint" }

    @Test
    fun acceptsGeneratedLevelsInEveryPack() {
        for (pack in Pack.entries) {
            val entry = game.validateLine(game.generateLine(200L + pack.ordinal, pack), pack)
            assertEquals(pack, entry.pack)
            assertEquals(MazePaintGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun rejectsWrongPackWrongDifficultyAndUnpaintableLines() {
        val line = game.generateLine(42L, Pack.EASY)
        val parts = PlayBankLine.decode(line)
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(line, Pack.MEDIUM) }
        assertThrows(IllegalArgumentException::class.java) {
            game.validateLine(parts.copy(difficulty = "d2").encode(), Pack.EASY)
        }
        // An open board: the ball only rolls along the border, so the middle stays unpainted.
        val fields = parts.payload.split(';')
        assertThrows(IllegalArgumentException::class.java) {
            game.validateLine(parts.copy(payload = listOf(fields[0], "0", "").joinToString(";")).encode(), Pack.EASY)
        }
    }
}
