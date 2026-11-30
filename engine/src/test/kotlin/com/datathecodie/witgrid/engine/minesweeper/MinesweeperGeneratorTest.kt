package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperGeneratorTest {
    private val engine = MinesweeperEngine

    @Test
    fun packConfigsMatchPlanDimensionsMinesAndDifficulty() {
        val easy = MinesweeperGenerator.configFor(Pack.EASY)
        assertEquals(8, easy.rows)
        assertEquals(8, easy.columns)
        assertEquals(10, easy.mineCount)
        assertEquals("d1", easy.difficulty)
        assertEquals(DeductionTier.SUBSET, easy.maxTier)

        val medium = MinesweeperGenerator.configFor(Pack.MEDIUM)
        assertEquals(12, medium.rows)
        assertEquals(12, medium.columns)
        assertEquals(25, medium.mineCount)
        assertEquals("d2", medium.difficulty)

        val hard = MinesweeperGenerator.configFor(Pack.HARD)
        assertEquals(16, hard.rows)
        assertEquals(16, hard.columns)
        assertEquals(45, hard.mineCount)
        assertEquals("d3", hard.difficulty)

        val expert = MinesweeperGenerator.configFor(Pack.EXPERT)
        assertEquals(16, expert.rows)
        assertEquals(24, expert.columns)
        assertEquals(80, expert.mineCount)
        assertEquals("d4", expert.difficulty)

        for (pack in Pack.entries) {
            val config = MinesweeperGenerator.configFor(pack)
            val rulesBoard = MinesweeperRules.boardFor(pack)
            assertEquals(rulesBoard.rows, config.rows)
            assertEquals(rulesBoard.columns, config.columns)
            assertEquals(MinesweeperRules.mineCountFor(pack), config.mineCount)
        }
    }

    @Test
    fun sameSeedGivesSameTenLevelsInEachPack() {
        for (pack in Pack.entries) {
            val first = tenLevels(pack)
            val second = tenLevels(pack)
            assertEquals(10, first.size)
            assertEquals(first, second)
            assertEquals(
                first.map { engine.encodePuzzle(it) },
                second.map { engine.encodePuzzle(it) },
            )
        }
    }

    @Test
    fun seedOneGivesTenWinnableLevelsInEachPack() {
        val idPattern = Regex("^MI-[A-Z]+-[0-9a-f]{16}$")
        for (pack in Pack.entries) {
            val config = MinesweeperGenerator.configFor(pack)
            val puzzles = tenLevels(pack)
            assertEquals(10, puzzles.size)
            assertEquals(10, puzzles.map { it.bankId }.toSet().size)

            for (puzzle in puzzles) {
                assertTrue(idPattern.matches(puzzle.bankId), "Unexpected bankId format: ${puzzle.bankId}")
                assertEquals(pack, puzzle.pack)
                assertEquals(config.difficulty, puzzle.difficulty)
                assertEquals(MinesweeperBoard(config.rows, config.columns), puzzle.board)
                assertEquals(config.mineCount, puzzle.mineCount)

                val row = puzzle.board.row(puzzle.opening)
                val col = puzzle.board.column(puzzle.opening)
                assertTrue(row in 1 until (config.rows - 1))
                assertTrue(col in 1 until (config.columns - 1))

                val start = engine.initialState(puzzle)
                assertFalse(engine.isWon(puzzle, start), "$pack level ${puzzle.bankId} started won")
                assertFalse(engine.isLost(puzzle, start), "$pack level ${puzzle.bankId} started lost")
                val hiddenSafe = start.mines.indices.count { !start.mines[it] && !start.revealed[it] }
                assertTrue(
                    hiddenSafe >= config.minInitialHiddenSafe,
                    "$pack level ${puzzle.bankId} had only $hiddenSafe hidden safe cells",
                )

                val solved = requireNotNull(MinesweeperSolver.solveDetailed(puzzle, config.maxTier)) {
                    "$pack level ${puzzle.bankId} could not solve within ${config.maxTier}"
                }
                val hardest = requireNotNull(solved.hardestTier)
                assertTrue(hardest.ordinal >= config.minHardestTier.ordinal)
                assertTrue(MinesweeperSolver.isSolvable(puzzle))
                assertEquals(puzzle, engine.decodePuzzle(engine.encodePuzzle(puzzle)))
            }
        }
    }

    @Test
    fun hintsOnlyTestReachesAWinForAllTenLevelsInEachPack() {
        for (pack in Pack.entries) {
            val puzzles = tenLevels(pack)
            for ((index, puzzle) in puzzles.withIndex()) {
                var state = engine.initialState(puzzle)
                val safeCount = puzzle.cellCount - puzzle.mineCount
                var moves = 0
                while (!engine.isWon(puzzle, state)) {
                    assertTrue(moves < safeCount, "$pack level $index exceeded safe cell count $safeCount")
                    val hint = engine.hintAction(puzzle, state)
                    assertNotNull(hint, "$pack level $index returned null hint after $moves moves")
                    assertTrue(hint is MinesweeperAction.Reveal, "Expected Reveal hint without wrong flags")
                    val reveal = hint as MinesweeperAction.Reveal
                    assertFalse(state.mines[reveal.cell.index], "$pack level $index hint pointed at a mine")
                    state = engine.applyAction(state, hint)
                    assertFalse(engine.isLost(puzzle, state), "$pack level $index lost on hint")
                    moves++
                }
                assertTrue(engine.isWon(puzzle, state))
                assertNull(engine.hintAction(puzzle, state))
            }
        }
    }

    @Test
    fun generatorFailureNamesPackAndAttemptCount() {
        for (pack in Pack.entries) {
            val error = assertThrows(IllegalStateException::class.java) {
                MinesweeperGenerator.generate(SplitMix64(1), pack, maxAttempts = 0)
            }
            val message = requireNotNull(error.message)
            assertTrue(message.contains(pack.name), "Expected pack name in error: $message")
            assertTrue(message.contains("after 0 attempts"), "Expected attempt count in error: $message")
        }
    }

    private fun tenLevels(pack: Pack): List<MinesweeperPuzzle> {
        val rng = SplitMix64(1)
        return List(10) { engine.generate(rng, pack) }
    }
}
