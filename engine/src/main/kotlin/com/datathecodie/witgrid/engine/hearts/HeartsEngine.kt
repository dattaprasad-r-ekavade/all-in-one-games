package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

object HeartsEngine : MatchEngine<HeartsMatch, HeartsState, HeartsAction> {
    override val id: String = "hearts"
    private val seats = (0 until HeartsRules.PLAYER_COUNT).map { MatchPlayer(it, it == 0) }

    override fun newMatch(seed: Long, strength: Pack): HeartsMatch = HeartsMatch(seed, strength)

    override fun initialState(match: HeartsMatch): HeartsState = newRound(match, round = 0, scores = List(4) { 0 })

    override fun matchOf(state: HeartsState): HeartsMatch = state.match

    override fun players(match: HeartsMatch): List<MatchPlayer> = seats

    override fun sideToMove(state: HeartsState): MatchPlayer? =
        if (state.phase == HeartsPhase.COMPLETE) null else seats[state.turn]

    override fun legalActions(state: HeartsState): List<HeartsAction> = HeartsRules.legalActions(state)

    override fun applyAction(state: HeartsState, action: HeartsAction): HeartsState {
        require(state.phase != HeartsPhase.COMPLETE) { "Match has ended" }
        require(action in legalActions(state)) { "Illegal Hearts action: $action" }
        return when (action) {
            is HeartsAction.Pass -> applyPass(state, action.cards)
            is HeartsAction.Play -> applyPlay(state, action.card)
        }
    }

    override fun outcome(state: HeartsState): MatchOutcome {
        if (state.phase != HeartsPhase.COMPLETE) return MatchOutcome.ONGOING
        val lowest = state.scores.minOrNull() ?: return MatchOutcome.DRAW
        val winners = state.scores.indices.filter { state.scores[it] == lowest }
        return when {
            winners.size != 1 -> MatchOutcome.DRAW
            winners.single() == 0 -> MatchOutcome.WIN
            else -> MatchOutcome.LOSS
        }
    }

    /** x1 keeps a deterministic legal fallback; x2 replaces it with the seeded Monte Carlo AI. */
    override fun computerAction(state: HeartsState, strength: Pack): HeartsAction? {
        if (sideToMove(state) == null) return null
        val actions = legalActions(state)
        if (state.phase == HeartsPhase.PASSING) {
            val pass = actions.filterIsInstance<HeartsAction.Pass>()
                .maxByOrNull { action -> action.cards.sumOf { card -> card.rank + if (HeartsRules.isPointCard(card)) 20 else 0 } }
            return pass
        }
        return actions.firstOrNull()
    }

    override fun encodeState(state: HeartsState): ByteArray = HeartsStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): HeartsState = HeartsStateCodec.decode(bytes)

    private fun applyPass(state: HeartsState, cards: List<Card>): HeartsState {
        if (state.round % 4 == 3) return beginPlay(state.copy(phase = HeartsPhase.PLAYING, passSelections = List(4) { null }))
        val selections = state.passSelections.toMutableList().also { it[state.turn] = cards }
        val nextSeat = (state.turn + 1) % HeartsRules.PLAYER_COUNT
        if (selections.any { it == null }) return state.copy(passSelections = selections, turn = nextSeat)

        val hands = state.hands.map { it.toMutableList() }
        for (seat in 0 until HeartsRules.PLAYER_COUNT) {
            val selected = selections[seat] ?: error("Missing pass selection")
            selected.forEach { card -> check(hands[seat].remove(card)) }
        }
        for (seat in 0 until HeartsRules.PLAYER_COUNT) {
            val target = HeartsRules.passingTarget(seat, state.round)
            hands[target].addAll(selections[seat] ?: emptyList())
        }
        return beginPlay(state.copy(hands = hands.map { it.sortedWith(cardOrder) }, phase = HeartsPhase.PLAYING,
            passSelections = List(4) { null }, turn = 0))
    }

    private fun beginPlay(state: HeartsState): HeartsState {
        val firstPlayer = state.hands.indexOfFirst { hand -> hand.any { it.rank == 2 && it.suit == Suit.CLUBS } }
        check(firstPlayer >= 0)
        return state.copy(phase = HeartsPhase.PLAYING, turn = firstPlayer, trick = emptyList())
    }

    private fun applyPlay(state: HeartsState, card: Card): HeartsState {
        val hands = state.hands.map { it.toMutableList() }
        check(hands[state.turn].remove(card))
        val trick = state.trick + HeartsPlayedCard(state.turn, card)
        val isHeartsBroken = state.heartsBroken || card.suit == Suit.HEARTS
        if (trick.size < HeartsRules.PLAYER_COUNT) {
            return state.copy(hands = hands.map { it.toList() }, trick = trick,
                turn = (state.turn + 1) % HeartsRules.PLAYER_COUNT, heartsBroken = isHeartsBroken)
        }

        val leadSuit = trick.first().card.suit
        val winner = trick.filter { it.card.suit == leadSuit }.maxBy { it.card.rank }.playerId
        val roundPoints = HeartsRules.points(trick.map { it.card })
        val completedTricks = state.tricksPlayed + 1
        val nextScores = state.scores.toMutableList()
        // Points are assigned immediately; a moon is settled when the last trick is complete.
        nextScores[winner] += roundPoints
        val nextState = state.copy(hands = hands.map { it.toList() }, scores = nextScores,
            trick = emptyList(), turn = winner, tricksPlayed = completedTricks, heartsBroken = isHeartsBroken)
        if (completedTricks < HeartsRules.CARDS_PER_HAND) return nextState

        val roundScores = nextScores.toMutableList()
        val roundPointsSum = roundScores.sum() - state.roundStartScores.sum()
        if (roundPointsSum == 26) {
            val shooter = roundScores.indices.firstOrNull { roundScores[it] - state.roundStartScores[it] == 26 }
            if (shooter != null) {
                for (seat in roundScores.indices) {
                    roundScores[seat] = state.roundStartScores[seat] + if (seat == shooter) 0 else 26
                }
            }
        }
        if (roundScores.any { it >= HeartsRules.POINTS_TO_END }) {
            return nextState.copy(scores = roundScores, phase = HeartsPhase.COMPLETE)
        }
        return newRound(state.match, state.round + 1, roundScores)
    }

    private fun newRound(match: HeartsMatch, round: Int, scores: List<Int>): HeartsState {
        val rng = SplitMix64(match.seed + round.toLong())
        val deck = Deck.shuffled(rng)
        val hands = List(HeartsRules.PLAYER_COUNT) { mutableListOf<Card>() }
        deck.forEachIndexed { index, card -> hands[index % HeartsRules.PLAYER_COUNT].add(card) }
        val orderedHands = hands.map { hand -> hand.sortedWith(cardOrder) }
        val state = HeartsState(match, orderedHands, scores, scores, HeartsPhase.PASSING, round, 0,
            List(HeartsRules.PLAYER_COUNT) { null }, emptyList(), 0, false)
        return if (round % 4 == 3) beginPlay(state.copy(phase = HeartsPhase.PLAYING)) else state
    }

    private val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })
}
