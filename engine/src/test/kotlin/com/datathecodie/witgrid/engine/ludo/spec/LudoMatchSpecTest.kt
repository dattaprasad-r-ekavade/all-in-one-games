package com.datathecodie.witgrid.engine.ludo.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoEngine
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.HOME
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.SEAT_COUNT
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.YARD
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.state
import com.datathecodie.witgrid.engine.ludo.spec.LudoSpecFixtures.withSeat
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Hand-made Ludo match checks: seats, outcome, end of match, computer and hint actions,
 * seeded determinism and the save format.
 */
class LudoMatchSpecTest {
    @Test
    fun fourSeatsWithExactlyOneHumanAndUniqueIds() {
        // Plan 17.4: 4 players, with 3 computer players.
        val match = LudoEngine.newMatch(9L, Pack.EXPERT)

        val seats = LudoEngine.players(match)

        assertEquals(SEAT_COUNT, seats.size)
        assertEquals(1, seats.count { it.isHuman })
        assertEquals(SEAT_COUNT, seats.map { it.id }.toSet().size)
        assertEquals("ludo", LudoEngine.id)
        assertEquals(match, LudoEngine.matchOf(LudoEngine.initialState(match)))
    }

    @Test
    fun ongoingAtStartAndOutcomeFromTheHumanSide() {
        val match = LudoEngine.newMatch(9L, Pack.EASY)
        val humanSeat = LudoEngine.players(match).indexOfFirst { it.isHuman }
        val computerSeat = (humanSeat + 1) % SEAT_COUNT

        val humanWon = state(winnerProgress(humanSeat), winner = humanSeat)
        val computerWon = state(winnerProgress(computerSeat), winner = computerSeat)

        assertEquals(MatchOutcome.ONGOING, LudoEngine.outcome(LudoEngine.initialState(match)))
        assertEquals(MatchOutcome.WIN, LudoEngine.outcome(humanWon))
        assertEquals(MatchOutcome.LOSS, LudoEngine.outcome(computerWon))
    }

    @Test
    fun endedMatchHasNoActionsNoSeatAndNoAdvice() {
        // Plan 17.4: after the match, legal actions are empty; the match has no side to move.
        val match = LudoEngine.newMatch(9L, Pack.EXPERT)
        val humanSeat = LudoEngine.players(match).indexOfFirst { it.isHuman }
        val ended = state(winnerProgress(humanSeat), winner = humanSeat, strength = Pack.EXPERT, seed = 9L)

        assertTrue(LudoEngine.legalActions(ended).isEmpty())
        assertNull(LudoEngine.sideToMove(ended))
        assertNull(LudoEngine.computerAction(ended, Pack.EXPERT))
        assertNull(LudoEngine.hintAction(ended))
    }

    @Test
    fun computerNeverMakesAnIllegalMoveInSeededGames() {
        // Each seat that is not human must have a non-null legal choice every time it moves.
        // Human turns use the first legal action. Two seeds, capped at 600 decisions each.
        for (seed in listOf(3L, 17L)) {
            val match = LudoEngine.newMatch(seed, Pack.EASY)
            val humanSeat = LudoEngine.players(match).indexOfFirst { it.isHuman }
            val computerSeatsActed = mutableSetOf<Int>()
            var state = LudoEngine.initialState(match)
            var steps = 0

            while (LudoEngine.outcome(state) == MatchOutcome.ONGOING && steps < 600) {
                val seat = LudoEngine.sideToMove(state)
                assertNotNull(seat)
                val legal = LudoEngine.legalActions(state)
                assertTrue(legal.isNotEmpty())
                val action: LudoAction = if (checkNotNull(seat).isHuman) {
                    legal.first()
                } else {
                    computerSeatsActed.add(state.currentPlayer)
                    val chosen: LudoAction = checkNotNull(LudoEngine.computerAction(state, Pack.EASY))
                    assertTrue(chosen in legal, "computer chose an illegal action at step $steps")
                    chosen
                }
                state = LudoEngine.applyAction(state, action)
                steps++
            }

            assertEquals((0 until SEAT_COUNT).filter { it != humanSeat }.toSet(), computerSeatsActed)
        }
    }

    @Test
    fun hintOnTheHumanTurnIsALegalAction() {
        val match = LudoEngine.newMatch(5L, Pack.MEDIUM)
        val humanSeat = LudoEngine.players(match).indexOfFirst { it.isHuman }
        val humanSixTurn = state(withSeat(humanSeat, listOf(YARD, YARD, YARD, YARD)), roll = 6, current = humanSeat, strength = Pack.MEDIUM, seed = 5L)
        val humanFourTurn = state(withSeat(humanSeat, listOf(10, YARD, YARD, YARD)), roll = 4, current = humanSeat, strength = Pack.MEDIUM, seed = 5L)

        // Only one token can move on a four, so the hint is that move.
        assertEquals(LudoAction.MoveToken(0), LudoEngine.hintAction(humanFourTurn))
        // On a six every yard token is legal; the hint must be one of them.
        val hint: LudoAction = checkNotNull(LudoEngine.hintAction(humanSixTurn))
        assertTrue(hint in LudoEngine.legalActions(humanSixTurn))
    }

    @Test
    fun hintIsNullOnAComputerTurn() {
        val match = LudoEngine.newMatch(5L, Pack.MEDIUM)
        val humanSeat = LudoEngine.players(match).indexOfFirst { it.isHuman }
        val computerSeat = (humanSeat + 1) % SEAT_COUNT
        val computerTurn = state(withSeat(computerSeat, listOf(10, YARD, YARD, YARD)), roll = 4, current = computerSeat, strength = Pack.MEDIUM, seed = 5L)

        assertNull(LudoEngine.hintAction(computerTurn))
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        val match = LudoEngine.newMatch(21L, Pack.MEDIUM)
        val humanSeat = LudoEngine.players(match).indexOfFirst { it.isHuman }
        val computerSeat = (humanSeat + 1) % SEAT_COUNT
        fun position() = state(
            withSeat(computerSeat, listOf(10, 20, YARD, YARD)),
            roll = 6,
            current = computerSeat,
            strength = Pack.MEDIUM,
            seed = 21L,
        )

        val first: LudoAction = checkNotNull(LudoEngine.computerAction(position(), Pack.MEDIUM))
        val second = LudoEngine.computerAction(position(), Pack.MEDIUM)

        assertEquals(first, second)
        assertTrue(first in LudoEngine.legalActions(position()))
    }

    @Test
    fun stateCodecRoundTripsIncludingDiceProgress() {
        // Play a few decisions so the saved state carries the dice progress.
        var saved = LudoEngine.initialState(LudoMatch(8L, Pack.HARD))
        repeat(12) {
            if (LudoEngine.outcome(saved) == MatchOutcome.ONGOING) {
                saved = LudoEngine.applyAction(saved, LudoEngine.legalActions(saved).first())
            }
        }

        val bytes = LudoEngine.encodeState(saved)
        val decoded = LudoEngine.decodeState(bytes)

        assertEquals(saved, decoded)
        assertArrayEquals(bytes, LudoEngine.encodeState(decoded))
        // The next dice roll from the restored state must match the one from the live state.
        if (LudoEngine.outcome(saved) == MatchOutcome.ONGOING) {
            val action = LudoEngine.legalActions(saved).first()
            assertEquals(LudoEngine.applyAction(saved, action), LudoEngine.applyAction(decoded, action))
        }
    }

    @Test
    fun codecRejectsMalformedBytes() {
        assertThrows(Exception::class.java) {
            LudoEngine.decodeState(ByteArray(4) { 7 })
        }
    }

    /** One seat holds four tokens at home; the other seats are in the yard. */
    private fun winnerProgress(winnerSeat: Int): List<List<Int>> =
        withSeat(winnerSeat, listOf(HOME, HOME, HOME, HOME))
}
