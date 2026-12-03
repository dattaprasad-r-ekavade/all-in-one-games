package com.datathecodie.witgrid.games.spades

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesPlay
import com.datathecodie.witgrid.engine.spades.SpadesRules
import com.datathecodie.witgrid.games.GameCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpadesGameModuleTest {
    @Test
    fun seatIdsNameThePlayerPartnerAndOpponents() {
        assertEquals(SpadesSeat.YOU, SpadesBoardInput.seat(0))
        assertEquals(SpadesSeat.LEFT, SpadesBoardInput.seat(1))
        assertEquals(SpadesSeat.PARTNER, SpadesBoardInput.seat(2))
        assertEquals(SpadesSeat.RIGHT, SpadesBoardInput.seat(3))
    }

    @Test
    fun exposesCardMatchResourcesAndCoachesOnlyTheFirstEasyMatch() {
        val module = SpadesGameModule

        assertEquals("spades", module.id)
        assertEquals(GameCategory.CARDS, module.category)
        assertEquals(R.string.game_spades, module.nameResourceId)
        assertEquals(R.string.play_rules_spades, module.rulesResourceId)
        assertEquals(R.string.intro_coach_spades, module.introCoachLineResourceId)
        assertEquals(R.string.intro_coach_spades, module.levelRef(Pack.EASY, 1L).introCoachLineResourceId)
        assertNull(module.levelRef(Pack.EASY, 2L).introCoachLineResourceId)
        assertNull(module.levelRef(Pack.MEDIUM, 1L).introCoachLineResourceId)
    }

    @Test
    fun boardInputOffersLegalBidsAndKeepsHandAvailableDuringBidding() {
        val match = SpadesEngine.newMatch(seed = 714L, strength = Pack.EASY)
        val initial = SpadesEngine.initialState(match)

        assertTrue(SpadesBoardInput.isBiddingPhase(initial))
        assertEquals(13, SpadesBoardInput.displayedHand(initial).size)
        assertEquals(14, SpadesBoardInput.bidActions(initial).size)
        assertNotNull(SpadesBoardInput.actionForBid(initial, 0))

        val afterHumanBid = SpadesEngine.applyAction(initial, SpadesAction.Bid(0))
        assertTrue(SpadesBoardInput.isBiddingPhase(afterHumanBid))
        assertEquals(13, SpadesBoardInput.displayedHand(afterHumanBid).size)
        assertTrue(SpadesBoardInput.playableCards(afterHumanBid).isEmpty())

        var state = afterHumanBid
        while (state.bids.any { it == null }) {
            state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())
        }
        assertFalse(SpadesBoardInput.isBiddingPhase(state))
        val humanTurn = state.copy(turn = SpadesRules.HUMAN_SEAT, leader = SpadesRules.HUMAN_SEAT)
        val legalCards = SpadesBoardInput.playableCards(humanTurn)
        assertTrue(legalCards.isNotEmpty())
        assertNotNull(SpadesBoardInput.actionForCard(humanTurn, legalCards.first()))
    }

    @Test
    fun boardInputDisplaysTheCompletedTrickUntilTheNextLead() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(7L, Pack.EASY))
        repeat(SpadesRules.SEAT_COUNT) { state = SpadesEngine.applyAction(state, SpadesAction.Bid(2)) }
        assertTrue(SpadesBoardInput.displayedTrick(state).isEmpty())
        val plays = List(SpadesRules.SEAT_COUNT) {
            val action = SpadesEngine.legalActions(state).first() as SpadesAction.Play
            val play = SpadesPlay(state.turn, action.card)
            state = SpadesEngine.applyAction(state, action)
            play
        }
        assertTrue(state.currentTrick.isEmpty())
        assertEquals(plays, SpadesBoardInput.displayedTrick(state))

        val lead = SpadesEngine.legalActions(state).first() as SpadesAction.Play
        val newTrick = listOf(SpadesPlay(state.turn, lead.card))
        state = SpadesEngine.applyAction(state, lead)
        assertEquals(newTrick, SpadesBoardInput.displayedTrick(state))
    }

    @Test
    fun fixedLegalActionFixtureCompletesAMatch() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(seed = 92L, strength = Pack.EASY))
        var actionsApplied = 0

        while (SpadesEngine.outcome(state) == MatchOutcome.ONGOING) {
            check(actionsApplied < 1_000) { "Match did not end within 1000 actions" }
            val action = SpadesEngine.legalActions(state).first()
            state = SpadesEngine.applyAction(state, action)
            actionsApplied++
        }

        assertEquals(SpadesRules.TRICKS_PER_HAND, state.completedTricks)
        assertTrue(SpadesRules.isMatchOver(state.teamScores))
        assertTrue(actionsApplied >= 56 && actionsApplied % 56 == 0)
        assertTrue(SpadesEngine.legalActions(state).isEmpty())
    }
}
