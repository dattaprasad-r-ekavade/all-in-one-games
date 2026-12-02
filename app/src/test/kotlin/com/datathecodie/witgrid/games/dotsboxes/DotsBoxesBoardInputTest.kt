package com.datathecodie.witgrid.games.dotsboxes

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdge
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeOrientation
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DotsBoxesBoardInputTest {
    @Test
    fun tapOnTheLastOpenLineFinishesTheMatchFixture() {
        val match = DotsBoxesMatch(seed = 9L, strength = Pack.EASY, boxRows = 4)
        val finalEdge = DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row = 0, column = 0)
        var state = DotsBoxesEngine.initialState(match)
        while (DotsBoxesEngine.legalActions(state).size > 1) {
            val next = DotsBoxesEngine.legalActions(state).first { it.edge != finalEdge }
            state = DotsBoxesEngine.applyAction(state, next)
        }

        val action = DotsBoxesBoardInput.nearestAction(state, x = 0.125f, y = 0f)
        val selectedAction = requireNotNull(action)
        val finished = DotsBoxesEngine.applyAction(state, selectedAction)

        assertEquals(finalEdge, selectedAction.edge)
        assertEquals(40, finished.turnCount)
        assertEquals(MatchOutcome.ONGOING, DotsBoxesEngine.outcome(state))
        assertNotEquals(MatchOutcome.ONGOING, DotsBoxesEngine.outcome(finished))
    }

    @Test
    fun tapOutsideTheBoardDoesNotCreateAnAction() {
        val state = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(1L, Pack.EASY))

        assertNull(DotsBoxesBoardInput.nearestAction(state, x = -0.01f, y = 0.5f))
        assertNull(DotsBoxesBoardInput.nearestAction(state, x = 0.5f, y = 1.01f))
    }

    @Test
    fun tapAtAnAmbiguousJunctionIsIgnored() {
        val state = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(2L, Pack.EASY))

        assertNull(DotsBoxesBoardInput.nearestAction(state, x = 0.0625f, y = 0.0625f))
    }

    @Test
    fun tapWithOneClearlyNearestLineSelectsIt() {
        val state = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(2L, Pack.EASY))

        assertEquals(
            DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row = 0, column = 0),
            DotsBoxesBoardInput.nearestAction(state, x = 0.125f, y = 0f)?.edge,
        )
    }
}
