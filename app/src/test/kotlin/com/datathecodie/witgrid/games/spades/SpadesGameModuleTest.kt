package com.datathecodie.witgrid.games.spades

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesGameModuleTest {
    @Test
    fun boardInputOffersLegalBidsAndCards() {
        val match = SpadesEngine.newMatch(seed = 714L, strength = Pack.EASY)
        val initial = SpadesEngine.initialState(match)

        assertEquals(14, SpadesBoardInput.bidActions(initial).size)
        assertNotNull(SpadesBoardInput.actionForBid(initial, 0))

        val afterHumanBid = SpadesEngine.applyAction(initial, SpadesAction.Bid(0))
        assertTrue(SpadesBoardInput.playableCards(afterHumanBid).isEmpty())
        var state = afterHumanBid
        while (state.bids.any { it == null }) {
            state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())
        }
        val humanTurn = state.copy(turn = SpadesRules.HUMAN_SEAT, leader = SpadesRules.HUMAN_SEAT)
        val legalCards = SpadesBoardInput.playableCards(humanTurn)
        assertTrue(legalCards.isNotEmpty())
        assertNotNull(SpadesBoardInput.actionForCard(humanTurn, legalCards.first()))
    }

    @Test
    fun fixedLegalActionFixtureCompletesAHand() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(seed = 92L, strength = Pack.EASY))
        var actionsApplied = 0

        while (SpadesEngine.outcome(state) == MatchOutcome.ONGOING) {
            val action = SpadesEngine.legalActions(state).first()
            state = SpadesEngine.applyAction(state, action)
            actionsApplied++
        }

        assertEquals(SpadesRules.TRICKS_PER_HAND, state.completedTricks)
        assertEquals(56, actionsApplied)
        assertTrue(SpadesEngine.legalActions(state).isEmpty())
    }
}
