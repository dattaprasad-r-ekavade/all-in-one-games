package com.datathecodie.witgrid.games.minesweeper

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperGenerator
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperRules
import com.datathecodie.witgrid.ui.theme.Colourway
import com.datathecodie.witgrid.ui.theme.witgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperBoardPlayTest {
    @Test
    fun cellsHaveFortyEightDpTargetsAndCoveredCellsContrastWithRevealedCells() {
        assertTrue(MINESWEEPER_CELL_TARGET_SIZE_DP >= 48)
        listOf(false, true).forEach { darkTheme ->
            val colors = witgridColors(Colourway.INDIGO, darkTheme)
            assertEquals(
                colors.cardEdge,
                minesweeperCellBackground(colors, wasHit = false, revealed = false, flagged = false),
            )
            assertEquals(
                colors.paper,
                minesweeperCellBackground(colors, wasHit = false, revealed = true, flagged = false),
            )
            assertTrue(colors.cardEdge != colors.paper)
        }
    }

    @Test
    fun boardInputActionsPlayGeneratedFixtureToWin() {
        val puzzle = MinesweeperGenerator.generate(SplitMix64(1L), Pack.EASY)
        var state = MinesweeperEngine.initialState(puzzle)
        val solution = requireNotNull(MinesweeperEngine.hintAction(puzzle, state))
        var action = solution
        var actionsApplied = 0

        while (!MinesweeperEngine.isWon(puzzle, state)) {
            assertTrue(actionsApplied < puzzle.cellCount * 2, "Fixture did not finish")
            val expected = when (action) {
                is MinesweeperAction.Reveal -> false
                is MinesweeperAction.Flag -> true
            }
            val cellIndex = when (action) {
                is MinesweeperAction.Reveal -> action.cell.index
                is MinesweeperAction.Flag -> action.cell.index
            }
            assertEquals(action, MinesweeperBoardInput.actionForCell(state, cellIndex, flag = expected))
            state = MinesweeperEngine.applyAction(state, action)
            assertFalse(MinesweeperEngine.isLost(puzzle, state))
            actionsApplied++
            if (!MinesweeperEngine.isWon(puzzle, state)) {
                action = requireNotNull(MinesweeperEngine.hintAction(puzzle, state))
            }
        }

        assertTrue(actionsApplied > 0)
        assertNull(MinesweeperBoardInput.actionForCell(state, 0, flag = false))
        assertNull(MinesweeperBoardInput.actionForCell(state, 0, flag = true))
    }

    @Test
    fun hintRemainsAvailableAfterRandomSafeRevealsWhileSafeCellsRemain() {
        val puzzle = MinesweeperGenerator.generate(SplitMix64(1L), Pack.EASY)
        var state = MinesweeperEngine.initialState(puzzle)
        val revealRng = SplitMix64(91L)

        while (!MinesweeperEngine.isWon(puzzle, state)) {
            val hiddenSafeCells = state.mines.indices.filter { index ->
                !state.mines[index] && !state.revealed[index] && !state.flagged[index]
            }
            if (hiddenSafeCells.isEmpty()) break

            assertNotNull(MinesweeperEngine.hintAction(puzzle, state))
            val nextCell = hiddenSafeCells[revealRng.nextInt(hiddenSafeCells.size)]
            val action = requireNotNull(MinesweeperBoardInput.actionForCell(state, nextCell, flag = false))
            assertTrue(action is MinesweeperAction.Reveal)
            state = MinesweeperEngine.applyAction(state, action)
            assertFalse(MinesweeperEngine.isLost(puzzle, state))
        }

        assertTrue(MinesweeperRules.isWon(state))
    }
}
