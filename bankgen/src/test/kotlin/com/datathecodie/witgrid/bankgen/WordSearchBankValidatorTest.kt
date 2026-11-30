package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.words.WordLists
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchGenerator
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class WordSearchBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGameGeneratesDeterministicThemedPuzzlesForEveryPack() {
        val game = registeredBankGames().single { it.id == "wordsearch" }
        val themes = loadWordLists().themes.values.map { it.toSet() }

        for (pack in Pack.entries) {
            val seed = 200L + pack.ordinal
            val line = game.generateLine(seed, pack)
            assertEquals(line, game.generateLine(seed, pack))
            val puzzle = WordSearchEngine.decodePuzzle(line)
            val entry = game.validateLine(line, pack)
            val config = WordSearchGenerator.configFor(pack)

            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(config.difficulty, entry.grade)
            assertEquals(config.gridSize, puzzle.width)
            assertEquals(config.gridSize, puzzle.height)
            assertEquals(config.wordCount, puzzle.words.size)
            assertEquals(config.allowedDirections, puzzle.allowedDirections)
            val words = puzzle.words.map { it.lowercase() }
            assertTrue(themes.any { it.containsAll(words) })
        }
    }

    @Test
    fun validatorRejectsAValidityOnlyWordEvenWhenItsGridCanBeWon() {
        val lists = loadWordLists()
        assertTrue(lists.isValid("aalii"))
        assertFalse("aalii" in lists.playableByLength.getValue(5))
        val game = registeredBankGames().single { it.id == "wordsearch" }
        val puzzle = easyPuzzle("AALII")
        var state = WordSearchEngine.initialState(puzzle)
        repeat(puzzle.words.size) {
            val selection = checkNotNull(WordSearchEngine.hintAction(puzzle, state))
            state = WordSearchEngine.applyAction(state, selection)
        }
        assertTrue(WordSearchEngine.isWon(puzzle, state))

        val playableLine = WordSearchEngine.encodePuzzle(easyPuzzle("APPLE"))
        assertEquals(Pack.EASY, game.validateLine(playableLine, Pack.EASY).pack)
        val failure = assertThrows(IllegalArgumentException::class.java) {
            game.validateLine(WordSearchEngine.encodePuzzle(puzzle), Pack.EASY)
        }
        assertTrue(failure.message.orEmpty().contains("is not winnable"))
    }

    @Test
    fun validatorRejectsNonCanonicalWrongPackAndWrongDifficultyLines() {
        val game = registeredBankGames().single { it.id == "wordsearch" }
        val line = WordSearchEngine.encodePuzzle(easyPuzzle("APPLE"))
        val parts = PlayBankLine.decode(line)
        val nonCanonical = parts.copy(payload = parts.payload.replace("EAST,SOUTH", "SOUTH,EAST")).encode()
        val wrongDifficulty = parts.copy(difficulty = WordSearchGenerator.configFor(Pack.MEDIUM).difficulty).encode()

        assertThrows(IllegalArgumentException::class.java) { game.validateLine(nonCanonical, Pack.EASY) }
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(line, Pack.MEDIUM) }
        assertThrows(IllegalArgumentException::class.java) { game.validateLine(wrongDifficulty, Pack.EASY) }
    }

    @Test
    fun commandLineGeneratesAndValidatesASmallWordSearchPack() {
        val service = BankgenService(registeredBankGames(), temporaryDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "wordsearch", "--pack", "easy", "--count", "3", "--seed", "71")),
            errors.toString(),
        )
        assertEquals(0, cli.run(arrayOf("validate", "--all")), errors.toString())
        assertTrue(output.toString().contains("Validated 3 puzzles in 1 files"))
    }

    private fun easyPuzzle(firstWord: String): WordSearchPuzzle {
        val config = WordSearchGenerator.configFor(Pack.EASY)
        return WordSearchPuzzle(
            bankId = "WS-EASY-fixture",
            pack = Pack.EASY,
            difficulty = config.difficulty,
            rows = listOf("${firstWord}QQQ", "BEARQQQQ", "CATQQQQQ", "DOGQQQQQ", "FROGQQQQ") +
                List(3) { "QQQQQQQQ" },
            words = listOf(firstWord, "BEAR", "CAT", "DOG", "FROG"),
            allowedDirections = config.allowedDirections,
        )
    }

    private fun loadWordLists(): WordLists {
        val asset = defaultBankDirectory().resolveSibling("words").resolve("english.txt.gz")
        return WordLists.read(Files.newInputStream(asset))
    }
}
