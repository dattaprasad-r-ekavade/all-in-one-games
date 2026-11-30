package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.BankLine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.shikaku.ShikakuEngine
import com.datathecodie.witgrid.engine.shikaku.ShikakuGradeCodec
import com.datathecodie.witgrid.engine.shikaku.ShikakuPuzzle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

class ShikakuBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGamesIncludesShikakuInProduction() {
        val games = registeredBankGames()
        val shikaku = games.single { it.id == "shikaku" }

        for (pack in Pack.entries) {
            val puzzle = ShikakuEngine.generate(SplitMix64(1L), pack)
            val line = ShikakuEngine.encodePuzzle(puzzle)
            val entry = shikaku.validateLine(line, pack)
            assertEquals(puzzle.id, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(ShikakuGradeCodec.encode(ShikakuEngine.grade(puzzle)), entry.grade)
            assertEquals(puzzle.storedGrade, entry.grade)
        }
    }

    @Test
    fun validatorRejectsAmbiguousNonCanonicalWrongPackAndWrongGradeLines() {
        val validLine = registeredBankGames().single { it.id == "shikaku" }.generateLine(42L, Pack.EASY)
        val validParts = BankLine.decode(validLine)
        val nonCanonicalLine = validParts.copy(solution = "0${validParts.solution}").encode()
        val wrongGrade = if (validParts.grade == "none:0") "single-fitting-rectangle:1" else "none:0"
        val wrongGradeLine = validParts.copy(grade = wrongGrade).encode()
        val ambiguousLine = ShikakuEngine.encodePuzzle(ambiguousEasyPuzzle())

        val cases = listOf(
            "shikaku-easy.txt.gz" to ambiguousLine,
            "shikaku-easy.txt.gz" to nonCanonicalLine,
            "shikaku-easy.txt.gz" to wrongGradeLine,
            "shikaku-medium.txt.gz" to validLine,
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
    fun commandLineGeneratesAndValidatesASmallShikakuPack() {
        val bankDirectory = temporaryDirectory.resolve("cli-shikaku")
        val service = BankgenService(registeredBankGames(), bankDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "shikaku", "--pack", "easy", "--count", "3", "--seed", "71")),
        )
        assertEquals(0, cli.run(arrayOf("validate", "--all")))
        assertTrue(output.toString().contains("Validated 3 puzzles in 1 files"))
    }

    private fun ambiguousEasyPuzzle(): ShikakuPuzzle {
        val clues = MutableList<Int?>(49) { 1 }
        clues[0] = 2
        clues[8] = 2
        clues[1] = null
        clues[7] = null
        val clueIds = clues.indices
            .filter { clues[it] != null }
            .mapIndexed { index, cell -> cell to (index + 1) }
            .toMap()
        val solution = MutableList(49) { cell -> clueIds[cell] ?: 0 }
        solution[0] = 1
        solution[1] = 1
        solution[7] = 7
        solution[8] = 7
        return ShikakuPuzzle(
            id = "SH-EASY-ambiguous",
            size = 7,
            clues = clues,
            solution = solution,
            pack = Pack.EASY,
            storedGrade = "single-fitting-rectangle:1",
        )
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
