package com.datathecodie.witgrid.engine.hearts.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.hearts.HeartsAction
import com.datathecodie.witgrid.engine.hearts.HeartsEngine
import com.datathecodie.witgrid.engine.hearts.HeartsMatch
import com.datathecodie.witgrid.engine.hearts.HeartsPhase
import com.datathecodie.witgrid.engine.hearts.HeartsPlayedCard
import com.datathecodie.witgrid.engine.hearts.HeartsState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue

/** Upper bound on actions in one round, so a broken engine fails instead of hanging. */
internal const val SPEC_STEP_LIMIT = 400

/** Upper bound on rounds in one match. A standard match ends well inside this. */
internal const val MATCH_ROUND_LIMIT = 40

private const val SPEC_SEED = 1L
private const val SPEC_PLAYERS = 4
private const val SPEC_HAND_SIZE = 13

/**
 * Hand-checked deal of 52 cards, 13 per seat, seat 0 holds the 2 of clubs.
 * Ace is rank 1 in the card model. Hand-checked: every card of every suit appears once.
 */
internal val specDeal: List<List<Card>> = listOf(
    specHand("2C 5C 9C QC KC AC 3D 6D 10D JD 4S 8S 2H"),
    specHand("3C 4C 6C 7C 10C JC 2D 4D 5D 7D 9D QD 3H"),
    specHand("8C 8D AD KD 2S 3S 5S 6S 7S 9S QS 4H 5H"),
    specHand("10S JS KS AS 6H 7H 8H 9H 10H JH QH KH AH"),
)

/** Parses a card such as "10S", "QC" or "AH". */
internal fun specCard(text: String): Card {
    val suit = Suit.entries.first { it.symbol == text.last() }
    val rank = when (val rankText = text.dropLast(1)) {
        "A" -> 1
        "J" -> 11
        "Q" -> 12
        "K" -> 13
        else -> rankText.toInt()
    }
    return Card(rank, suit)
}

internal fun specHand(text: String): List<Card> = text.split(" ").map(::specCard)

/** One full suit, ace to king, for fixtures that need a hand of a single suit. */
internal fun specSuitHand(suit: Suit): List<Card> = (1..SPEC_HAND_SIZE).map { Card(it, suit) }

/** Builds a position by hand. Defaults give the opening position: seat 0 to lead the 2 of clubs. */
internal fun specState(
    phase: HeartsPhase = HeartsPhase.PLAYING,
    hands: List<List<Card>> = specDeal,
    turn: Int = 0,
    trick: List<HeartsPlayedCard> = emptyList(),
    tricksPlayed: Int = 0,
    heartsBroken: Boolean = false,
    scores: List<Int> = List(SPEC_PLAYERS) { 0 },
    round: Int = 0,
): HeartsState = HeartsState(
    match = HeartsMatch(seed = SPEC_SEED, strength = Pack.EASY),
    hands = hands,
    scores = scores,
    roundStartScores = scores,
    phase = phase,
    round = round,
    turn = turn,
    passSelections = List(SPEC_PLAYERS) { null },
    trick = trick,
    tricksPlayed = tricksPlayed,
    heartsBroken = heartsBroken,
)

/** Plays one card for the acting seat through the public engine API. */
internal fun specPlay(state: HeartsState, text: String): HeartsState =
    HeartsEngine.applyAction(state, HeartsAction.Play(specCard(text)))

/** The cards that the legal actions of a playing position would play. */
internal fun specLegalCards(state: HeartsState): List<Card> =
    HeartsEngine.legalActions(state).map { (it as HeartsAction.Play).card }

internal fun specComputer(state: HeartsState, strength: Pack): HeartsAction =
    HeartsEngine.computerAction(state, strength) ?: error("Expected a computer move")

/** Rank order for trick play: the ace is high. */
internal fun specOrder(card: Card): Int = if (card.rank == 1) 14 else card.rank

/**
 * Runs the passing phase with the computer choosing for every seat.
 * Returns the position once play has started, and for each seat the seat it sent its cards to,
 * as an offset: 1 is the next seat, 2 across, 3 the previous seat.
 */
internal fun specPassThrough(round: Int): Pair<HeartsState, Map<Int, Int>> {
    var state = specState(phase = HeartsPhase.PASSING, round = round)
    val passedBySeat = mutableMapOf<Int, List<Card>>()
    var steps = 0
    while (state.phase == HeartsPhase.PASSING) {
        check(steps++ < 16) { "Passing did not finish" }
        val seat = HeartsEngine.sideToMove(state)?.id ?: error("Passing has no side to move")
        val action = specComputer(state, Pack.EASY) as? HeartsAction.Pass ?: error("Expected a pass")
        assertNull(passedBySeat.put(seat, action.cards), "Seat $seat passed twice")
        state = HeartsEngine.applyAction(state, action)
    }
    assertEquals(HeartsPhase.PLAYING, state.phase)
    assertEquals(setOf(0, 1, 2, 3), passedBySeat.keys)
    assertTrue(passedBySeat.values.all { it.size == 3 }, "Each seat must pass three cards")
    assertTrue(state.hands.all { it.size == SPEC_HAND_SIZE }, "Every seat must hold 13 cards after passing")
    assertEquals(52, state.hands.flatten().map { it.rank to it.suit }.toSet().size)
    val offsets = passedBySeat.mapValues { (seat, cards) ->
        val receivers = state.hands.indices.filter { state.hands[it].containsAll(cards) }
        assertEquals(1, receivers.size, "Cards from seat $seat must reach exactly one seat")
        (receivers.single() - seat + SPEC_PLAYERS) % SPEC_PLAYERS
    }
    return Pair(state, offsets)
}

/**
 * Plays one round from [start] (passing included). [choose] picks the action for the seat to move.
 * Every step checks that the action is legal and that the play rules hold. Returns the first
 * position whose round number has moved on, or the completed match.
 */
internal fun specPlayRound(start: HeartsState, choose: (HeartsState, Int) -> HeartsAction): HeartsState {
    var state = start
    var steps = 0
    while (state.phase != HeartsPhase.COMPLETE && state.round == start.round) {
        check(steps++ < SPEC_STEP_LIMIT) { "Round did not finish in $SPEC_STEP_LIMIT steps" }
        val seat = HeartsEngine.sideToMove(state)?.id ?: error("A live round has no side to move")
        val legal = HeartsEngine.legalActions(state)
        val action = choose(state, seat)
        assertTrue(legal.contains(action), "Seat $seat chose an illegal action: $action")
        if (state.phase == HeartsPhase.PLAYING) assertPlayRules(state, seat, legal)
        val next = HeartsEngine.applyAction(state, action)
        if (state.phase == HeartsPhase.PLAYING && state.trick.size == 3) {
            if (next.round == state.round) {
                assertEquals(specWinnerOf(state, seat, action), next.turn, "Wrong trick winner")
            } else if (next.phase == HeartsPhase.PLAYING) {
                assertEquals(listOf(HeartsAction.Play(specCard("2C"))), HeartsEngine.legalActions(next))
            }
        }
        state = next
    }
    return state
}

private fun assertPlayRules(state: HeartsState, seat: Int, legal: List<HeartsAction>) {
    val plays = legal.map { (it as HeartsAction.Play).card }
    val hand = state.hands[seat]
    assertTrue(plays.isNotEmpty(), "A live turn must have a legal play")
    if (state.trick.isEmpty()) {
        if (state.tricksPlayed == 0) {
            assertEquals(listOf(specCard("2C")), plays, "The first trick must open with the 2 of clubs")
        } else if (!state.heartsBroken && hand.any { it.suit != Suit.HEARTS }) {
            assertTrue(plays.none { it.suit == Suit.HEARTS }, "Hearts were led before they were broken")
        }
    } else {
        val ledSuit = state.trick.first().card.suit
        if (hand.any { it.suit == ledSuit }) {
            assertTrue(plays.all { it.suit == ledSuit }, "A seat that can follow suit must follow suit")
        }
    }
}

private fun specWinnerOf(state: HeartsState, seat: Int, action: HeartsAction): Int {
    val ledSuit = state.trick.first().card.suit
    val cards = state.trick + HeartsPlayedCard(seat, (action as HeartsAction.Play).card)
    return cards.filter { it.card.suit == ledSuit }
        .maxByOrNull { specOrder(it.card) }
        ?.playerId
        ?: error("The led suit must be on the table")
}
