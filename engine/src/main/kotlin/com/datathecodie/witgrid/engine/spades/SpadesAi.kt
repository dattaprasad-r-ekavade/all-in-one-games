package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.DeterminisedMonteCarlo
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object SpadesAi {
    private val search = DeterminisedMonteCarlo<SpadesMatch, SpadesState, SpadesAction>(
        engine = SpadesEngine,
        determinise = ::determinise,
        terminalOutcome = ::outcomeFor,
        stepCap = ::remainingActions,
        estimate = ::estimate,
    )

    /** Uses the match seed and action count, so the same saved position always gets the same move. */
    fun chooseAction(state: SpadesState, pack: Pack): SpadesAction? {
        val strength = AiStrength.forPack(pack)
        if (state.bids.any { it == null }) {
            val legalBids = SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Bid>()
            if (legalBids.isEmpty()) return null
            val estimated = estimatedBid(state.hands[state.turn])
                .coerceIn(legalBids.minOf { it.tricks }, legalBids.maxOf { it.tricks })
            val rng = SplitMix64(seedFor(state))
            val selected = if (strength.weakerMovePercent > 0 && rng.nextInt(100) < strength.weakerMovePercent) {
                val direction = if (rng.nextInt(2) == 0) -1 else 1
                (estimated + direction).coerceIn(legalBids.minOf { it.tricks }, legalBids.maxOf { it.tricks })
            } else {
                estimated
            }
            return legalBids.firstOrNull { it.tricks == selected }
        }
        return search.chooseAction(state, strength, seedFor(state))
    }

    internal fun determinise(
        state: SpadesState,
        player: MatchPlayer,
        rng: SplitMix64,
    ): SpadesState {
        require(player.id in state.hands.indices)
        require(state.turn == player.id)

        val currentHand = state.hands[player.id]
        val knownKeys = (currentHand + state.currentTrick.map { it.card } + playedCards(state))
            .map { it.suit to it.rank }
            .toSet()
        val unseen = Deck.standard()
            .filterNot { (it.suit to it.rank) in knownKeys }
            .map { it.withFaceUp(true) }
            .toMutableList()
        shuffle(unseen, rng)

        var nextCard = 0
        val sampledHands = state.hands.indices.map { seat ->
            if (seat == player.id) {
                currentHand
            } else {
                val handSize = state.hands[seat].size
                check(nextCard + handSize <= unseen.size)
                val hand = unseen.subList(nextCard, nextCard + handSize).toList()
                nextCard += handSize
                hand
            }
        }
        check(nextCard == unseen.size)
        return state.copy(hands = sampledHands)
    }

    internal fun outcomeFor(state: SpadesState, player: MatchPlayer): MatchOutcome {
        if (state.completedTricks < SpadesRules.TRICKS_PER_HAND) return MatchOutcome.ONGOING
        require(player.id in 0 until SpadesRules.SEAT_COUNT)
        val team = player.id % 2
        return when {
            state.teamScores[team] > state.teamScores[1 - team] -> MatchOutcome.WIN
            state.teamScores[team] < state.teamScores[1 - team] -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    internal fun seedFor(state: SpadesState): Long {
        val completedBids = state.bids.count { it != null }
        val playedCards = state.completedTricks * SpadesRules.SEAT_COUNT + state.currentTrick.size
        val actionCount = completedBids + playedCards
        return state.match.seed xor (actionCount.toLong() * SEED_STEP)
    }

    private fun remainingActions(state: SpadesState, player: MatchPlayer): Int {
        require(player.id in 0 until SpadesRules.SEAT_COUNT)
        val bidsRemaining = state.bids.count { it == null }
        return bidsRemaining + state.hands.sumOf { it.size }
    }

    private fun estimate(state: SpadesState, player: MatchPlayer): Int {
        val projectedTricks = projectedTricks(state)
        val projectedBids = state.bids.mapIndexed { seat, bid -> bid ?: estimatedBid(state.hands[seat]) }
        val scores = SpadesRules.scoreHand(projectedBids, projectedTricks)
        val team = player.id % 2
        return ((scores[team] - scores[1 - team]) / SCORE_SCALE).coerceIn(-100, 100)
    }

    private fun projectedTricks(state: SpadesState): List<Int> {
        val remainingTricks = SpadesRules.TRICKS_PER_HAND - state.completedTricks
        if (remainingTricks == 0) return state.tricksWon

        val weights = state.hands.map(::handStrength)
        val totalWeight = weights.sum()
        check(totalWeight > 0)
        val allocations = weights.map { remainingTricks * it / totalWeight }.toMutableList()
        var unallocated = remainingTricks - allocations.sum()
        val remainderOrder = weights.indices.sortedWith(
            compareByDescending<Int> { (remainingTricks * weights[it]) % totalWeight }
                .thenBy { it },
        )
        for (seat in remainderOrder) {
            if (unallocated == 0) break
            allocations[seat]++
            unallocated--
        }
        return state.tricksWon.indices.map { seat -> state.tricksWon[seat] + allocations[seat] }
    }

    internal fun handStrength(hand: List<Card>): Int {
        val suitCounts = Suit.entries.associateWith { suit -> hand.count { it.suit == suit } }
        val highCardPoints = hand.sumOf { card ->
            val cardStrength = SpadesRules.strength(card)
            val rankValue = when (cardStrength) {
                14 -> 8
                13 -> 6
                12 -> 4
                11 -> 2
                10 -> 1
                else -> 0
            }
            rankValue + if (card.suit == Suit.SPADES && cardStrength >= 10) 2 else 0
        }
        val longSuitPoints = suitCounts.values.sumOf { maxOf(0, it - 3) }
        return 1 + highCardPoints + longSuitPoints * 2
    }

    internal fun estimatedBid(hand: List<Card>): Int {
        val highCardPoints = hand.sumOf { card ->
            val cardStrength = SpadesRules.strength(card)
            when (cardStrength) {
                14 -> 6
                13 -> 5
                12 -> 3
                11 -> 2
                10 -> 1
                else -> 0
            } + if (card.suit == Suit.SPADES && cardStrength >= 10) 1 else 0
        }
        val spadeLengthPoints = maxOf(0, hand.count { it.suit == Suit.SPADES } - 2) * 3
        return ((highCardPoints + spadeLengthPoints + 2) / BID_POINT_SCALE)
            .coerceIn(0, SpadesRules.TRICKS_PER_HAND)
    }

    private fun playedCards(state: SpadesState): List<Card> {
        val remainingKeys = (state.hands.flatten() + state.currentTrick.map { it.card })
            .map { it.suit to it.rank }
            .toSet()
        return Deck.standard().filterNot { (it.suit to it.rank) in remainingKeys }
    }

    private fun shuffle(cards: MutableList<Card>, rng: SplitMix64) {
        for (index in cards.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = cards[index]
            cards[index] = cards[other]
            cards[other] = temporary
        }
    }

    private const val SCORE_SCALE = 2
    private const val BID_POINT_SCALE = 4
    private const val SEED_STEP = -7046029254386353131L
}
