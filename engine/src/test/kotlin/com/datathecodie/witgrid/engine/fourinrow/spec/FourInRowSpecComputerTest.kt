package com.datathecodie.witgrid.engine.fourinrow.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.engine.fourinrow.FourInRowMatch
import com.datathecodie.witgrid.engine.fourinrow.FourInRowState
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Computer opponent, hint and save/restore rules from plan 17.4 and the MatchEngine contract. */
class FourInRowSpecComputerTest {
    @Test
    fun expertTakesAnImmediateWin() {
        // Expected Drop(3): computer holds (0,0), (1,0), (2,0) and column 3 is empty, so dropping there
        // completes row one. The human has no four and no other winning drop.
        val state = stateAfter(listOf(6, 0, 6, 1, 5, 2, 4))
        assertEquals(MatchOutcome.ONGOING, FourInRowEngine.outcome(state))
        assertEquals(FourInRowAction.Drop(3), FourInRowEngine.computerAction(state, Pack.EXPERT))
    }

    @Test
    fun expertBlocksAnImmediateHumanWin() {
        // Expected Drop(3): human holds row one of columns 0 to 2, so column 3 wins for the human next turn.
        // The computer has no winning drop of its own, so blocking is the only good move.
        val state = stateAfter(listOf(0, 6, 1, 6, 2))
        assertEquals(FourInRowAction.Drop(3), FourInRowEngine.computerAction(state, Pack.EXPERT))
    }

    @Test
    fun computerMoveIsAlwaysALegalActionAtEveryStrength() {
        val state = stateAfter(listOf(3, 3, 4))
        for (strength in Pack.entries) {
            val action = requireNotNull(FourInRowEngine.computerAction(state, strength)) { "strength $strength" }
            assertTrue(action in FourInRowEngine.legalActions(state), "strength $strength")
        }
    }

    @Test
    fun hintIsALegalActionOnTheHumanTurnAndNullOnTheComputerTurn() {
        val humanTurn = FourInRowEngine.initialState(FourInRowMatch(3L, Pack.EASY))
        val hint = requireNotNull(FourInRowEngine.hintAction(humanTurn)) { "human turn needs a hint" }
        assertTrue(hint in FourInRowEngine.legalActions(humanTurn))

        val computerTurn = FourInRowEngine.applyAction(humanTurn, FourInRowAction.Drop(3))
        assertNull(FourInRowEngine.hintAction(computerTurn))
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        // Expected: two independently built states from seed 99 and the same moves give the same reply
        // at every strength, and repeated calls on one state agree.
        val first = stateAfter(listOf(3, 3, 4), seed = 99L, strength = Pack.HARD)
        val second = stateAfter(listOf(3, 3, 4), seed = 99L, strength = Pack.HARD)
        assertEquals(first, second)
        for (strength in Pack.entries) {
            val reply = FourInRowEngine.computerAction(first, strength)
            assertEquals(reply, FourInRowEngine.computerAction(second, strength), "strength $strength")
            assertEquals(reply, FourInRowEngine.computerAction(first, strength), "repeat at $strength")
        }
    }

    @Test
    fun stateCodecRoundTripsOpeningMidGameAndFinishedPositions() {
        val samples = listOf(
            FourInRowEngine.initialState(FourInRowMatch(5L, Pack.EXPERT)),
            stateAfter(listOf(0, 1, 2, 3, 3), seed = 5L, strength = Pack.EXPERT),
            stateAfter(listOf(0, 6, 1, 6, 2, 5, 3), seed = 5L, strength = Pack.EXPERT),
        )
        for (state in samples) {
            val encoded = FourInRowEngine.encodeState(state)
            val restored = FourInRowEngine.decodeState(encoded)
            assertEquals(state, restored)
            assertEquals(state.match, FourInRowEngine.matchOf(restored))
            assertEquals(FourInRowEngine.outcome(state), FourInRowEngine.outcome(restored))
            assertArrayEquals(encoded, FourInRowEngine.encodeState(restored))
        }
    }

    @Test
    fun decodeRejectsMalformedBytes() {
        assertThrows(Exception::class.java) { FourInRowEngine.decodeState(ByteArray(3)) }
    }

    private fun stateAfter(
        columns: List<Int>,
        seed: Long = 7L,
        strength: Pack = Pack.MEDIUM,
    ): FourInRowState {
        var state: FourInRowState = FourInRowEngine.initialState(FourInRowMatch(seed, strength))
        columns.forEach { column ->
            state = FourInRowEngine.applyAction(state, FourInRowAction.Drop(column))
        }
        return state
    }
}
