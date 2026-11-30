package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpiderSolverTest {
    private val puzzle = SpiderPuzzle(
        bankId = "sp-solver-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 1L,
    )

    private fun oneMoveFromWin(): SpiderState = SpiderState(
        puzzle = puzzle,
        tableau = listOf(
            (13 downTo 2).map { Card(it, Suit.SPADES, true) },
            listOf(Card(1, Suit.SPADES, true)),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
        ),
        completedRuns = List(7) { Suit.SPADES },
        stock = emptyList(),
    )

    @Test
    fun findsAndHintsTheWinningMove() {
        val state = oneMoveFromWin()
        val result = SpiderSolver.solveVerdict(state)
        assertTrue(result is SpiderSolver.SolveVerdict.Win)
        val moves = (result as SpiderSolver.SolveVerdict.Win).result.moves
        assertEquals(listOf(SpiderAction.CardMove(fromColumn = 1, cardIndex = 0, toColumn = 0)), moves)
        assertEquals(moves, SpiderSolver.solve(state))
        assertEquals(moves.first(), SpiderSolver.hintAction(state))

        val won = SpiderRules.applyAction(state, moves.single())
        assertTrue(SpiderRules.isWon(won))
        assertNull(SpiderSolver.hintAction(won))
    }

    @Test
    fun anExhaustedSearchIsUnknownAndDoesNotDeclareALoss() {
        val state = oneMoveFromWin()
        assertEquals(
            SpiderSolver.SolveVerdict.Unknown,
            SpiderSolver.solveVerdict(state, maxExpandedNodes = 1),
        )
        assertFalse(SpiderEngine.isLost(puzzle, state.copy(moveCount = 1)))
    }

    @Test
    fun aDeadlockedPositionHasAProvenLossVerdict() {
        val state = oneMoveFromWin().copy(
            tableau = List(10) { listOf(Card(13, Suit.SPADES, true)) },
            moveCount = 1,
        )
        assertEquals(SpiderSolver.SolveVerdict.ProvenLoss, SpiderSolver.solveVerdict(state))
        assertTrue(SpiderEngine.isLost(puzzle, state))
        assertNull(SpiderSolver.hintAction(state))
    }
}
