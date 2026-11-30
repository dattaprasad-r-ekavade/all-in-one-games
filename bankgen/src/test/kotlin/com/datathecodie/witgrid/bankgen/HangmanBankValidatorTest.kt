package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanGenerator
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.words.WordLists
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class HangmanBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGameGeneratesFromThePlayableAssetForEveryPack() {
        val game = registeredBankGames().single { it.id == "hangman" }
        val playableWords = loadWordLists().playableByLength.values.flatten()

        for (pack in Pack.entries) {
            val seed = 200L + pack.ordinal
            val expected = HangmanEngine.generate(SplitMix64(seed), pack, playableWords)
            val line = game.generateLine(seed, pack)
            val entry = game.validateLine(line, pack)

            assertEquals(HangmanEngine.encodePuzzle(expected), line)
            assertEquals(line, game.generateLine(seed, pack))
            assertEquals(expected.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(HangmanGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun validatorAcceptsARepeatedLetterWordAndRejectsValidityOnlyAndOutOfBandWords() {
        val wordLists = loadWordLists()
        val playable = wordLists.playableByLength.getValue(5)
        assertTrue("apple" in playable)
        assertTrue(wordLists.isValid("aalii"))
        assertFalse("aalii" in playable)

        val game = registeredBankGames().single { it.id == "hangman" }
        val validLine = puzzleLine("APPLE", Pack.MEDIUM)
        assertEquals(Pack.MEDIUM, game.validateLine(validLine, Pack.MEDIUM).pack)

        val validityOnlyLine = puzzleLine("AALII", Pack.MEDIUM)
        val outOfBandLine = puzzleLine("APPLE", Pack.EASY)
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(validityOnlyLine, Pack.MEDIUM) }
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(outOfBandLine, Pack.EASY) }
    }

    @Test
    fun validatorRejectsNonCanonicalWrongPackAndWrongDifficultyLines() {
        val game = registeredBankGames().single { it.id == "hangman" }
        val line = puzzleLine("APPLE", Pack.MEDIUM)
        val parts = PlayBankLine.decode(line)
        val nonCanonicalLine = line.replace("|5|", "|05|")
        val wrongDifficultyLine = parts.copy(difficulty = HangmanGenerator.configFor(Pack.EASY).difficulty).encode()

        assertThrows(IllegalArgumentException::class.java) { game.validateLine(nonCanonicalLine, Pack.MEDIUM) }
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(line, Pack.EASY) }
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(wrongDifficultyLine, Pack.MEDIUM) }
    }

    @Test
    fun commandLineGeneratesAndValidatesASmallHangmanPack() {
        val service = BankgenService(registeredBankGames(), temporaryDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "hangman", "--pack", "easy", "--count", "3", "--seed", "71")),
            errors.toString(),
        )
        assertEquals(0, cli.run(arrayOf("validate", "--all")), errors.toString())
        assertTrue(output.toString().contains("Validated 3 puzzles in 1 files"))
    }

    private fun puzzleLine(word: String, pack: Pack): String =
        HangmanEngine.encodePuzzle(HangmanPuzzle("HM-fixture", pack, HangmanGenerator.configFor(pack).difficulty, word))

    private fun loadWordLists(): WordLists {
        val asset = defaultBankDirectory().resolveSibling("words").resolve("english.txt.gz")
        return WordLists.read(Files.newInputStream(asset))
    }
}
