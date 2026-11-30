package com.datathecodie.witgrid.engine.dotsboxes

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DotsBoxesEngineTest {
    @Test
    fun strengthSetsBoardSizeAndNewMatchesAreDeterministic() {
        assertEquals(4, DotsBoxesEngine.newMatch(7L, Pack.EASY).boxRows)
        assertEquals(5, DotsBoxesEngine.newMatch(7L, Pack.MEDIUM).boxRows)
        assertEquals(5, DotsBoxesEngine.newMatch(7L, Pack.HARD).boxRows)
        assertEquals(6, DotsBoxesEngine.newMatch(7L, Pack.EXPERT).boxRows)
        assertEquals(
            DotsBoxesEngine.newMatch(7L, Pack.HARD),
            DotsBoxesEngine.newMatch(7L, Pack.HARD),
        )
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesMatch(1L, Pack.EASY, 3)
        }
    }

    @Test
    fun initialStateHasEveryLineAvailableAndHumanMovesFirst() {
        val match = DotsBoxesEngine.newMatch(11L, Pack.EASY)
        val state = DotsBoxesEngine.initialState(match)

        assertEquals("dotsboxes", DotsBoxesEngine.id)
        assertEquals(match, DotsBoxesEngine.matchOf(state))
        assertEquals(2, DotsBoxesEngine.players(match).size)
        assertTrue(DotsBoxesEngine.players(match).first().isHuman)
        assertEquals(DotsBoxesEngine.players(match).first(), DotsBoxesEngine.sideToMove(state))
        assertEquals(40, DotsBoxesEngine.legalActions(state).size)
        assertEquals(MatchOutcome.ONGOING, DotsBoxesEngine.outcome(state))
        assertEquals(
            DotsBoxesEngine.computerAction(state, Pack.EXPERT),
            DotsBoxesEngine.hintAction(state),
        )
        assertTrue(
            DotsBoxesEngine.computerAction(state, Pack.EASY)
                ?.let { it in DotsBoxesEngine.legalActions(state) } == true,
        )
        assertEquals(0, DotsBoxesEngine.score(state, playerId = 0))
        assertEquals(0, DotsBoxesEngine.score(state, playerId = 1))
        assertFalse(DotsBoxesEngine.isDrawn(state, DotsBoxesEngine.legalActions(state).first().edge))
        assertThrows(IllegalArgumentException::class.java) { DotsBoxesEngine.score(state, playerId = 2) }
    }

    @Test
    fun aCompletedBoxScoresForTheDrawerAndGrantsAnotherTurn() {
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(3L, Pack.EASY))
        val afterTop = DotsBoxesEngine.applyAction(initial, line(HORIZONTAL, 0, 0))
        val afterLeft = DotsBoxesEngine.applyAction(afterTop, line(VERTICAL, 0, 0))
        val afterBottom = DotsBoxesEngine.applyAction(afterLeft, line(HORIZONTAL, 1, 0))
        val completed = DotsBoxesEngine.applyAction(afterBottom, line(VERTICAL, 0, 1))

        assertEquals(1, DotsBoxesEngine.score(completed, playerId = 1))
        assertEquals(0, DotsBoxesEngine.score(completed, playerId = 0))
        assertEquals(4, completed.turnCount)
        assertEquals(DotsBoxesEngine.players(completed.match)[1], DotsBoxesEngine.sideToMove(completed))
        assertTrue(DotsBoxesEngine.isDrawn(completed, DotsBoxesEdge(VERTICAL, 0, 1)))
        assertFalse(DotsBoxesEngine.legalActions(completed).contains(line(VERTICAL, 0, 1)))
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(completed, line(VERTICAL, 0, 1))
        }
    }

    @Test
    fun nonScoringLineChangesTurnAndEdgesMustBeOnTheBoard() {
        val state = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(4L, Pack.EASY))
        val next = DotsBoxesEngine.applyAction(state, line(HORIZONTAL, 0, 0))

        assertEquals(DotsBoxesEngine.players(state.match)[1], DotsBoxesEngine.sideToMove(next))
        assertEquals(1, next.turnCount)
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(next, line(VERTICAL, 4, 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(next, line(HORIZONTAL, 0, 0))
        }
    }

    @Test
    fun fullPositionHasHumanPerspectiveWinLossAndDrawOutcomes() {
        val match = DotsBoxesEngine.newMatch(2L, Pack.EASY)
        val completeEdges = (1L shl 40) - 1L
        val humanWin = DotsBoxesState(match, completeEdges, List(16) { 1 }, 0, 40)
        val humanLoss = DotsBoxesState(match, completeEdges, List(16) { 2 }, 0, 40)
        val draw = DotsBoxesState(match, completeEdges, List(16) { if (it < 8) 1 else 2 }, 0, 40)

        assertEquals(MatchOutcome.WIN, DotsBoxesEngine.outcome(humanWin))
        assertEquals(MatchOutcome.LOSS, DotsBoxesEngine.outcome(humanLoss))
        assertEquals(MatchOutcome.DRAW, DotsBoxesEngine.outcome(draw))
        assertTrue(DotsBoxesEngine.legalActions(draw).isEmpty())
        assertNull(DotsBoxesEngine.sideToMove(draw))
        assertNull(DotsBoxesEngine.computerAction(draw, Pack.EXPERT))
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.applyAction(draw, line(HORIZONTAL, 0, 0))
        }
    }

    @Test
    fun versionedCodecRoundTripsStateAndRejectsMalformedSaves() {
        val initial = DotsBoxesEngine.initialState(DotsBoxesEngine.newMatch(-81L, Pack.EXPERT))
        val state = DotsBoxesEngine.applyAction(initial, line(HORIZONTAL, 0, 0))
        val bytes = DotsBoxesEngine.encodeState(state)
        val restored = DotsBoxesEngine.decodeState(bytes)

        assertEquals(state, restored)
        assertArrayEquals(bytes, DotsBoxesEngine.encodeState(restored))
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.decodeState(bytes.copyOf(5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            DotsBoxesEngine.decodeState(bytes + byteArrayOf(0))
        }
    }

    private fun line(orientation: DotsBoxesEdgeOrientation, row: Int, column: Int) =
        DrawLine(DotsBoxesEdge(orientation, row, column))

    private companion object {
        val HORIZONTAL = DotsBoxesEdgeOrientation.HORIZONTAL
        val VERTICAL = DotsBoxesEdgeOrientation.VERTICAL
    }
}
