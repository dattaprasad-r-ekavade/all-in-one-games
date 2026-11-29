package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Grid
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperRulesTest {
    @Test
    fun packSizesMatchPlan() {
        assertEquals(MinesweeperBoard(8, 8), MinesweeperRules.boardFor(Pack.EASY))
        assertEquals(10, MinesweeperRules.mineCountFor(Pack.EASY))
        assertEquals(64, MinesweeperRules.cellCountFor(Pack.EASY))

        assertEquals(MinesweeperBoard(12, 12), MinesweeperRules.boardFor(Pack.MEDIUM))
        assertEquals(25, MinesweeperRules.mineCountFor(Pack.MEDIUM))
        assertEquals(144, MinesweeperRules.cellCountFor(Pack.MEDIUM))

        assertEquals(MinesweeperBoard(16, 16), MinesweeperRules.boardFor(Pack.HARD))
        assertEquals(45, MinesweeperRules.mineCountFor(Pack.HARD))
        assertEquals(256, MinesweeperRules.cellCountFor(Pack.HARD))

        assertEquals(MinesweeperBoard(16, 24), MinesweeperRules.boardFor(Pack.EXPERT))
        assertEquals(80, MinesweeperRules.mineCountFor(Pack.EXPERT))
        assertEquals(384, MinesweeperRules.cellCountFor(Pack.EXPERT))
    }

    @Test
    fun squareNeighboursMatchGrid() {
        val board = MinesweeperBoard(8, 8)
        val grid = Grid(8)
        for (index in 0 until board.cellCount) {
            val cell = Cell(index)
            assertEquals(grid.neighbours(cell), board.neighbours(cell))
        }
    }

    @Test
    fun expertNeighboursDoNotWrap() {
        val board = MinesweeperBoard(16, 24)
        assertEquals(16 * 24, board.cellCount)
        assertEquals(listOf(1, 24, 25), board.neighbours(Cell(0)).map { it.index })
        assertEquals(
            listOf(22, 46, 47),
            board.neighbours(board.cell(0, 23)).map { it.index },
        )
        assertEquals(
            listOf(336, 337, 361),
            board.neighbours(board.cell(15, 0)).map { it.index },
        )
        assertEquals(
            listOf(358, 359, 382),
            board.neighbours(board.cell(15, 23)).map { it.index },
        )
        assertEquals(8, board.neighbours(board.cell(8, 12)).size)
        assertThrows(IllegalArgumentException::class.java) { board.cell(0, 24) }
        assertThrows(IllegalArgumentException::class.java) { board.cell(16, 0) }
        assertThrows(IllegalArgumentException::class.java) { board.row(Cell(384)) }
        assertThrows(IllegalArgumentException::class.java) { MinesweeperBoard(0, 8) }
        assertThrows(IllegalArgumentException::class.java) { MinesweeperBoard(8, 0) }
    }

    @Test
    fun placeMinesIsDeterministicAndKeepsOpeningZero() {
        val board = MinesweeperRules.boardFor(Pack.EASY)
        val opening = Cell(0)
        val first = MinesweeperRules.placeMines(SplitMix64(1), board, 10, opening)
        val second = MinesweeperRules.placeMines(SplitMix64(1), board, 10, opening)
        assertEquals(first, second)
        assertEquals(10, first.count { it })
        assertFalse(first[opening.index])
        for (neighbour in board.neighbours(opening)) {
            assertFalse(first[neighbour.index])
        }
        assertEquals(0, MinesweeperRules.adjacentMineCount(board, first, opening))

        val otherSeed = MinesweeperRules.placeMines(SplitMix64(2), board, 10, opening)
        assertNotEquals(first, otherSeed)

        val otherOpening = MinesweeperRules.placeMines(SplitMix64(1), board, 10, Cell(20))
        assertNotEquals(first, otherOpening)
        assertFalse(otherOpening[20])
    }

    @Test
    fun placeMinesRejectsTooManyMines() {
        val board = MinesweeperBoard(3, 3)
        assertThrows(IllegalArgumentException::class.java) {
            MinesweeperRules.placeMines(SplitMix64(1), board, 7, Cell(4))
        }
    }

    @Test
    fun floodRevealOpensZeroAndNumberedFringe() {
        val board = MinesweeperBoard(3, 3)
        val mines = listOf(
            true, true, true,
            true, false, false,
            true, false, false,
        )
        val hidden = List(9) { false }
        val revealed = MinesweeperRules.floodReveal(board, mines, hidden, hidden, Cell(8))
        assertEquals(
            listOf(
                false, false, false,
                false, true, true,
                false, true, true,
            ),
            revealed,
        )
        assertEquals(5, MinesweeperRules.adjacentMineCount(board, mines, Cell(4)))
        assertEquals(0, MinesweeperRules.adjacentMineCount(board, mines, Cell(8)))
    }

    @Test
    fun floodRevealSkipsFlaggedSafeCells() {
        val board = MinesweeperBoard(3, 3)
        val mines = listOf(
            true, true, true,
            true, false, false,
            true, false, false,
        )
        val hidden = List(9) { false }
        val flagged = List(9) { index -> index == 4 }
        val revealed = MinesweeperRules.floodReveal(board, mines, hidden, flagged, Cell(8))
        assertFalse(revealed[4])
        assertTrue(revealed[5])
        assertTrue(revealed[7])
        assertTrue(revealed[8])
    }

    @Test
    fun floodRevealRejectsAMineStart() {
        val board = MinesweeperBoard(3, 3)
        val mines = List(9) { it == 0 }
        assertThrows(IllegalArgumentException::class.java) {
            MinesweeperRules.floodReveal(board, mines, List(9) { false }, List(9) { false }, Cell(0))
        }
    }

    @Test
    fun adjacentMineCountMatchesNeighbourMines() {
        val board = MinesweeperBoard(3, 3)
        val mines = List(9) { it == 8 }
        assertEquals(0, MinesweeperRules.adjacentMineCount(board, mines, Cell(0)))
        assertEquals(1, MinesweeperRules.adjacentMineCount(board, mines, Cell(4)))
        assertEquals(1, MinesweeperRules.adjacentMineCount(board, mines, Cell(7)))
    }
}
