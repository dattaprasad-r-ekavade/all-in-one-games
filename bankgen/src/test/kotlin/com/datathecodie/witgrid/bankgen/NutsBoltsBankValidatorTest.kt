package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsGenerator
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsSolver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

class NutsBoltsBankValidatorTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun registeredBankGamesIncludesNutsBoltsInProduction() {
        val games = registeredBankGames()
        assertTrue(games.any { it.id == "nutsbolts" })

        val validator = defaultFamilyBValidators.single { it.id == "nutsbolts" }
        for (pack in Pack.entries) {
            val puzzle = NutsBoltsEngine.generate(SplitMix64(200L + pack.ordinal), pack)
            val line = NutsBoltsEngine.encodePuzzle(puzzle)
            val entry = PlayEngineBankGame(validator).validateLine(line, pack)
            assertEquals(puzzle.bankId, entry.id)
            assertEquals(pack, entry.pack)
            assertEquals(NutsBoltsGenerator.configFor(pack).difficulty, entry.grade)
        }
    }

    @Test
    fun validatorRejectsAlreadyWonUnwinnableNonCanonicalWrongPackAndWrongDifficultyLines() {
        val validLine = registeredBankGames().single { it.id == "nutsbolts" }.generateLine(42L, Pack.EASY)
        val validParts = PlayBankLine.decode(validLine)
        val nonCanonicalLine = validParts.copy(payload = validParts.payload.replace('.', 'x')).encode()
        val wrongDifficultyLine = validParts.copy(difficulty = "d2").encode()
        val alreadyWonLine = PlayBankLine(
            id = "NB-EASY-won",
            size = 4,
            payload = "1111/2222/3333/....",
            pack = Pack.EASY,
            difficulty = "d1",
        ).encode()
        val unwinnableLine = PlayBankLine(
            id = "NB-EASY-unwinnable",
            size = 4,
            payload = "1245/2351/453./4522",
            pack = Pack.EASY,
            difficulty = "d1",
        ).encode()

        val cases = listOf(
            "nutsbolts-easy.txt.gz" to alreadyWonLine,
            "nutsbolts-easy.txt.gz" to unwinnableLine,
            "nutsbolts-easy.txt.gz" to nonCanonicalLine,
            "nutsbolts-easy.txt.gz" to wrongDifficultyLine,
            "nutsbolts-medium.txt.gz" to validLine,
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
    fun validatorTreatsSolverLimitAsNotProven() {
        val puzzle = NutsBoltsEngine.generate(SplitMix64(1L), Pack.EXPERT)
        assertFalse(
            NutsBoltsSolver.isWinnable(
                bolts = puzzle.initialBolts,
                capacity = NutsBoltsRules.capacityFor(puzzle.pack),
                maxShortestExploredStates = 1,
                maxGreedyExploredStates = 1,
            ),
        )
    }

    @Test
    fun commandLineGeneratesAndValidatesASmallNutsBoltsPack() {
        val bankDirectory = temporaryDirectory.resolve("cli-nutsbolts")
        val service = BankgenService(registeredBankGames(), bankDirectory)
        val output = StringBuilder()
        val errors = StringBuilder()
        val cli = BankgenCommandLine(service, output, errors)

        assertEquals(
            0,
            cli.run(arrayOf("generate", "--game", "nutsbolts", "--pack", "easy", "--count", "3", "--seed", "71")),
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
