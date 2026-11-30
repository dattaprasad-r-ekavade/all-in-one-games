package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeCodec
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

class NumberMergeBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGamesIncludesNumberMergeInProduction() {
        val games = registeredBankGames()
        assertTrue(games.any { it.id == "numbermerge" })

        val validator = defaultFamilyBValidators.single { it.id == "numbermerge" }
        for (pack in Pack.entries) {
            val puzzle = NumberMergeEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val line = NumberMergeEngine.encodePuzzle(puzzle)
            val entry = PlayEngineBankGame(validator).validateLine(line, pack)
            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals("d${pack.ordinal + 1}", entry.grade)
            assertEquals(NumberMergeCodec.boardSize(pack), PlayBankLine.decode(line).size)
        }
    }

    @Test
    fun validatorRejectsAlreadyWonNonCanonicalWrongPackAndWrongDifficultyLines() {
        val validLine = registeredBankGames().single { it.id == "numbermerge" }.generateLine(42L, Pack.EASY)
        val validParts = PlayBankLine.decode(validLine)
        val seed = validParts.payload.substringBefore(':')
        val paddedCells = List(validParts.size * validParts.size) { index -> if (index == 0) "02" else "0" }
        val nonCanonicalLine = validParts.copy(payload = "$seed:${paddedCells.joinToString(",")}").encode()
        val wrongDifficultyLine = validParts.copy(difficulty = "d2").encode()
        val wonCells = List(25) { index -> if (index == 0) 256 else 0 }
        val alreadyWonLine = PlayBankLine(
            id = "NM-EASY-won",
            size = 5,
            payload = "1:${wonCells.joinToString(",")}",
            pack = Pack.EASY,
            difficulty = "d1",
        ).encode()

        val cases = listOf(
            "numbermerge-easy.txt.gz" to alreadyWonLine,
            "numbermerge-easy.txt.gz" to nonCanonicalLine,
            "numbermerge-easy.txt.gz" to wrongDifficultyLine,
            "numbermerge-medium.txt.gz" to validLine,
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
    fun commandLineGeneratesAndValidatesASmallNumberMergePack() {
        val bankDirectory = temporaryDirectory.resolve("cli-numbermerge")
        val service = BankgenService(registeredBankGames(), bankDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "numbermerge", "--pack", "easy", "--count", "3", "--seed", "71")),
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
