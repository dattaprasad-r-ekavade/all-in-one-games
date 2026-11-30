package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperSolverTest {
    private val engine = MinesweeperEngine

    @Test
    fun singleClueDeducesSafeAndMineCellsAndGlobalExhaustion() {
        val board = MinesweeperBoard(4, 4)
        val mines = BooleanArray(16) { index -> index == 6 || index == 15 }
        val revealed = BooleanArray(16) { index -> index in setOf(0, 1, 4, 5, 8, 9, 10, 12, 13, 14) }
        val clues = IntArray(16) { index ->
            if (revealed[index]) board.neighbours(Cell(index)).count { mines[it.index] } else -1
        }

        val first = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 2, revealed, clues, DeductionTier.SINGLE_CLUE),
        )
        assertEquals(DeductionTier.SINGLE_CLUE, first.hardestTier)
        assertTrue(Cell(6) in first.mineCells)
        assertTrue(Cell(2) in first.safeCells)
        assertFalse(Cell(6) in first.safeCells)
        assertFalse(Cell(15) in first.safeCells)

        // When all mines are already forced or zero mines remain, remaining hidden cells clear at SINGLE_CLUE.
        val endRevealed = BooleanArray(16) { index -> index != 11 && index != 15 && index != 6 }
        val endClues = IntArray(16) { index ->
            if (endRevealed[index]) board.neighbours(Cell(index)).count { mines[it.index] } else -1
        }
        val endResult = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 2, endRevealed, endClues, DeductionTier.SINGLE_CLUE),
        )
        assertTrue(Cell(11) in endResult.safeCells)
        assertTrue(Cell(6) in endResult.mineCells)
        assertTrue(Cell(15) in endResult.mineCells)
    }

    @Test
    fun subsetDeductionSolvesEightByEightFixtureWithNoGuess() {
        val puzzle = MinesweeperPuzzle(
            bankId = "mi-subset-fixture",
            pack = Pack.EASY,
            difficulty = "d1",
            seed = 1L,
            opening = Cell(0),
        )
        // 10 mines: row 2 (17,19,22), row 4 (33,36,38), row 6 (49,51,53,55).
        // Row 1 clues all have 0 < rem < hiddenCount, so SINGLE_CLUE stalls immediately while SUBSET clears all rows.
        val mineIndices = setOf(17, 19, 22, 33, 36, 38, 49, 51, 53, 55)
        val mines = List(64) { it in mineIndices }
        val hidden = List(64) { false }
        val revealed = MinesweeperRules.floodReveal(puzzle.board, mines, hidden, hidden, puzzle.opening)
        val state = MinesweeperState(puzzle, mines, revealed, hidden, hitMine = null)

        // Single-clue alone stops before clearing col 6/7, whereas SUBSET clears the entire board.
        assertNull(MinesweeperSolver.solveFromState(state, DeductionTier.SINGLE_CLUE))
        val result = requireNotNull(MinesweeperSolver.solveFromState(state, DeductionTier.SUBSET))
        assertEquals(DeductionTier.SUBSET, result.hardestTier)
        assertTrue(result.stepCount == result.actions.size)

        var current = state
        for (action in result.actions) {
            current = engine.applyAction(current, action)
            assertFalse(engine.isLost(puzzle, current))
        }
        assertTrue(engine.isWon(puzzle, current))
    }

    @Test
    fun cspTierSolvesCoupledFourClueDiamondThatSubsetCannot() {
        val puzzle = MinesweeperPuzzle(
            bankId = "mi-csp-diamond",
            pack = Pack.EASY,
            difficulty = "d1",
            seed = 1L,
            opening = Cell(9),
        )
        // Center 2x2 revealed at {9, 10, 17, 18} on 8x8 with mines at {0, 1, 25, 27} plus 6 mines on row 7.
        // Clues are 9->2, 10->1, 17->1, 18->2; summing (9)+(18)-(10)-(17) forces {0,27} mines and {3,24} safe.
        val mineIndices = setOf(0, 1, 25, 27, 56, 57, 58, 59, 60, 61)
        val mines = List(64) { it in mineIndices }
        val revealed = List(64) { it in setOf(9, 10, 17, 18) }
        val state = MinesweeperState(puzzle, mines, revealed, List(64) { false }, hitMine = null)

        val revealedArr = BooleanArray(64) { revealed[it] }
        val cluesArr = IntArray(64) { idx ->
            if (revealedArr[idx]) MinesweeperRules.adjacentMineCount(puzzle.board, mines, Cell(idx)) else -1
        }

        val subsetOnly = requireNotNull(
            MinesweeperSolver.deduceVisible(puzzle.board, 10, revealedArr, cluesArr, DeductionTier.SUBSET),
        )
        assertTrue(subsetOnly.safeCells.isEmpty())
        assertTrue(subsetOnly.mineCells.isEmpty())

        val withCsp = requireNotNull(
            MinesweeperSolver.deduceVisible(puzzle.board, 10, revealedArr, cluesArr, DeductionTier.CSP),
        )
        assertEquals(DeductionTier.CSP, withCsp.hardestTier)
        assertEquals(listOf(Cell(3), Cell(24)), withCsp.safeCells.sortedBy { it.index })
        assertEquals(listOf(Cell(0), Cell(27)), withCsp.mineCells.sortedBy { it.index })

        val hint = requireNotNull(MinesweeperSolver.hintAction(puzzle, state))
        assertTrue(hint == MinesweeperAction.Reveal(Cell(3)) || hint == MinesweeperAction.Reveal(Cell(24)))
    }

    @Test
    fun cspGlobalMineCountClearsAndNarrowsDisconnectedSea() {
        val board = MinesweeperBoard(4, 4)
        val mines = BooleanArray(16) { index -> index == 1 || index == 14 }
        val revealed = BooleanArray(16) { index -> index == 0 || index == 15 }
        val clues = IntArray(16) { index ->
            if (revealed[index]) board.neighbours(Cell(index)).count { mines[it.index] } else -1
        }

        // Two disconnected 3-cell components each require 1 mine; with mineCount = 2, all 8 sea cells are safe.
        val seaSafe = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 2, revealed, clues, DeductionTier.CSP),
        )
        assertEquals(DeductionTier.CSP, seaSafe.hardestTier)
        assertEquals(listOf(2, 3, 6, 7, 8, 9, 12, 13), seaSafe.safeCells.map { it.index }.sorted())
        assertTrue(seaSafe.mineCells.isEmpty())

        // With mineCount = 10 (2 component mines + all 8 sea cells), all 8 sea cells must be mines.
        val seaMines = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 10, revealed, clues, DeductionTier.CSP),
        )
        assertEquals(DeductionTier.CSP, seaMines.hardestTier)
        assertTrue(seaMines.safeCells.isEmpty())
        assertEquals(listOf(2, 3, 6, 7, 8, 9, 12, 13), seaMines.mineCells.map { it.index }.sorted())

        // Component narrowing: cell 0 touches {1,4,5} (rem=1) and cell 2 touches {1,3,5,6,7} (rem=2).
        // Component valid counts are 2 (with cell 4 safe) or 3 (with cell 4 mine); mineCount = 2 forces cell 4 safe.
        val narrowMines = BooleanArray(16) { index -> index == 1 || index == 7 }
        val narrowRevealed = BooleanArray(16) { index -> index == 0 || index == 2 }
        val narrowClues = IntArray(16) { index ->
            if (narrowRevealed[index]) board.neighbours(Cell(index)).count { narrowMines[it.index] } else -1
        }
        val narrowed = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 2, narrowRevealed, narrowClues, DeductionTier.CSP),
        )
        assertEquals(DeductionTier.CSP, narrowed.hardestTier)
        assertTrue(Cell(4) in narrowed.safeCells)
        assertTrue(Cell(8) in narrowed.safeCells)
    }

    @Test
    fun largeComponentUsesProbeRefutationToSolveLocalDiamond() {
        val board = MinesweeperBoard(12, 12)
        // Diamond at {13, 14, 25, 26} connected through row-1 clues 16..22 into a 28-variable component (>24)
        // with >80 sea cells, forcing Mode B refutation and local-cluster fallback.
        val mineIndices = setOf(0, 1, 37, 39, 4, 7, 10, 100, 101, 102, 103, 104)
        val mines = BooleanArray(144) { it in mineIndices }
        val revealedCells = setOf(13, 14, 25, 26, 16, 17, 18, 19, 20, 21, 22)
        val revealed = BooleanArray(144) { it in revealedCells }
        val clues = IntArray(144) { idx ->
            if (revealed[idx]) board.neighbours(Cell(idx)).count { mines[it.index] } else -1
        }

        assertTrue(
            MinesweeperSolver.deduceVisible(board, 12, revealed, clues, DeductionTier.SUBSET)!!
                .safeCells.isEmpty(),
        )
        val result = requireNotNull(
            MinesweeperSolver.deduceVisible(board, 12, revealed, clues, DeductionTier.CSP),
        )
        assertEquals(DeductionTier.CSP, result.hardestTier)
        assertTrue(Cell(3) in result.safeCells)
        assertTrue(Cell(36) in result.safeCells)
        assertTrue(Cell(0) in result.mineCells)
        assertTrue(Cell(39) in result.mineCells)
    }

    @Test
    fun ambiguousPositionReturnsNullHintAndIsUnsolvable() {
        val board = MinesweeperBoard(4, 4)
        // The third mine is away from both clues, so the mine total cannot clear the remaining cells.
        val mines = BooleanArray(16) { index -> index == 4 || index == 6 || index == 15 }
        val revealed = BooleanArray(16) { index -> index == 0 || index == 3 }
        val clues = IntArray(16) { index ->
            if (revealed[index]) board.neighbours(Cell(index)).count { mines[it.index] } else -1
        }
        // With only two mines, both belong to the clues and the far cells are provably safe.
        val exhausted = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 2, revealed, clues, DeductionTier.CSP),
        )
        assertEquals((8..15).map { Cell(it) }.toSet(), exhausted.safeCells.toSet())

        val deduced = requireNotNull(
            MinesweeperSolver.deduceVisible(board, mineCount = 3, revealed, clues, DeductionTier.CSP),
        )
        assertTrue(deduced.safeCells.isEmpty())
        assertTrue(deduced.mineCells.isEmpty())

        // Known 50/50 wall puzzle (row 3 mines + cells 32,33) cannot be cleared without guessing.
        val wallPuzzle = MinesweeperPuzzle("mi-wall", Pack.EASY, "d1", 1L, Cell(0))
        val wallMines = List(64) { it in 24..33 }
        val hidden = List(64) { false }
        val wallRevealed = MinesweeperRules.floodReveal(wallPuzzle.board, wallMines, hidden, hidden, Cell(0))
        val wallState = MinesweeperState(wallPuzzle, wallMines, wallRevealed, hidden, null)
        assertNull(MinesweeperSolver.solveFromState(wallState))
        assertNull(MinesweeperSolver.hintAction(wallPuzzle, wallState))

        // Seeded deal with a 50/50 trap cannot be solved without guessing (prove solve/isSolvable handle stuck boards).
        var unsolvablePuzzle: MinesweeperPuzzle? = null
        val rng = SplitMix64(1)
        repeat(200) {
            if (unsolvablePuzzle == null) {
                val candidate = MinesweeperPuzzle("mi-try-$it", Pack.EXPERT, "d4", rng.nextLong(), Cell(0))
                if (!MinesweeperSolver.isSolvable(candidate)) {
                    unsolvablePuzzle = candidate
                }
            }
        }
        val trapped = requireNotNull(unsolvablePuzzle) { "Expected at least one trapped Expert layout" }
        assertFalse(MinesweeperSolver.isSolvable(trapped))
        assertNull(MinesweeperSolver.solve(trapped))
        assertNull(MinesweeperSolver.solveDetailed(trapped))
    }

    @Test
    fun solveReturnsPlayableWinningSequenceAndHintHandlesWrongFlagsSafely() {
        val puzzle = MinesweeperGenerator.generate(SplitMix64(1), Pack.EASY)
        assertTrue(MinesweeperSolver.isSolvable(puzzle))
        val detailed = requireNotNull(MinesweeperSolver.solveDetailed(puzzle))
        val actions = requireNotNull(MinesweeperSolver.solve(puzzle))
        assertEquals(detailed.actions, actions)
        assertEquals(actions.size, detailed.stepCount)

        var replayed = engine.initialState(puzzle)
        for (action in actions) {
            replayed = engine.applyAction(replayed, action)
            assertFalse(engine.isLost(puzzle, replayed))
        }
        assertTrue(engine.isWon(puzzle, replayed))

        // Place a wrong flag on a deduced safe cell at the start: hint must never hit a mine and must still win.
        val start = engine.initialState(puzzle)
        val firstHint = requireNotNull(MinesweeperSolver.hintAction(puzzle, start)) as MinesweeperAction.Reveal
        var wrongFlagged = engine.applyAction(start, MinesweeperAction.Flag(firstHint.cell))
        var steps = 0
        while (!engine.isWon(puzzle, wrongFlagged)) {
            assertTrue(steps < puzzle.cellCount * 2, "Hints did not recover from wrong flag")
            val nextHint = requireNotNull(MinesweeperSolver.hintAction(puzzle, wrongFlagged))
            if (nextHint is MinesweeperAction.Reveal) {
                assertFalse(wrongFlagged.mines[nextHint.cell.index], "Hint must never reveal a mine")
            }
            wrongFlagged = engine.applyAction(wrongFlagged, nextHint)
            assertFalse(engine.isLost(puzzle, wrongFlagged))
            steps++
        }
        assertTrue(engine.isWon(puzzle, wrongFlagged))

        // Flag the very last safe cell: hintAction must unflag it first, then reveal it to win.
        var nearWin = start
        while (nearWin.mines.indices.count { !nearWin.mines[it] && !nearWin.revealed[it] } > 1) {
            val hint = requireNotNull(MinesweeperSolver.hintAction(puzzle, nearWin))
            nearWin = engine.applyAction(nearWin, hint)
        }
        val lastSafe = Cell(nearWin.mines.indices.first { !nearWin.mines[it] && !nearWin.revealed[it] })
        val blockedLast = engine.applyAction(nearWin, MinesweeperAction.Flag(lastSafe))
        assertEquals(MinesweeperAction.Flag(lastSafe), MinesweeperSolver.hintAction(puzzle, blockedLast))
        val unflagged = engine.applyAction(blockedLast, MinesweeperAction.Flag(lastSafe))
        assertEquals(MinesweeperAction.Reveal(lastSafe), MinesweeperSolver.hintAction(puzzle, unflagged))
        val won = engine.applyAction(unflagged, MinesweeperAction.Reveal(lastSafe))
        assertTrue(engine.isWon(puzzle, won))
    }
}
