package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LudoEngineTest {
    @Test
    fun startsWithFourSeatsAndRequiresSixToLeaveTheYard() {
        val match = LudoEngine.newMatch(41L, Pack.MEDIUM)
        val initial = LudoEngine.initialState(match)

        assertEquals("ludo", LudoEngine.id)
        assertEquals(4, LudoEngine.players(match).size)
        assertTrue(LudoEngine.players(match).first().isHuman)
        assertTrue(LudoEngine.players(match).drop(1).none { it.isHuman })
        assertEquals(listOf(LudoAction.Roll), LudoEngine.legalActions(initial))
        assertEquals(LudoAction.Roll, LudoEngine.computerAction(initial, Pack.EASY))
        assertEquals(LudoAction.Roll, LudoEngine.hintAction(initial))
        assertEquals(MatchOutcome.ONGOING, LudoEngine.outcome(initial))

        val rolled = LudoEngine.applyAction(initial, LudoAction.Roll)
        assertEquals(1, rolled.diceRollCount)
        if (rolled.pendingRoll == null) {
            assertEquals(1, rolled.currentPlayer)
            assertEquals(listOf(LudoAction.Roll), LudoEngine.legalActions(rolled))
        } else {
            assertTrue(checkNotNull(rolled.pendingRoll) in 1..6)
            assertEquals(0, rolled.currentPlayer)
            assertEquals((0..3).map(LudoAction::MoveToken), LudoEngine.legalActions(rolled))
        }
    }

    @Test
    fun sixLaunchesTokenAndKeepsTheTurn() {
        val state = state(
            progress = listOf(listOf(-1, -1, -1, -1), List(4) { -1 }, List(4) { -1 }, List(4) { -1 }),
            roll = 6,
        )

        val moved = LudoEngine.applyAction(state, LudoAction.MoveToken(2))

        assertEquals(0, moved.tokenProgress[0][2])
        assertEquals(0, moved.currentPlayer)
        assertNull(moved.pendingRoll)
        assertEquals(listOf(LudoAction.Roll), LudoEngine.legalActions(moved))
    }

    @Test
    fun landingOnAnUnsafeOpponentTokenCapturesItAndWinsAnExtraRoll() {
        val state = state(
            progress = listOf(listOf(0, -1, -1, -1), listOf(41, -1, -1, -1), List(4) { -1 }, List(4) { -1 }),
            roll = 2,
        )

        val moved = LudoEngine.applyAction(state, LudoAction.MoveToken(0))

        assertEquals(2, moved.tokenProgress[0][0])
        assertEquals(-1, moved.tokenProgress[1][0])
        assertEquals(0, moved.currentPlayer)
        assertEquals(MatchOutcome.ONGOING, LudoEngine.outcome(moved))
    }

    @Test
    fun safeStartingSquareDoesNotCapture() {
        val state = state(
            progress = listOf(listOf(12, -1, -1, -1), listOf(0, -1, -1, -1), List(4) { -1 }, List(4) { -1 }),
            roll = 1,
        )

        val moved = LudoEngine.applyAction(state, LudoAction.MoveToken(0))

        assertEquals(0, moved.tokenProgress[1][0])
        assertEquals(1, moved.currentPlayer)
    }

    @Test
    fun exactFinishEndsTheMatchFromTheHumanPerspective() {
        val state = state(
            progress = listOf(listOf(56, 57, 57, 57), List(4) { -1 }, List(4) { -1 }, List(4) { -1 }),
            roll = 1,
        )

        val won = LudoEngine.applyAction(state, LudoAction.MoveToken(0))

        assertEquals(0, won.winner)
        assertEquals(MatchOutcome.WIN, LudoEngine.outcome(won))
        assertTrue(LudoEngine.legalActions(won).isEmpty())
        assertNull(LudoEngine.sideToMove(won))
        assertNull(LudoEngine.computerAction(won, Pack.EXPERT))
    }

    @Test
    fun aComputerFinishingFirstIsALossForTheHuman() {
        val progress = listOf(
            List(4) { -1 },
            List(4) { 57 },
            List(4) { -1 },
            List(4) { -1 },
        )
        val finished = LudoState(
            match = LudoMatch(seed = 91L, strength = Pack.HARD),
            tokenProgress = progress,
            currentPlayer = 1,
            diceRollCount = 1,
            pendingRoll = null,
            winner = 1,
        )

        assertEquals(MatchOutcome.LOSS, LudoEngine.outcome(finished))
        assertNull(LudoEngine.sideToMove(finished))
        assertTrue(LudoEngine.legalActions(finished).isEmpty())
    }

    @Test
    fun codecPreservesPositionAndResumesTheSameDiceStream() {
        val original = state(
            progress = listOf(listOf(9, -1, -1, -1), List(4) { -1 }, List(4) { -1 }, List(4) { -1 }),
            roll = 4,
            diceRollCount = 3,
        )
        val bytes = LudoEngine.encodeState(original)
        val restored = LudoEngine.decodeState(bytes)

        assertEquals(original, restored)
        assertEquals(original.match, LudoEngine.matchOf(restored))
        assertArrayEquals(bytes, LudoEngine.encodeState(restored))
        val cleared = original.copy(pendingRoll = null)
        assertEquals(
            LudoEngine.applyAction(cleared, LudoAction.Roll),
            LudoEngine.applyAction(LudoEngine.decodeState(LudoEngine.encodeState(cleared)), LudoAction.Roll),
        )
    }

    @Test
    fun illegalActionsAndMalformedStatesAreRejected() {
        val initial = LudoEngine.initialState(LudoEngine.newMatch(5L, Pack.EASY))
        assertThrows(IllegalArgumentException::class.java) {
            LudoEngine.applyAction(initial, LudoAction.MoveToken(0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            LudoState(
                match = initial.match,
                tokenProgress = initial.tokenProgress,
                currentPlayer = 4,
                diceRollCount = 0,
                pendingRoll = null,
                winner = null,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            LudoEngine.decodeState(LudoEngine.encodeState(initial).copyOf(7))
        }
    }

    private fun state(
        progress: List<List<Int>>,
        roll: Int,
        diceRollCount: Int = 1,
    ): LudoState = LudoState(
        match = LudoMatch(seed = 91L, strength = Pack.HARD),
        tokenProgress = progress,
        currentPlayer = 0,
        diceRollCount = diceRollCount,
        pendingRoll = roll,
        winner = null,
    )
}
