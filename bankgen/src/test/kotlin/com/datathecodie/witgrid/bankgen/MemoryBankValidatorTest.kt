package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.memory.MemoryGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

class MemoryBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGamesIncludesMemoryInProduction() {
        val games = registeredBankGames()
        assertTrue(games.any { it.id == "memory" })

        val validator = defaultFamilyBValidators.single { it.id == "memory" }
        for (pack in Pack.entries) {
            val puzzle = MemoryEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val line = MemoryEngine.encodePuzzle(puzzle)
            val entry = PlayEngineBankGame(validator).validateLine(line, pack)
            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(MemoryGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun validatorRejectsUnwinnableNonCanonicalWrongPackAndWrongDifficultyLines() {
        val validLine = registeredBankGames().single { it.id == "memory" }.generateLine(42L, Pack.EASY)
        val validParts = PlayBankLine.decode(validLine)
        val payloadFields = validParts.payload.split(',')
        val nonCanonicalLine = validParts.copy(
            payload = "${payloadFields[0]},${payloadFields[1]},0${payloadFields[2]},${payloadFields[3]}",
        ).encode()
        val wrongDifficultyLine = validParts.copy(difficulty = "d2").encode()
        val unwinnableLine = PlayBankLine(
            id = "ME-EASY-tight",
            size = 16,
            payload = "4,4,0,1",
            pack = Pack.EASY,
            difficulty = "d1",
        ).encode()

        val cases = listOf(
            "memory-easy.txt.gz" to unwinnableLine,
            "memory-easy.txt.gz" to nonCanonicalLine,
            "memory-easy.txt.gz" to wrongDifficultyLine,
            "memory-medium.txt.gz" to validLine,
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
    fun commandLineGeneratesAndValidatesASmallMemoryPack() {
        val bankDirectory = temporaryDirectory.resolve("cli-memory")
        val service = BankgenService(registeredBankGames(), bankDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "memory", "--pack", "easy", "--count", "3", "--seed", "71")),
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
