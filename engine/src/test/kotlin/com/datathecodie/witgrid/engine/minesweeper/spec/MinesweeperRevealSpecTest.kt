package com.datathecodie.witgrid.engine.minesweeper.spec

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperRevealSpecTest {
    private val puzzle = specPuzzle(Pack.EASY)

    @Test
    fun revealOfZeroFloodsNeighboursAndRevealsEverySafeCell() {
        // Cell 0 (top-left) has no mine around it, so it is zero and the flood spreads.
        // Every safe cell on this board is reachable through zeros or touches a zero, so all
        // 54 safe cells open, no mine opens, and with no flags the board is won.
        val start = specState(puzzle, easyFixtureMineIndices)
        val next = MinesweeperEngine.applyAction(start, MinesweeperAction.Reveal(Cell(0)))
        assertEquals(54, revealedIndicesOf(next).size)
        assertTrue(easyFixtureMineIndices.none { next.revealed[it] })
        assertTrue(MinesweeperEngine.isWon(puzzle, next))
    }

    @Test
    fun revealOfNumberRevealsOnlyThatCell() {
        // Same cell as above: one mine neighbour, so one revealed cell and nothing else.
        val target = specIndex(puzzle, 4, 4)
        val start = specState(puzzle, easyFixtureMineIndices)
        val next = MinesweeperEngine.applyAction(start, MinesweeperAction.Reveal(Cell(target)))
        assertEquals(1, revealedIndicesOf(next).size)
        assertNull(next.hitMine)
        assertFalse(MinesweeperEngine.isLost(puzzle, next))
    }

    @Test
    fun revealOfMineIsALoss() {
        // Mine at (5,5). Revealing it is a loss, and the hit mine is recorded.
        val mine = specIndex(puzzle, 5, 5)
        val start = specState(puzzle, easyFixtureMineIndices)
        val next = MinesweeperEngine.applyAction(start, MinesweeperAction.Reveal(Cell(mine)))
        assertEquals(Cell(mine), next.hitMine)
        assertTrue(MinesweeperEngine.isLost(puzzle, next))
        assertFalse(MinesweeperEngine.isWon(puzzle, next))
    }

    @Test
    fun isLostIsFalseAtDealStart() {
        // A fresh deal has no revealed mine, so it cannot already be lost.
        for (seed in 1L..10L) {
            val dealPuzzle = specPuzzle(Pack.EASY, Cell(0), seed)
            val state = MinesweeperEngine.initialState(dealPuzzle)
            assertFalse(MinesweeperEngine.isLost(dealPuzzle, state))
            assertNull(state.hitMine)
        }
    }
}
