package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeGenerator
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

class BlockEscapeBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGamesIncludesBlockEscapeInProduction() {
        val games = registeredBankGames()
        assertTrue(games.any { it.id == "blockescape" })

        val validator = defaultFamilyBValidators.single { it.id == "blockescape" }
        for (pack in Pack.entries) {
            val puzzle = BlockEscapeEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val line = BlockEscapeEngine.encodePuzzle(puzzle)
            val entry = PlayEngineBankGame(validator).validateLine(line, pack)
            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(BlockEscapeGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun validatorRejectsStuckNonCanonicalWrongPackAndWrongDifficultyLines() {
        val validLine = registeredBankGames().single { it.id == "blockescape" }.generateLine(42L, Pack.EASY)
        val validParts = PlayBankLine.decode(validLine)
        val nonCanonicalLine = validParts.copy(
            payload = validParts.payload.replace("HORIZONTAL", "horizontal"),
        ).encode()
        val wrongDifficultyLine = validParts.copy(difficulty = "d2").encode()
        val stuckLine = BlockEscapeEngine.encodePuzzle(
            BlockEscapePuzzle(
                bankId = "BE-EASY-stuck",
                pack = Pack.EASY,
                difficulty = "d1",
                boardSize = 6,
                blocks = listOf(
                    BlockEscapeBlock(0, 2, 0, 2, BlockOrientation.HORIZONTAL, isKey = true),
                    BlockEscapeBlock(1, 1, 2, 2, BlockOrientation.VERTICAL),
                    BlockEscapeBlock(2, 0, 0, 2, BlockOrientation.HORIZONTAL),
                    BlockEscapeBlock(3, 0, 2, 2, BlockOrientation.HORIZONTAL),
                    BlockEscapeBlock(4, 0, 4, 2, BlockOrientation.HORIZONTAL),
                    BlockEscapeBlock(5, 4, 2, 2, BlockOrientation.VERTICAL),
                ),
            ),
        )

        val cases = listOf(
            "blockescape-easy.txt.gz" to stuckLine,
            "blockescape-easy.txt.gz" to nonCanonicalLine,
            "blockescape-easy.txt.gz" to wrongDifficultyLine,
            "blockescape-medium.txt.gz" to validLine,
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
    fun commandLineGeneratesAndValidatesASmallBlockEscapePack() {
        val bankDirectory = temporaryDirectory.resolve("cli-blockescape")
        val service = BankgenService(registeredBankGames(), bankDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "blockescape", "--pack", "easy", "--count", "3", "--seed", "71")),
        )
        assertEquals(0, cli.run(arrayOf("validate", "--all")))
        assertTrue(output.toString().contains("Validated 3 puzzles in 1 files"))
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
