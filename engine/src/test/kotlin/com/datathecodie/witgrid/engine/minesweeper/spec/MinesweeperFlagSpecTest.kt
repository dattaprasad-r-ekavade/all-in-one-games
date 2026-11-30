package com.datathecodie.witgrid.engine.minesweeper.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperFlagSpecTest {
    private val puzzle = specPuzzle(Pack.EASY)

    @Test
    fun flagIsNotARevealAndKeepsTheCellHidden() {
        val start = specState(puzzle, easyFixtureMineIndices)
        val next = MinesweeperEngine.applyAction(start, MinesweeperAction.Flag(Cell(0)))
        assertTrue(next.flagged[0])
        assertFalse(next.revealed[0])
        assertTrue(revealedIndicesOf(next).isEmpty())
        assertFalse(MinesweeperEngine.isLost(puzzle, next))
        assertFalse(MinesweeperEngine.isWon(puzzle, next))
    }

    @Test
    fun flagOnSameCellTwiceRemovesTheFlag() {
        // Flag is a toggle on a hidden cell (action doc). Two flags on one cell leave it unflagged.
        val start = specState(puzzle, easyFixtureMineIndices)
        val once = MinesweeperEngine.applyAction(start, MinesweeperAction.Flag(Cell(0)))
        val twice = MinesweeperEngine.applyAction(once, MinesweeperAction.Flag(Cell(0)))
        assertFalse(twice.flagged[0])
        assertFalse(twice.revealed[0])
    }

    @Test
    fun flaggedCellCannotBeRevealed() {
        // Flag first, then try to reveal the same cell. The engine must refuse the action.
        val start = specState(puzzle, easyFixtureMineIndices)
        val flagged = MinesweeperEngine.applyAction(start, MinesweeperAction.Flag(Cell(0)))
        assertThrows(IllegalArgumentException::class.java) {
            MinesweeperEngine.applyAction(flagged, MinesweeperAction.Reveal(Cell(0)))
        }
    }

    @Test
    fun winWhenEverySafeCellIsRevealedAndMinesAreFlagged() {
        // All 54 safe cells revealed; all 10 mines flagged but not revealed. Flags do not block the win.
        val safe = (0 until puzzle.cellCount).filter { it !in easyFixtureMineIndices }.toSet()
        val state = specState(puzzle, easyFixtureMineIndices, revealedIndices = safe, flaggedIndices = easyFixtureMineIndices)
        assertTrue(MinesweeperEngine.isWon(puzzle, state))
        assertFalse(MinesweeperEngine.isLost(puzzle, state))
    }

    @Test
    fun winWhenEverySafeCellIsRevealedWithNoFlags() {
        // Same board with no flags at all: the win depends only on the safe cells.
        val safe = (0 until puzzle.cellCount).filter { it !in easyFixtureMineIndices }.toSet()
        val state = specState(puzzle, easyFixtureMineIndices, revealedIndices = safe)
        assertTrue(MinesweeperEngine.isWon(puzzle, state))
    }

    @Test
    fun notWonWhileOneSafeCellIsHiddenEvenWithEveryMineFlagged() {
        // Cell 0 is safe but hidden; all mines are flagged. Still not won.
        val safe = (0 until puzzle.cellCount).filter { it !in easyFixtureMineIndices && it != 0 }.toSet()
        val state = specState(puzzle, easyFixtureMineIndices, revealedIndices = safe, flaggedIndices = easyFixtureMineIndices)
        assertFalse(MinesweeperEngine.isWon(puzzle, state))
    }

    @Test
    fun wrongFlagOnSafeHiddenCellIsNotAWin() {
        // A flag on a safe cell does not count as revealing it. Cell 0 stays hidden, so no win.
        val safe = (0 until puzzle.cellCount).filter { it !in easyFixtureMineIndices && it != 0 }.toSet()
        val state = specState(puzzle, easyFixtureMineIndices, revealedIndices = safe, flaggedIndices = setOf(0))
        assertFalse(MinesweeperEngine.isWon(puzzle, state))
        assertEquals(safe, revealedIndicesOf(state))
    }
}
