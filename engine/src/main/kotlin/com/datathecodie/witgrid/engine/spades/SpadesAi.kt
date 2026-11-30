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
    private val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })

    private val search = DeterminisedMonteCarlo<SpadesMatch, SpadesState, SpadesAction>(
        engine = SpadesEngine,
        determinise = ::determinise,
        terminalOutcome = ::outcomeFor,
        stepCap = ::remainingActions,
        estimate = ::estimate,
        applyAction = ::applyPlayoutAction,
    )

    /** Uses the match seed and action count, so the same saved position always gets the same move. */
    fun chooseAction(state: SpadesState, pack: Pack): SpadesAction? {
        if (SpadesEngine.outcome(state) != MatchOutcome.ONGOING) return null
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

    internal fun applyPlayoutAction(state: SpadesState, action: SpadesAction, rng: SplitMix64): SpadesState {
        val next = SpadesEngine.applyAction(state, action)
        // Stop at a nonterminal hand boundary so rollouts never inspect undealt next-hand cards.
        if (next.handNumber > state.handNumber) {
            return next.copy(
                hands = List(SpadesRules.SEAT_COUNT) { emptyList() },
                bids = List(SpadesRules.SEAT_COUNT) { 0 },
                tricksWon = List(SpadesRules.SEAT_COUNT) { 0 },
                currentTrick = emptyList(),
                completedTricks = 0,
                voidSuits = List(SpadesRules.SEAT_COUNT) { emptySet() },
            )
        }
        return next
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
            .sortedWith(cardOrder)
            .toMutableList()
        shuffle(unseen, rng)

        val voids = effectiveVoidSuits(state)
        val otherSeats = state.hands.indices.filter { it != player.id }
        val sampledBySeat = dealRespectingVoids(
            unseen = unseen,
            otherSeats = otherSeats,
            handSizes = state.hands.map { it.size },
            voids = voids,
            rng = rng,
        )
        val sampledHands = state.hands.indices.map { seat ->
            if (seat == player.id) currentHand else sampledBySeat.getValue(seat)
        }
        return state.copy(hands = sampledHands, voidSuits = voids)
    }

    internal fun effectiveVoidSuits(state: SpadesState): List<Set<Suit>> {
        val result = state.voidSuits.map { it.toMutableSet() }
        val leadSuit = state.currentTrick.firstOrNull()?.card?.suit
        if (leadSuit != null) {
            for (index in 1 until state.currentTrick.size) {
                val play = state.currentTrick[index]
                if (play.card.suit != leadSuit) {
                    result[play.seat].add(leadSuit)
                }
            }
        }
        return result.map { it.toSet() }
    }

    internal fun outcomeFor(state: SpadesState, player: MatchPlayer): MatchOutcome =
        SpadesRules.outcomeFor(state, player.id)

    internal fun seedFor(state: SpadesState): Long {
        val completedBids = state.bids.count { it != null }
        val playedCards = state.completedTricks * SpadesRules.SEAT_COUNT + state.currentTrick.size
        val actionCount = state.handNumber.toLong() * ACTIONS_PER_HAND + completedBids + playedCards
        return state.match.seed xor (actionCount * SEED_STEP)
    }

    private fun remainingActions(state: SpadesState, player: MatchPlayer): Int {
        require(player.id in 0 until SpadesRules.SEAT_COUNT)
        val bidsRemaining = state.bids.count { it == null }
        return (bidsRemaining + state.hands.sumOf { it.size }).coerceAtLeast(1)
    }

    internal fun estimate(state: SpadesState, player: MatchPlayer): Int {
        val team = player.id % 2
        val (projectedScores, projectedBags) = if (state.hands.all { it.isEmpty() }) {
            state.teamScores to state.teamBags
        } else {
            val projectedTricks = projectedTricks(state)
            val projectedBids = state.bids.mapIndexed { seat, bid -> bid ?: estimatedBid(state.hands[seat]) }
            val result = SpadesRules.applyHandScores(
                currentScores = state.teamScores,
                currentBags = state.teamBags,
                bids = projectedBids,
                tricksWon = projectedTricks,
            )
            result.teamScores to result.teamBags
        }
        if (SpadesRules.isMatchOver(projectedScores)) {
            return if (projectedScores[team] > projectedScores[1 - team]) {
                PROJECTED_WIN_SCORE
            } else {
                -PROJECTED_WIN_SCORE
            }
        }
        val ownValue = projectedScores[team] - projectedBags[team] * BAG_PENALTY_WEIGHT
        val opponentValue = projectedScores[1 - team] - projectedBags[1 - team] * BAG_PENALTY_WEIGHT
        return ((ownValue - opponentValue) / SCORE_SCALE).coerceIn(-ESTIMATE_LIMIT, ESTIMATE_LIMIT)
    }

    private fun dealRespectingVoids(
        unseen: List<Card>,
        otherSeats: List<Int>,
        handSizes: List<Int>,
        voids: List<Set<Suit>>,
        rng: SplitMix64,
    ): Map<Int, List<Card>> {
        val seatCount = otherSeats.size
        val need = IntArray(seatCount) { index -> handSizes[otherSeats[index]] }
        val subsetCount = 1 shl seatCount
        val maskCounts = IntArray(subsetCount)
        for (card in unseen) {
            maskCounts[allowedMask(card.suit, otherSeats, voids)]++
        }
        val buckets = Array(seatCount) { ArrayList<Card>(need[it]) }
        val feasible = IntArray(seatCount)

        for (card in unseen) {
            val cardMask = allowedMask(card.suit, otherSeats, voids)
            maskCounts[cardMask]--

            var feasibleCount = 0
            var totalWeight = 0
            for (index in 0 until seatCount) {
                if (need[index] > 0 && (cardMask and (1 shl index)) != 0) {
                    need[index]--
                    val valid = canCompleteAssignment(need, maskCounts)
                    need[index]++
                    if (valid) {
                        feasible[feasibleCount++] = index
                        totalWeight += need[index]
                    }
                }
            }

            val chosenIndex = if (feasibleCount > 0) {
                var pick = rng.nextInt(totalWeight)
                var selected = feasible[0]
                for (candidate in 0 until feasibleCount) {
                    val index = feasible[candidate]
                    val weight = need[index]
                    if (pick < weight) {
                        selected = index
                        break
                    }
                    pick -= weight
                }
                selected
            } else {
                // Only reachable for manually constructed inconsistent fixtures where no void-safe deal exists.
                val remainingSeats = (0 until seatCount).filter { need[it] > 0 }
                val fallbackTotal = remainingSeats.sumOf { need[it] }
                var pick = rng.nextInt(fallbackTotal)
                var selected = remainingSeats.first()
                for (index in remainingSeats) {
                    if (pick < need[index]) {
                        selected = index
                        break
                    }
                    pick -= need[index]
                }
                selected
            }
            need[chosenIndex]--
            buckets[chosenIndex].add(card)
        }
        return otherSeats.indices.associate { index -> otherSeats[index] to buckets[index].toList() }
    }

    private fun allowedMask(suit: Suit, otherSeats: List<Int>, voids: List<Set<Suit>>): Int {
        var mask = 0
        for (index in otherSeats.indices) {
            if (suit !in voids[otherSeats[index]]) {
                mask = mask or (1 shl index)
            }
        }
        return mask
    }

    private fun canCompleteAssignment(need: IntArray, maskCounts: IntArray): Boolean {
        val subsetCount = 1 shl need.size
        for (subset in 1 until subsetCount) {
            var requiredCards = 0
            for (index in need.indices) {
                if ((subset and (1 shl index)) != 0) {
                    requiredCards += need[index]
                }
            }
            var availableCards = 0
            for (mask in 1 until subsetCount) {
                if ((mask and subset) != 0) {
                    availableCards += maskCounts[mask]
                }
            }
            if (availableCards < requiredCards) return false
        }
        return true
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

    private const val SCORE_SCALE = 3
    private const val BAG_PENALTY_WEIGHT = 5
    private const val ESTIMATE_LIMIT = 90
    private const val PROJECTED_WIN_SCORE = 95
    private const val BID_POINT_SCALE = 4
    private const val ACTIONS_PER_HAND = 56L
    private const val SEED_STEP = -7046029254386353131L
}
