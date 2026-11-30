package com.datathecodie.witgrid.engine.dotsboxes

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DotsBoxesAiTest {
    @Test
    fun eachStrengthReturnsTheSameLegalMoveForTheSameMatchState() {
        for (strength in Pack.entries) {
            val match = DotsBoxesEngine.newMatch(seed = 42L, strength = strength)
            val state = DotsBoxesEngine.initialState(match)
            val firstChoice = DotsBoxesEngine.computerAction(state, strength)
            val secondChoice = DotsBoxesEngine.computerAction(state, strength)

            assertNotNull(firstChoice)
            assertEquals(firstChoice, secondChoice)
            assertTrue(firstChoice?.let { it in DotsBoxesEngine.legalActions(state) } == true)
        }
    }

    @Test
    fun expertTakesAnAvailableBoxAndHintUsesTheExpertMove() {
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(17L, Pack.EASY))
        val afterTop = DotsBoxesEngine.applyAction(initial, line(HORIZONTAL, 0, 0))
        val afterLeft = DotsBoxesEngine.applyAction(afterTop, line(VERTICAL, 0, 0))
        val afterBottom = DotsBoxesEngine.applyAction(afterLeft, line(HORIZONTAL, 1, 0))
        val state = DotsBoxesEngine.applyAction(afterBottom, line(HORIZONTAL, 2, 0))
        val winningAction = checkNotNull(DotsBoxesEngine.computerAction(state, Pack.EXPERT))

        assertEquals(0, DotsBoxesEngine.sideToMove(state)?.id)
        assertEquals(DotsBoxesEngine.computerAction(state, Pack.EXPERT), DotsBoxesEngine.hintAction(state))
        val completed = DotsBoxesEngine.applyAction(state, winningAction)
        assertEquals(1, completed.boxOwners[0])
        assertEquals(1, DotsBoxesEngine.score(completed, playerId = 0))
    }

    @Test
    fun chainCounterFindsSeparateRowsOfTwoSidedBoxes() {
        val match = DotsBoxesEngine.newMatch(23L, Pack.EASY)
        var state = DotsBoxesEngine.initialState(match)
        for (row in 0..match.boxRows) {
            for (column in 0 until match.boxRows) {
                state = DotsBoxesEngine.applyAction(state, line(HORIZONTAL, row, column))
            }
        }

        assertEquals(listOf(4, 4, 4, 4), DotsBoxesAi.chainLengths(state))
        assertTrue(DotsBoxesEngine.legalActions(state).isNotEmpty())
    }

    private fun line(orientation: DotsBoxesEdgeOrientation, row: Int, column: Int) =
        DrawLine(DotsBoxesEdge(orientation, row, column))

    private companion object {
        val HORIZONTAL = DotsBoxesEdgeOrientation.HORIZONTAL
        val VERTICAL = DotsBoxesEdgeOrientation.VERTICAL
    }
}
