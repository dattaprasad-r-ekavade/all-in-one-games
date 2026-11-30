package com.datathecodie.witgrid.engine.dotsboxes.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeSet
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesMatch
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Outcome reads box owners only (1 = human, 2 = computer, 0 = unclaimed). Human is seat id 0.
class DotsBoxesSpecOutcomeTest {
    @Test
    fun moreBoxesWinsForTheHuman() {
        // Expected: human owns 9 of 16 boxes, computer 7, so the human wins.
        val owners = List(16) { if (it < 9) 1 else 2 }
        val state = DotsBoxesState(DotsBoxesMatch(1L, Pack.EASY, 4), everyEdgeDrawn(4), owners, 0, 40)
        assertEquals(MatchOutcome.WIN, DotsBoxesEngine.outcome(state))
    }

    @Test
    fun fewerBoxesLosesForTheHuman() {
        // Expected: human owns 7 of 16 boxes, computer 9, so the human loses.
        val owners = List(16) { if (it < 7) 1 else 2 }
        val state = DotsBoxesState(DotsBoxesMatch(1L, Pack.EASY, 4), everyEdgeDrawn(4), owners, 0, 40)
        assertEquals(MatchOutcome.LOSS, DotsBoxesEngine.outcome(state))
    }

    @Test
    fun equalBoxCountsOnAnEvenBoardIsADraw() {
        // Expected: 8 boxes each on 4x4 is a draw.
        val fourByFour = List(16) { if (it < 8) 1 else 2 }
        val drawn4 = DotsBoxesState(DotsBoxesMatch(1L, Pack.EASY, 4), everyEdgeDrawn(4), fourByFour, 0, 40)
        assertEquals(MatchOutcome.DRAW, DotsBoxesEngine.outcome(drawn4))

        // Expected: 18 boxes each on 6x6 (36 boxes) is a draw.
        val sixBySix = List(36) { if (it < 18) 1 else 2 }
        val drawn6 = DotsBoxesState(
            DotsBoxesMatch(1L, Pack.EXPERT, 6),
            everyEdgeDrawn(6),
            sixBySix,
            0,
            84,
        )
        assertEquals(MatchOutcome.DRAW, DotsBoxesEngine.outcome(drawn6))
    }

    @Test
    fun oddBoardCannotEndInADraw() {
        // Expected: 25 boxes split 13 and 12 can only be a win or a loss for the human, never a draw.
        val humanMore = List(25) { if (it < 13) 1 else 2 }
        val humanFewer = List(25) { if (it < 12) 1 else 2 }
        val winState = DotsBoxesState(DotsBoxesMatch(1L, Pack.MEDIUM, 5), everyEdgeDrawn(5), humanMore, 0, 60)
        val loseState = DotsBoxesState(DotsBoxesMatch(1L, Pack.MEDIUM, 5), everyEdgeDrawn(5), humanFewer, 0, 60)
        assertEquals(MatchOutcome.WIN, DotsBoxesEngine.outcome(winState))
        assertEquals(MatchOutcome.LOSS, DotsBoxesEngine.outcome(loseState))
    }

    @Test
    fun outcomeIsOngoingWhileABoxIsUnclaimed() {
        // Expected: one box still unclaimed on a 4x4 board, so the match is ongoing.
        val owners = List(16) { if (it == 5) 0 else if (it < 8) 1 else 2 }
        val state = DotsBoxesState(
            DotsBoxesMatch(1L, Pack.EASY, 4),
            DotsBoxesEdgeSet.emptyForBoard(4),
            owners,
            0,
            10,
        )
        assertEquals(MatchOutcome.ONGOING, DotsBoxesEngine.outcome(state))
    }

    @Test
    fun noLegalActionsAndNoMoverAfterTheEnd() {
        // Expected: a finished 4x4 match (every edge drawn, every box owned) has no legal line,
        // no one to move, and rejects any further line.
        val owners = List(16) { if (it < 9) 1 else 2 }
        val finished = DotsBoxesState(DotsBoxesMatch(1L, Pack.EASY, 4), everyEdgeDrawn(4), owners, 0, 40)
        assertTrue(DotsBoxesEngine.legalActions(finished).isEmpty())
        assertNull(DotsBoxesEngine.sideToMove(finished))
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(finished, horizontal(0, 0))
        }
    }
}
