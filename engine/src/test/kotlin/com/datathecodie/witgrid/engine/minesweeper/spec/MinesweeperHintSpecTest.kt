package com.datathecodie.witgrid.engine.minesweeper.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperHintSpecTest {
    @Test
    fun hintIsNotNullWhileASafeCellIsStillHiddenAfterRandomSafeReveals() {
        // Review note (30 Nov 2026): random safe reveals must never leave a hidden safe cell without a hint.
        // Only safe hidden cells are picked, so the game is never lost by the test itself.
        val puzzle = MinesweeperEngine.generate(SplitMix64(1L), Pack.EASY)
        val rng = SplitMix64(7L)
        var state = MinesweeperEngine.initialState(puzzle)
        var reveals = 0
        while (true) {
            val hidden = (0 until puzzle.cellCount).filter { !state.mines[it] && !state.revealed[it] }
            if (hidden.isEmpty()) break
            val hint = MinesweeperEngine.hintAction(puzzle, state)
            assertNotNull(hint, "Hint was null with ${hidden.size} safe cell(s) still hidden after $reveals reveals")
            if (hint is MinesweeperAction.Reveal) {
                assertFalse(state.mines[hint.cell.index], "Hint reveals a mine after $reveals reveals")
            }
            val pick = hidden[rng.nextInt(hidden.size)]
            state = MinesweeperEngine.applyAction(state, MinesweeperAction.Reveal(Cell(pick)))
            reveals += 1
            assertFalse(MinesweeperEngine.isLost(puzzle, state))
            assertTrue(reveals <= puzzle.cellCount, "Too many reveals; the loop is not making progress")
        }
        assertTrue(MinesweeperEngine.isWon(puzzle, state))
    }
}
