package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperGenerator
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperPuzzle
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperSolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

class MinesweeperBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGamesIncludesMinesweeperInProduction() {
        val games = registeredBankGames()
        assertTrue(games.any { it.id == "minesweeper" })

        val validator = defaultFamilyBValidators.single { it.id == "minesweeper" }
        for (pack in Pack.entries) {
            val puzzle = MinesweeperEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val line = MinesweeperEngine.encodePuzzle(puzzle)
            val entry = PlayEngineBankGame(validator).validateLine(line, pack)
            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(MinesweeperGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun validatorRejectsUnsolvableNonCanonicalWrongPackAndWrongDifficultyLines() {
        val validLine = registeredBankGames().single { it.id == "minesweeper" }.generateLine(42L, Pack.EASY)
        val validParts = PlayBankLine.decode(validLine)
        val nonCanonicalLine = validParts.copy(payload = validParts.payload.replace(",", ",0")).encode()
        val wrongDifficultyLine = validParts.copy(difficulty = "d2").encode()
        val invalidPayloadLine = validParts.copy(payload = "not-a-seed,0").encode()
        val unsolvableLine = findUnsolvableExpertLine()

        val cases = listOf(
            "minesweeper-expert.txt.gz" to unsolvableLine,
            "minesweeper-easy.txt.gz" to invalidPayloadLine,
            "minesweeper-easy.txt.gz" to nonCanonicalLine,
            "minesweeper-easy.txt.gz" to wrongDifficultyLine,
            "minesweeper-medium.txt.gz" to validLine,
        )

        cases.forEachIndexed { index, (fileName, line) ->
            val directory = temporaryDirectory.resolve("bad-$index")
            Files.createDirectories(directory)
            writeGzip(directory.resolve(fileName), listOf(line))

            val failure = assertThrows(BankValidationException::class.java) {
                BankgenService(registeredBankGames(), directory).validateAll()
            }
            assertTrue(failure.message.orEmpty().contains(fileName))
        }
    }

    @Test
    fun commandLineGeneratesAndValidatesASmallMinesweeperPack() {
        val bankDirectory = temporaryDirectory.resolve("cli-minesweeper")
        val service = BankgenService(registeredBankGames(), bankDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "minesweeper", "--pack", "easy", "--count", "3", "--seed", "71")),
        )
        assertEquals(0, cli.run(arrayOf("validate", "--all")))
        assertTrue(output.toString().contains("Validated 3 puzzles in 1 files"))
    }

    private fun findUnsolvableExpertLine(): String {
        val rng = SplitMix64(1)
        repeat(200) {
            val candidate = MinesweeperPuzzle(
                bankId = "MI-EXPERT-unsolvable-$it",
                pack = Pack.EXPERT,
                difficulty = MinesweeperGenerator.configFor(Pack.EXPERT).difficulty,
                seed = rng.nextLong(),
                opening = Cell(0),
            )
            if (!MinesweeperSolver.isSolvable(candidate)) {
                return MinesweeperEngine.encodePuzzle(candidate)
            }
        }
        throw AssertionError("Expected at least one unsolvable Expert layout")
    }

    private fun writeGzip(path: Path, lines: List<String>) {
        GZIPOutputStream(Files.newOutputStream(path)).bufferedWriter(Charsets.UTF_8).use { writer ->
            lines.forEach { line ->
                writer.write(line)
                writer.write('\n'.code)
            }
        }
    }
}
