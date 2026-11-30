package com.datathecodie.witgrid.engine.fourinrow

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FourInRowEngineTest {
    @Test
    fun createsAStableMatchAndAnEmptyHumanOpening() {
        val match = FourInRowEngine.newMatch(41L, Pack.HARD)
        assertEquals(match, FourInRowEngine.newMatch(41L, Pack.HARD))
        assertEquals("fourinrow", FourInRowEngine.id)
        val state = FourInRowEngine.initialState(match)

        assertEquals(match, FourInRowEngine.matchOf(state))
        assertEquals(42, state.cells.size)
        assertTrue(state.cells.all { it == -1 })
        assertEquals(listOf(human, computer), FourInRowEngine.players(match))
        assertEquals(human, FourInRowEngine.sideToMove(state))
        assertEquals((0..6).map { FourInRowAction.Drop(it) }, FourInRowEngine.legalActions(state))
    }

    @Test
    fun dropsTokensToTheLowestCellAndRejectsIllegalMoves() {
        val initial = FourInRowEngine.initialState(FourInRowMatch(1L, Pack.EASY))
        val once = FourInRowEngine.applyAction(initial, FourInRowAction.Drop(3))
        val twice = FourInRowEngine.applyAction(once, FourInRowAction.Drop(3))

        assertEquals(0, once.cells[3])
        assertEquals(0, twice.cells[3])
        assertEquals(1, twice.cells[3 + FourInRowEngine.COLUMNS])
        assertEquals(computer, FourInRowEngine.sideToMove(once))
        assertEquals(human, FourInRowEngine.sideToMove(twice))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(initial, FourInRowAction.Drop(-1))
        }
    }

    @Test
    fun detectsWinsInHorizontalVerticalAndBothDiagonalDirections() {
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(0, 6, 1, 6, 2, 5, 3)))
        assertEquals(MatchOutcome.LOSS, outcomeAfter(listOf(6, 0, 6, 0, 5, 0, 5, 0)))
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(6, 3, 6, 3, 6, 3, 0, 1, 1, 2, 5, 2, 2, 6, 3)))
        assertEquals(MatchOutcome.WIN, outcomeAfter(listOf(6, 0, 5, 0, 6, 0, 3, 2, 2, 1, 5, 1, 1, 6, 0)))
    }

    @Test
    fun endedMatchesHaveNoTurnOrLegalActions() {
        val state = stateAfter(listOf(0, 6, 1, 6, 2, 5, 3))
        assertEquals(MatchOutcome.WIN, FourInRowEngine.outcome(state))
        assertNull(FourInRowEngine.sideToMove(state))
        assertEquals(emptyList<FourInRowAction>(), FourInRowEngine.legalActions(state))
        assertNull(FourInRowEngine.computerAction(state, Pack.EXPERT))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.applyAction(state, FourInRowAction.Drop(4))
        }
    }

    @Test
    fun fullBoardWithoutFourIsADraw() {
        val cells = List(42) { index ->
            val column = index % FourInRowEngine.COLUMNS
            val row = index / FourInRowEngine.COLUMNS
            intArrayOf(0, 0, 1, 1)[(column + 2 * row) % 4]
        }
        val state = FourInRowState(FourInRowMatch(3L, Pack.MEDIUM), cells, human)

        assertEquals(MatchOutcome.DRAW, FourInRowEngine.outcome(state))
        assertNull(FourInRowEngine.sideToMove(state))
        assertTrue(FourInRowEngine.legalActions(state).isEmpty())
    }

    @Test
    fun stateCodecPreservesPositionAndRejectsMalformedSaves() {
        val state = stateAfter(listOf(0, 1, 4, 2))
        val encoded = FourInRowEngine.encodeState(state)
        val restored = FourInRowEngine.decodeState(encoded)

        assertEquals(state, restored)
        assertArrayEquals(encoded, FourInRowEngine.encodeState(restored))
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.decodeState(encoded.copyOf(5))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FourInRowEngine.decodeState(encoded + byteArrayOf(0))
        }
        val invalidCell = encoded.copyOf().apply { this[this.lastIndex] = 2 }
        assertThrows(IllegalArgumentException::class.java) { FourInRowEngine.decodeState(invalidCell) }
    }

    @Test
    fun computerFallbackReturnsOnlyLegalMovesAndHintIsHumanOnly() {
        val initial = FourInRowEngine.initialState(FourInRowMatch(5L, Pack.EASY))
        assertTrue(FourInRowEngine.computerAction(initial, Pack.EASY) in FourInRowEngine.legalActions(initial))
        val hint = FourInRowEngine.hintAction(initial)
        assertEquals(FourInRowEngine.computerAction(initial, Pack.EXPERT), hint)
        assertTrue(hint in FourInRowEngine.legalActions(initial))
        val computerTurn = FourInRowEngine.applyAction(initial, FourInRowAction.Drop(4))
        assertNull(FourInRowEngine.hintAction(computerTurn))
    }

    private fun outcomeAfter(columns: List<Int>): MatchOutcome =
        FourInRowEngine.outcome(stateAfter(columns))

    private fun stateAfter(columns: List<Int>): FourInRowState {
        var state = FourInRowEngine.initialState(FourInRowMatch(7L, Pack.MEDIUM))
        columns.forEach { column -> state = FourInRowEngine.applyAction(state, FourInRowAction.Drop(column)) }
        return state
    }
}

private val human = MatchPlayer(id = 0, isHuman = true)
private val computer = MatchPlayer(id = 1, isHuman = false)
