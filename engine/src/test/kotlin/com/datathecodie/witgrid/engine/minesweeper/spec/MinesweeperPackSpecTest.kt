package com.datathecodie.witgrid.engine.minesweeper.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class MinesweeperPackSpecTest {
    @Test
    fun easyPackIsEightByEightWithTenMines() {
        assertPackSize(Pack.EASY, rows = 8, columns = 8, mines = 10)
    }

    @Test
    fun mediumPackIsTwelveByTwelveWithTwentyFiveMines() {
        assertPackSize(Pack.MEDIUM, rows = 12, columns = 12, mines = 25)
    }

    @Test
    fun hardPackIsSixteenBySixteenWithFortyFiveMines() {
        assertPackSize(Pack.HARD, rows = 16, columns = 16, mines = 45)
    }

    @Test
    fun expertPackIsSixteenByTwentyFourWithEightyMines() {
        // Plan 17.3 writes Expert as 16x24. Read here as 16 rows by 24 columns.
        assertPackSize(Pack.EXPERT, rows = 16, columns = 24, mines = 80)
    }

    @Test
    fun openingAreaIsSafeForEveryPackAndSeed() {
        // The opening cell and all touching cells are safe, so the first move cannot lose.
        for (pack in Pack.entries) {
            val probe = specPuzzle(pack)
            val last = probe.cellCount - 1
            val openings = listOf(0, probe.cellCount / 2, last)
            for (opening in openings) {
                for (seed in 1L..10L) {
                    val puzzle = specPuzzle(pack, Cell(opening), seed)
                    val state = MinesweeperEngine.initialState(puzzle)
                    val area = listOf(Cell(opening)) + puzzle.board.neighbours(Cell(opening))
                    for (cell in area) {
                        assertFalse(
                            state.mines[cell.index],
                            "Pack $pack seed $seed: cell ${cell.index} in opening area of $opening is a mine",
                        )
                    }
                }
            }
        }
    }

    @Test
    fun dealPlacesThePackMineCount() {
        for (pack in Pack.entries) {
            val puzzle = specPuzzle(pack, Cell(0), 3L)
            val state = MinesweeperEngine.initialState(puzzle)
            assertEquals(puzzle.mineCount, state.mines.count { it })
            assertEquals(puzzle.cellCount, state.mines.size)
        }
    }

    private fun assertPackSize(pack: Pack, rows: Int, columns: Int, mines: Int) {
        val puzzle = specPuzzle(pack)
        assertEquals(rows, puzzle.board.rows, "$pack rows")
        assertEquals(columns, puzzle.board.columns, "$pack columns")
        assertEquals(mines, puzzle.mineCount, "$pack mines")
        assertEquals(rows * columns, puzzle.cellCount, "$pack cells")
    }
}
