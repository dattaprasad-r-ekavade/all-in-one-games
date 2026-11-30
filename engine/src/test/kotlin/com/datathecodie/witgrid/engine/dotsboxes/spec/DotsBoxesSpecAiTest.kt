package com.datathecodie.witgrid.engine.dotsboxes.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesMatch
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DotsBoxesSpecAiTest {
    @Test
    fun expertTakesAFreeBoxAndThatWinsTheGame() {
        // Position on a 4x4 board: boxes 0 and 1 are free, each with exactly one undrawn side
        // (their top edges H(0,0) and H(0,1), edge indexes 0 and 1). Boxes 2 to 7 belong to the human (6 boxes),
        // boxes 8 to 15 to the computer (8 boxes). The computer is to move.
        val match = DotsBoxesMatch(5L, Pack.EXPERT, 4)
        val owners = List(16) { box ->
            when (box) {
                0, 1 -> 0
                in 2..7 -> 1
                else -> 2
            }
        }
        val start = DotsBoxesState(
            match,
            everyEdgeDrawn(4).withoutEdge(0).withoutEdge(1),
            owners,
            1,
            30,
        )

        // Expected: Expert takes one of the two free boxes, since each is a free completed box.
        val firstChoice = checkNotNull(DotsBoxesEngine.computerAction(start, Pack.EXPERT))
        assertTrue(firstChoice == horizontal(0, 0) || firstChoice == horizontal(0, 1))
        val afterFirst = DotsBoxesEngine.applyAction(start, firstChoice)
        assertEquals(9, afterFirst.boxOwners.count { it == 2 })
        // Expected: completing a box keeps the computer on the move, so it takes the second free box too.
        assertEquals(1, DotsBoxesEngine.sideToMove(afterFirst)?.id)

        val secondChoice = checkNotNull(DotsBoxesEngine.computerAction(afterFirst, Pack.EXPERT))
        assertTrue(secondChoice == horizontal(0, 0) || secondChoice == horizontal(0, 1))
        assertTrue(secondChoice != firstChoice)
        val end = DotsBoxesEngine.applyAction(afterFirst, secondChoice)

        // Expected: computer holds 10 boxes against 6, the match is over and the human has lost.
        assertNull(DotsBoxesEngine.sideToMove(end))
        assertEquals(MatchOutcome.LOSS, DotsBoxesEngine.outcome(end))
    }

    @Test
    fun hintOnTheHumanTurnIsALegalExpertMove() {
        // Expected: on the opening human turn the hint is a legal line and is the Expert move.
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(9L, Pack.HARD))
        val hint = checkNotNull(DotsBoxesEngine.hintAction(initial))
        assertTrue(DotsBoxesEngine.legalActions(initial).contains(hint))
        assertEquals(DotsBoxesEngine.computerAction(initial, Pack.EXPERT), hint)
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        // Expected: the same seed gives an equal match, and the same state gives the same legal computer move at every strength.
        for (pack in Pack.entries) {
            assertEquals(DotsBoxesEngine.newMatch(21L, pack), DotsBoxesEngine.newMatch(21L, pack))
            val state = playLines(
                DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(21L, pack)),
                horizontal(0, 0),
            )
            val choice = checkNotNull(DotsBoxesEngine.computerAction(state, pack))
            assertTrue(DotsBoxesEngine.legalActions(state).contains(choice))
            assertEquals(choice, DotsBoxesEngine.computerAction(state, pack))
            assertEquals(choice, DotsBoxesEngine.computerAction(state.copy(), pack))
        }
    }

    @Test
    fun computerHasNoMoveOnlyAfterTheEnd() {
        // Expected: on a live computer turn a legal move exists; after the match ends there is none.
        val start = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(2L, Pack.EASY))
        val live = playLines(start, horizontal(0, 0))
        assertTrue(DotsBoxesEngine.computerAction(live, Pack.EASY) != null)

        val (end, _) = playFirstLegalUntilEnd(start, limit = 40)
        assertNull(DotsBoxesEngine.computerAction(end, Pack.EXPERT))
    }
}
