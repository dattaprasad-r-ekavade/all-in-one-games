package com.datathecodie.witgrid.engine.spider.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.engine.spider.SpiderState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Independent spec tests for plan 17.3 (Spider Solitaire): win and the start of a game. */
class SpiderSpecWinAndLossTest {
    private fun puzzle(pack: Pack, seed: Long) = SpiderPuzzle(
        bankId = "sp-spec-winloss",
        pack = pack,
        difficulty = "d1",
        seed = seed,
    )

    @Test
    fun isLostIsFalseAtDealStartForEveryPack() {
        for (pack in Pack.entries) {
            for (seed in listOf(1L, 2L, 3L)) {
                val puzzle = puzzle(pack, seed)
                val start = SpiderEngine.initialState(puzzle)
                assertFalse(SpiderEngine.isLost(puzzle, start), "isLost at deal start for $pack seed $seed")
                assertFalse(SpiderEngine.isWon(puzzle, start), "isWon at deal start for $pack seed $seed")
            }
        }
    }

    @Test
    fun gameIsWonOnlyWhenAllEightRunsAreRemoved() {
        val puzzle = puzzle(Pack.HARD, seed = 21L)

        // Fixture: seven runs are already removed. Column 0 holds K..2 of spades (face up),
        // column 1 holds AS. Moving AS onto 2S removes the eighth run and empties the board.
        val lastRunPending = SpiderState(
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
            completedRuns = List(7) { Suit.HEARTS },
            stock = emptyList(),
        )
        assertFalse(SpiderEngine.isWon(puzzle, lastRunPending))

        val won = SpiderEngine.applyAction(
            lastRunPending,
            SpiderAction.CardMove(fromColumn = 1, toColumn = 0),
        )
        assertEquals(8, won.completedRuns.size)
        assertTrue(won.tableau.all { it.isEmpty() })
        assertTrue(SpiderEngine.isWon(puzzle, won))
        assertFalse(SpiderEngine.isLost(puzzle, won))
    }

    @Test
    fun sevenRunsOnAnEmptyBoardIsNotYetAWin() {
        // Fixture: seven runs removed, nothing left on the tableau or in stock.
        // The plan wins only when all eight runs are removed, so this is not a win.
        val puzzle = puzzle(Pack.EASY, seed = 22L)
        val sevenRuns = SpiderState(
            puzzle = puzzle,
            tableau = List(10) { emptyList<Card>() },
            completedRuns = List(7) { Suit.SPADES },
            stock = emptyList(),
        )
        assertFalse(SpiderEngine.isWon(puzzle, sevenRuns))
    }
}
