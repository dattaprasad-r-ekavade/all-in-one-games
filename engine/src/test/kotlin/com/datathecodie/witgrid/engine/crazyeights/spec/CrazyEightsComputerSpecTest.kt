package com.datathecodie.witgrid.engine.crazyeights.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val MAX_STEPS = 600

class CrazyEightsComputerSpecTest {
    @Test
    fun computerNeverPlaysAnIllegalCardAtAnyStrength() {
        // Every seat is played by the computer at the given strength, so each move is checked.
        val fullMatches = listOf(Pack.EASY to 3L, Pack.MEDIUM to 4L)
        for ((strength, seed) in fullMatches) {
            var state = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(seed, strength))
            var steps = 0
            while (true) {
                val action = CrazyEightsEngine.computerAction(state, strength) ?: break
                assertTrue(action in CrazyEightsEngine.legalActions(state), "$strength seed $seed step $steps")
                state = CrazyEightsEngine.applyAction(state, action)
                steps++
                assertTrue(steps < MAX_STEPS, "$strength seed $seed did not end")
            }
            assertNull(CrazyEightsEngine.sideToMove(state))
            assertTrue(CrazyEightsEngine.outcome(state) != MatchOutcome.ONGOING)
        }

        val shortMatches = listOf(Pack.HARD to 5L, Pack.EXPERT to 6L)
        for ((strength, seed) in shortMatches) {
            var state = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(seed, strength))
            repeat(15) { step ->
                val action = CrazyEightsEngine.computerAction(state, strength) ?: return@repeat
                assertTrue(action in CrazyEightsEngine.legalActions(state), "$strength seed $seed step $step")
                state = CrazyEightsEngine.applyAction(state, action)
            }
        }
    }

    @Test
    fun hintOnTheHumanTurnIsALegalActionAndNoHintOnAComputerTurn() {
        // Seat 0 is the human and acts first or within a few computer moves.
        var state = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(21L, Pack.HARD))
        var steps = 0
        while (CrazyEightsEngine.sideToMove(state)?.isHuman != true) {
            state = CrazyEightsEngine.applyAction(state, requireNotNull(CrazyEightsEngine.computerAction(state, Pack.EASY)))
            steps++
            assertTrue(steps < MAX_STEPS)
        }
        val hint = requireNotNull(CrazyEightsEngine.hintAction(state))
        assertTrue(hint in CrazyEightsEngine.legalActions(state))

        val computerTurn = crazyEightsState(
            humanHand = listOf(standardCard(Suit.CLUBS, 4)),
            top = standardCard(Suit.HEARTS, 9),
            activeSuit = Suit.HEARTS,
            seatOneHand = listOf(standardCard(Suit.HEARTS, 7)),
            currentPlayer = 1,
        )
        assertNull(CrazyEightsEngine.hintAction(computerTurn))
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMoveAtEveryStrength() {
        for (strength in Pack.entries) {
            val first = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(55L, strength))
            val second = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(55L, strength))

            assertEquals(
                CrazyEightsEngine.computerAction(first, strength),
                CrazyEightsEngine.computerAction(second, strength),
            )
        }
    }

    @Test
    fun codecRoundTripKeepsHiddenHandsAndTheDrawPile() {
        val match = CrazyEightsEngine.newMatch(88L, Pack.MEDIUM)
        var state = CrazyEightsEngine.initialState(match)
        repeat(6) {
            state = CrazyEightsEngine.applyAction(state, requireNotNull(CrazyEightsEngine.computerAction(state, Pack.EASY)))
        }
        assertTrue(state.stock.isNotEmpty())

        val bytes = CrazyEightsEngine.encodeState(state)
        val restored = CrazyEightsEngine.decodeState(bytes)

        assertEquals(state, restored)
        assertEquals(state.hands, restored.hands)
        assertEquals(state.stock, restored.stock)
        assertEquals(state.discard, restored.discard)
        assertEquals(match, CrazyEightsEngine.matchOf(restored))
        assertArrayEquals(bytes, CrazyEightsEngine.encodeState(restored))
        assertEquals(
            CrazyEightsEngine.computerAction(state, Pack.EASY),
            CrazyEightsEngine.computerAction(restored, Pack.EASY),
        )
    }

    @Test
    fun codecRejectsMalformedData() {
        // Plan 17.4 does not name the exception; IllegalArgumentException matches the engine's other rejections.
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.decodeState(ByteArray(0))
        }
    }
}
