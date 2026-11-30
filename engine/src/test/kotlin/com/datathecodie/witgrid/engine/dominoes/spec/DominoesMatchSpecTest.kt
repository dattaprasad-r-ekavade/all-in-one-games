package com.datathecodie.witgrid.engine.dominoes.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dominoes.DominoEnd
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val MAX_STEPS = 200
private val SIMULATED_SEEDS = listOf(11L, 12L)

class DominoesMatchSpecTest {
    @Test
    fun matchHasOneHumanSeatAndOneComputerSeat() {
        val players = DominoesEngine.players(DominoesEngine.newMatch(3L, Pack.HARD))

        assertEquals(listOf(HUMAN_SEAT, COMPUTER_SEAT), players.map { it.id })
        assertEquals(listOf(true, false), players.map { it.isHuman })
    }

    @Test
    fun seededDealIsRepeatableAndStartsOngoing() {
        val match = DominoesEngine.newMatch(42L, Pack.EASY)
        val first = DominoesEngine.initialState(match)

        assertEquals(first, DominoesEngine.initialState(match))
        assertEquals(match, DominoesEngine.matchOf(first))
        assertEquals(MatchOutcome.ONGOING, DominoesEngine.outcome(first))
        assertNull(first.winnerSeat)
        assertTrue(DominoesEngine.legalActions(first).isNotEmpty())
    }

    @Test
    fun humanWinsWhenTheirLastTileGoesOut() {
        val state = fixtureState(
            human = listOf(DominoTile(2, 5)),
            computer = listOf(DominoTile(0, 0)),
            chain = singleTileChain(1, 2),
        )

        val next = DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT))

        assertEquals(MatchOutcome.WIN, DominoesEngine.outcome(next))
    }

    @Test
    fun computerWinsWhenItsLastTileGoesOutAndTheHumanLoses() {
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(2, 6)),
            chain = singleTileChain(1, 2),
            turn = COMPUTER_SEAT,
        )

        val next = DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 6), DominoEnd.RIGHT))

        assertEquals(COMPUTER_SEAT, next.winnerSeat)
        assertEquals(MatchOutcome.LOSS, DominoesEngine.outcome(next))
    }

    @Test
    fun finishedMatchHasNoSideToMoveNoLegalActionsAndRejectsEveryAction() {
        val won = DominoesEngine.applyAction(
            fixtureState(
                human = listOf(DominoTile(2, 5)),
                computer = listOf(DominoTile(0, 0)),
                chain = singleTileChain(1, 2),
            ),
            DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT),
        )

        assertNull(DominoesEngine.sideToMove(won))
        assertTrue(DominoesEngine.legalActions(won).isEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(won, DominoesAction.Draw)
        }
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(won, DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT))
        }
    }

    @Test
    fun computerRepliesWithTheOnlyLegalMoveAtEveryStrength() {
        // The computer holds 1|6, which can go only on the left end (1). Nothing else fits, so there is one legal move.
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(1, 6)),
            chain = singleTileChain(1, 2),
            boneyard = listOf(DominoTile(0, 0)),
            turn = COMPUTER_SEAT,
        )
        val expected = DominoesAction.Place(DominoTile(1, 6), DominoEnd.LEFT)

        assertEquals(listOf(expected), DominoesEngine.legalActions(state))
        for (strength in Pack.values()) {
            assertEquals(expected, DominoesEngine.computerAction(state, strength))
            assertEquals(expected, DominoesEngine.computerAction(state, strength))
        }
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        val first = DominoesEngine.initialState(DominoesEngine.newMatch(77L, Pack.HARD))
        val second = DominoesEngine.initialState(DominoesEngine.newMatch(77L, Pack.HARD))

        assertEquals(first, second)
        assertEquals(DominoesEngine.computerAction(first, Pack.HARD), DominoesEngine.computerAction(second, Pack.HARD))
    }

    @Test
    fun hintOnTheHumanTurnIsTheOnlyLegalMove() {
        val state = fixtureState(
            human = listOf(DominoTile(2, 5), DominoTile(4, 4)),
            computer = listOf(DominoTile(1, 6)),
            chain = singleTileChain(1, 2),
            boneyard = listOf(DominoTile(0, 0)),
        )
        // 2|5 is the only tile that fits (the right end, 2), and no draw is offered while a tile fits.
        val expected = DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT)

        assertEquals(listOf(expected), DominoesEngine.legalActions(state))
        assertEquals(expected, DominoesEngine.hintAction(state))
    }

    @Test
    fun hintIsNotOfferedOnTheComputerTurn() {
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(1, 6)),
            chain = singleTileChain(1, 2),
            boneyard = listOf(DominoTile(0, 0)),
            turn = COMPUTER_SEAT,
        )

        assertNull(DominoesEngine.hintAction(state))
    }

    @Test
    fun computerNeverMakesAnIllegalMoveInSeededMatchesAtEveryStrength() {
        for (strength in Pack.values()) {
            for (seed in SIMULATED_SEEDS) {
                val finished = playToEnd(seed, strength)

                assertTrue(DominoesEngine.outcome(finished) != MatchOutcome.ONGOING)
                assertNull(DominoesEngine.sideToMove(finished))
                assertTrue(DominoesEngine.legalActions(finished).isEmpty())
            }
        }
    }

    /** The human always takes the first legal action; the computer uses its own choice and must stay legal. */
    private fun playToEnd(seed: Long, strength: Pack): DominoesState {
        var state = DominoesEngine.initialState(DominoesEngine.newMatch(seed, strength))
        var steps = 0
        while (DominoesEngine.outcome(state) == MatchOutcome.ONGOING) {
            assertTrue(steps < MAX_STEPS, "seed $seed at $strength did not finish")
            steps += 1
            val mover = checkNotNull(DominoesEngine.sideToMove(state))
            val legal = DominoesEngine.legalActions(state)
            assertTrue(legal.isNotEmpty(), "seed $seed at $strength has no legal action while ongoing")
            val action = if (mover.isHuman) {
                legal.first()
            } else {
                checkNotNull(DominoesEngine.computerAction(state, strength))
            }
            assertTrue(action in legal, "seed $seed at $strength: computer chose an illegal action")
            state = DominoesEngine.applyAction(state, action)
        }
        return state
    }
}
