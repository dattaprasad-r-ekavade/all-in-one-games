package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

internal object SpadesAi {
    private val deck = Deck.standard().map { it.withFaceUp(true) }
    private val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })
    private val openingCard = deck.first { it.suit == Suit.CLUBS && it.rank == 2 }
    private val spadeMask = ((1L shl SpadesRules.TRICKS_PER_HAND) - 1) shl
        (Suit.SPADES.ordinal * SpadesRules.TRICKS_PER_HAND)
    private val higherCardMasks = LongArray(Deck.STANDARD_SIZE).also { masks ->
        for (card in deck) {
            masks[cardIndex(card)] = deck.filter {
                it.suit == card.suit && SpadesRules.strength(it) > SpadesRules.strength(card)
            }.fold(0L) { mask, higher -> mask or cardBit(higher) }
        }
    }

    /** The seed selects among plausible moves or deals without reproducing the actual deal. */
    fun chooseAction(state: SpadesState, pack: Pack): SpadesAction? {
        if (SpadesEngine.outcome(state) != MatchOutcome.ONGOING) return null
        val hand = state.hands[state.turn]
        val rng = SplitMix64(seedFor(state))
        if (state.bids.any { it == null }) {
            val bid = when (pack) {
                Pack.EASY -> estimatedBid(hand).coerceAtLeast(1)
                Pack.MEDIUM -> contractBid(hand)
                Pack.HARD -> searchBid(state, rng, BID_SAMPLES_HARD)
                Pack.EXPERT -> searchBid(state, rng)
            }
            return SpadesAction.Bid(bid)
        }

        val plays = SpadesRules.legalActions(state).filterIsInstance<SpadesAction.Play>()
        if (plays.size <= 1) return plays.singleOrNull()
        val countsCards = pack == Pack.HARD || pack == Pack.EXPERT
        val remainingCards = if (countsCards) remainingCardMask(state) else 0L
        val policy = TrickPolicy(state, remainingCards, countsCards)
        return when (pack) {
            Pack.EASY -> {
                val ranked = plays.sortedByDescending { policy.score(it.card) }
                val bestScore = policy.score(ranked.first().card)
                val plausible = ranked.takeWhile { bestScore - policy.score(it.card) <= EASY_SCORE_WINDOW }
                plausible[rng.nextInt(plausible.size)]
            }
            Pack.MEDIUM -> plays.maxBy { policy.score(it.card) }
            Pack.HARD -> searchPlay(
                state,
                plays.sortedByDescending { policy.score(it.card) },
                remainingCards,
                rng,
                candidateLimit = HARD_PLAY_CANDIDATES,
                bagAware = false,
                stepBudget = HARD_PLAY_STEP_BUDGET,
                minimumSamples = MIN_HARD_PLAY_SAMPLES,
                maximumSamples = MAX_HARD_PLAY_SAMPLES,
            )
            Pack.EXPERT -> expertBagProtection(state, plays) ?: searchPlay(
                state,
                expertCandidates(plays.sortedByDescending { policy.score(it.card) }),
                remainingCards,
                rng,
                candidateLimit = PLAY_CANDIDATES,
                bagAware = true,
                stepBudget = PLAY_STEP_BUDGET,
                minimumSamples = MIN_PLAY_SAMPLES,
                maximumSamples = MAX_PLAY_SAMPLES,
            )
        }
    }

    private fun searchBid(state: SpadesState, rng: SplitMix64, sampleCount: Int = BID_SAMPLES): Int {
        val seat = state.turn
        val hand = state.hands[seat]
        val baseline = contractBid(hand)
        val positiveBids = (listOf(baseline) + ((baseline - 2).coerceAtLeast(1)..
            (baseline + 2).coerceAtMost(SpadesRules.TRICKS_PER_HAND))).distinct()
        val hasPositivePartnerBid = state.bids[partnerOf(seat)]?.let { it > 0 } == true
        val canBidNil = hasPositivePartnerBid && nilRisk(hand) <= SEARCH_NIL_RISK
        val candidates = if (canBidNil) positiveBids + 0 else positiveBids
        val remainingCards = remainingCardMask(state)
        val deals = HiddenDeal(state, remainingCards)
        val totals = IntArray(candidates.size)
        repeat(sampleCount) {
            val sampled = deals.sample(rng)
            for ((index, bid) in candidates.withIndex()) {
                // Contract size changes play decisions, so evaluate each bid on its own line.
                val result = playOut(finishBidding(sampled, bid), remainingCards)
                val bids = result.bids.toMutableList().also { it[seat] = bid }
                val score = SpadesRules.applyHandScores(state.teamScores, state.teamBags, bids, result.tricksWon)
                totals[index] += handValue(score.teamScores, seat % 2)
            }
        }
        return candidates[totals.indices.maxBy { totals[it] }]
    }

    private fun finishBidding(state: SpadesState, bid: Int): SpadesState {
        var bidding = SpadesRules.applyAction(state, SpadesAction.Bid(bid))
        while (bidding.bids.any { it == null }) {
            bidding = SpadesRules.applyAction(bidding, SpadesAction.Bid(policyBid(bidding, bidding.turn)))
        }
        return bidding
    }

    private fun searchPlay(
        state: SpadesState,
        ranked: List<SpadesAction.Play>,
        remainingCards: Long,
        rng: SplitMix64,
        candidateLimit: Int,
        bagAware: Boolean,
        stepBudget: Int,
        minimumSamples: Int,
        maximumSamples: Int,
    ): SpadesAction.Play {
        val candidates = ranked.take(candidateLimit)
        val deals = HiddenDeal(state, remainingCards)
        val stepsPerWorld = remainingCards.countOneBits() * candidates.size
        val samples = (stepBudget / stepsPerWorld).coerceIn(minimumSamples, maximumSamples)
        val totals = IntArray(candidates.size)
        repeat(samples) {
            val sampled = deals.sample(rng)
            // Shared deals keep luck in the sampled card distribution from favoring one candidate.
            for ((index, action) in candidates.withIndex()) {
                val result = playOut(applyPlayoutAction(sampled, action), remainingCards and cardBit(action.card).inv())
                totals[index] += if (bagAware) {
                    handValue(result.teamScores, result.teamBags, state.turn % 2)
                } else {
                    handValue(result.teamScores, state.turn % 2)
                }
            }
        }
        return candidates[totals.indices.maxBy { totals[it] }]
    }

    private fun playOut(start: SpadesState, remainingCards: Long): SpadesState {
        var state = start
        var unplayed = remainingCards
        while (state.completedTricks < SpadesRules.TRICKS_PER_HAND) {
            val plays = SpadesRules.legalActions(state)
            val play = if (plays.size == 1) {
                plays.single() as SpadesAction.Play
            } else {
                val policy = TrickPolicy(state, unplayed, countsCards = true)
                plays.maxBy { policy.score((it as SpadesAction.Play).card) } as SpadesAction.Play
            }
            state = applyPlayoutAction(state, play)
            unplayed = unplayed and cardBit(play.card).inv()
        }
        return state
    }

    internal fun applyPlayoutAction(state: SpadesState, action: SpadesAction): SpadesState {
        if (action !is SpadesAction.Play ||
            state.completedTricks != SpadesRules.TRICKS_PER_HAND - 1 ||
            state.currentTrick.size != SpadesRules.SEAT_COUNT - 1
        ) {
            return SpadesRules.applyAction(state, action)
        }
        // Score the hand here so the engine never deals the next hand during a rollout.
        require(action in SpadesRules.legalActions(state))
        val winner = SpadesRules.trickWinner(state.currentTrick + SpadesPlay(state.turn, action.card))
        val tricks = state.tricksWon.toMutableList().also { it[winner]++ }
        val score = SpadesRules.applyHandScores(state.teamScores, state.teamBags, state.bids, tricks)
        val matchOver = SpadesRules.isMatchOver(score.teamScores)
        return state.copy(
            hands = List(SpadesRules.SEAT_COUNT) { emptyList() },
            tricksWon = tricks,
            currentTrick = emptyList(),
            leader = winner,
            turn = winner,
            completedTricks = SpadesRules.TRICKS_PER_HAND,
            teamScores = score.teamScores,
            teamBags = score.teamBags,
            spadesBroken = state.spadesBroken || action.card.suit == Suit.SPADES,
            handNumber = if (matchOver) state.handNumber else state.handNumber + 1,
        )
    }

    private fun handValue(scores: List<Int>, team: Int): Int {
        val opponent = 1 - team
        if (SpadesRules.isMatchOver(scores)) {
            return if (scores[team] > scores[opponent]) MATCH_RESULT_VALUE else -MATCH_RESULT_VALUE
        }
        return (scores[team] - scores[opponent])
            .coerceIn(-MATCH_RESULT_VALUE + 1, MATCH_RESULT_VALUE - 1)
    }

    private fun handValue(scores: List<Int>, bags: List<Int>, team: Int): Int {
        val opponent = 1 - team
        if (SpadesRules.isMatchOver(scores)) {
            return if (scores[team] > scores[opponent]) MATCH_RESULT_VALUE else -MATCH_RESULT_VALUE
        }
        // A bag still carried after this hand is a future ten-bag penalty liability.
        val teamValue = scores[team] - bags[team] * BAG_LIABILITY_PER_BAG
        val opponentValue = scores[opponent] - bags[opponent] * BAG_LIABILITY_PER_BAG
        val scoreDifference = teamValue - opponentValue
        return scoreDifference.coerceIn(-MATCH_RESULT_VALUE + 1, MATCH_RESULT_VALUE - 1)
    }

    internal fun expertBagProtection(
        state: SpadesState,
        plays: List<SpadesAction.Play>,
    ): SpadesAction.Play? {
        val team = state.turn % 2
        if (state.teamBags[team] < SpadesRules.BAG_PENALTY_THRESHOLD - 1) return null
        val ledSuit = state.currentTrick.firstOrNull()?.card?.suit ?: return null
        val teamSeats = state.bids.indices.filter { it % 2 == team }
        if (teamSeats.any { state.bids[it] == 0 }) return null
        val contracts = teamSeats.sumOf { checkNotNull(state.bids[it]) }
        val tricksTaken = state.tricksWon.indices.filter { it % 2 == team }
            .sumOf { state.tricksWon[it] }
        if (tricksTaken < contracts) return null

        val currentWinner = state.currentTrick.maxBy { trickValue(it.card, ledSuit) }
        val safeDiscards = plays.filter { action ->
            trickValue(action.card, ledSuit) <= trickValue(currentWinner.card, ledSuit)
        }
        return safeDiscards.maxByOrNull { SpadesRules.strength(it.card) }
    }

    internal fun expertCandidates(ranked: List<SpadesAction.Play>): List<SpadesAction.Play> {
        val topCandidates = ranked.take(PLAY_CANDIDATES)
        val cheapestDiscard = ranked.minByOrNull { action ->
            SpadesRules.strength(action.card) + if (action.card.suit == Suit.SPADES) 14 else 0
        }
        return if (cheapestDiscard == null || cheapestDiscard in topCandidates) {
            topCandidates
        } else {
            topCandidates + cheapestDiscard
        }
    }

    private class TrickPolicy(
        private val state: SpadesState,
        remainingCards: Long,
        private val countsCards: Boolean,
    ) {
        private val seat = state.turn
        private val partner = partnerOf(seat)
        private val ledSuit = state.currentTrick.firstOrNull()?.card?.suit
        private val winner = state.currentTrick.maxByOrNull { trickValue(it.card, ledSuit) }
        private val outside = if (countsCards) {
            state.hands[seat].fold(remainingCards) { mask, card -> mask and cardBit(card).inv() }
        } else {
            0L
        }
        private val ownNil = isLiveNil(seat)
        private val partnerNil = isLiveNil(partner)
        private val opponentNil = isLiveNil((seat + 1) % SpadesRules.SEAT_COUNT) ||
            isLiveNil((seat + 3) % SpadesRules.SEAT_COUNT)
        private val needsTrick = !countsCards || contractCanUseTrick()
        private val laterSeats = SpadesRules.SEAT_COUNT - state.currentTrick.size - 1
        private val nextOpponent = (seat + 1) % SpadesRules.SEAT_COUNT
        private val lastOpponent = (seat + 3) % SpadesRules.SEAT_COUNT

        fun score(card: Card): Int {
            val rank = SpadesRules.strength(card)
            val cost = rank + if (card.suit == Suit.SPADES) 14 else 0
            val winningPlay = winner ?: return leadScore(card, rank, cost)
            val takesLead = trickValue(card, ledSuit) > trickValue(winningPlay.card, ledSuit)
            if (ownNil) return if (takesLead) -80 - cost else 80 + cost
            if (countsCards && partnerNil && laterSeats >= 2 && takesLead) return 120 - cost
            if (winningPlay.seat == partner && partnerNil) return if (takesLead) 120 - cost else -cost
            if (countsCards && winningPlay.seat % 2 != seat % 2 && isLiveNil(winningPlay.seat)) {
                return if (takesLead) -80 - cost else 80 - cost
            }
            if (winningPlay.seat == partner && (!countsCards || threat(winningPlay.card) == 0)) {
                return if (takesLead) -60 - cost else if (needsTrick) -cost else cost
            }
            if (!needsTrick) return if (takesLead) -60 - cost else cost
            if (!takesLead) return -cost

            // A cheap ruff is worth taking, but a card that is likely to be overruffed is not.
            return 45 - cost - threat(card)
        }

        private fun leadScore(card: Card, rank: Int, cost: Int): Int {
            if (ownNil) return higherCards(card) * 3 - cost
            if (partnerNil) return rank * 3 - threat(card) - if (card.suit == Suit.SPADES) 6 else 0
            if (!needsTrick || (countsCards && opponentNil)) return -cost
            return rank * 2 - threat(card) - if (card.suit == Suit.SPADES) 12 else 0
        }

        private fun isLiveNil(player: Int): Boolean = state.bids[player] == 0 && state.tricksWon[player] == 0

        private fun contractCanUseTrick(): Boolean {
            val team = seat % 2
            val contracts = IntArray(2)
            val tricks = IntArray(2)
            for (player in state.bids.indices) {
                val bid = checkNotNull(state.bids[player])
                if (bid == 0) continue
                contracts[player % 2] += bid
                tricks[player % 2] += state.tricksWon[player]
            }
            val opponent = 1 - team
            val remainingTricks = SpadesRules.TRICKS_PER_HAND - state.completedTricks
            return (contracts[team] - tricks[team] in 1..remainingTricks) ||
                (contracts[opponent] - tricks[opponent] in 1..remainingTricks)
        }

        private fun higherCards(card: Card): Int = (outside and higherCardMasks[cardIndex(card)]).countOneBits()

        private fun threat(card: Card): Int {
            if (!countsCards || laterSeats == 0) return 0
            val suit = ledSuit ?: card.suit
            val nextVoids = state.voidSuits[nextOpponent]
            val lastVoids = state.voidSuits[lastOpponent]
            val higher = if (card.suit !in nextVoids || (laterSeats == 3 && card.suit !in lastVoids)) {
                higherCards(card)
            } else {
                0
            }
            val knownRuff = card.suit != Suit.SPADES && (outside and spadeMask) != 0L &&
                ((suit in nextVoids && Suit.SPADES !in nextVoids) ||
                    (laterSeats == 3 && suit in lastVoids && Suit.SPADES !in lastVoids))
            return higher.coerceAtMost(5) * 3 + if (knownRuff) 18 else 0
        }
    }

    private fun trickValue(card: Card, ledSuit: Suit?): Int = when (card.suit) {
        Suit.SPADES -> 14 + SpadesRules.strength(card)
        ledSuit -> SpadesRules.strength(card)
        else -> 0
    }

    private fun partnerOf(seat: Int): Int = (seat + 2) % SpadesRules.SEAT_COUNT

    private fun policyBid(state: SpadesState, seat: Int): Int {
        val hand = state.hands[seat]
        val hasPositivePartnerBid = state.bids[partnerOf(seat)]?.let { it > 0 } == true
        if (hasPositivePartnerBid && nilRisk(hand) <= POLICY_NIL_RISK) return 0
        return contractBid(hand)
    }

    private fun contractBid(hand: List<Card>): Int {
        val lengths = IntArray(Suit.entries.size)
        for (card in hand) lengths[card.suit.ordinal]++
        val trumpCount = lengths[Suit.SPADES.ordinal]
        if (trumpCount == SpadesRules.TRICKS_PER_HAND) return trumpCount
        var trickTenths = 0
        for (card in hand) {
            val rank = SpadesRules.strength(card)
            val length = lengths[card.suit.ordinal]
            trickTenths += if (card.suit == Suit.SPADES) {
                (rank - 4 + maxOf(0, trumpCount - 3)).coerceIn(5, 10)
            } else {
                when (rank) {
                    14 -> if (length >= 6) 8 else 10
                    13 -> if (length == 1) 2 else 5
                    12 -> if (length >= 3) 3 else 1
                    11 -> if (length >= 4) 1 else 0
                    else -> 0
                }
            }
        }
        return ((trickTenths + 2) / 10).coerceIn(1, SpadesRules.TRICKS_PER_HAND)
    }

    private fun nilRisk(hand: List<Card>): Int {
        var trumpCount = 0
        var trumpRisk = 0
        var sideRisk = 0
        for (card in hand) {
            val rank = SpadesRules.strength(card)
            if (card.suit == Suit.SPADES) {
                trumpCount++
                trumpRisk = maxOf(trumpRisk, when (rank) {
                    14 -> 100
                    13 -> 13
                    12 -> 9
                    11 -> 6
                    else -> maxOf(0, rank - 7)
                })
            } else {
                sideRisk += maxOf(0, rank - 10)
            }
        }
        return trumpRisk + maxOf(0, trumpCount - 2) * 3 + sideRisk
    }

    internal fun determinise(state: SpadesState, player: MatchPlayer, rng: SplitMix64): SpadesState {
        require(player.id == state.turn)
        return HiddenDeal(state, remainingCardMask(state)).sample(rng)
    }

    private class HiddenDeal(private val state: SpadesState, remainingCards: Long) {
        private val seat = state.turn
        private val ownHand = state.hands[seat]
        private val otherSeats = state.hands.indices.filter { it != seat }
        private val voids = effectiveVoidSuits(state)
        private val pinOpening = state.completedTricks == 0 && state.currentTrick.isEmpty() &&
            state.leader != seat && openingCard !in ownHand && remainingCards and cardBit(openingCard) != 0L
        private val unseen = deck.filter { remainingCards and cardBit(it) != 0L && it !in ownHand &&
            (!pinOpening || it != openingCard) }
        private val handSizes = IntArray(otherSeats.size) { index ->
            val otherSeat = otherSeats[index]
            state.hands[otherSeat].size - if (pinOpening && otherSeat == state.leader) 1 else 0
        }

        fun sample(rng: SplitMix64): SpadesState {
            val shuffled = unseen.toMutableList()
            shuffle(shuffled, rng)
            val sampled = if (otherSeats.all { voids[it].isEmpty() }) {
                var offset = 0
                handSizes.map { size ->
                    shuffled.subList(offset, offset + size).toList().also { offset += size }
                }
            } else {
                dealRespectingVoids(shuffled, otherSeats, handSizes, voids, rng)
            }
            val hands = state.hands.indices.map { player ->
                if (player == seat) ownHand else {
                    val hand = sampled[otherSeats.indexOf(player)]
                    val withOpening = if (pinOpening && player == state.leader) hand + openingCard else hand
                    withOpening.sortedWith(cardOrder)
                }
            }
            return state.copy(hands = hands, voidSuits = voids)
        }
    }

    private fun effectiveVoidSuits(state: SpadesState): List<Set<Suit>> {
        val leadSuit = state.currentTrick.firstOrNull()?.card?.suit ?: return state.voidSuits
        val result = state.voidSuits.toMutableList()
        for (play in state.currentTrick) {
            if (play.card.suit != leadSuit) result[play.seat] = result[play.seat] + leadSuit
        }
        return result
    }

    private fun dealRespectingVoids(
        unseen: List<Card>,
        seats: List<Int>,
        handSizes: IntArray,
        voids: List<Set<Suit>>,
        rng: SplitMix64,
    ): List<List<Card>> {
        val need = handSizes.copyOf()
        val subsetCount = 1 shl seats.size
        val allowedBySuit = IntArray(Suit.entries.size)
        for (suit in Suit.entries) {
            for ((index, seat) in seats.withIndex()) {
                if (suit !in voids[seat]) allowedBySuit[suit.ordinal] =
                    allowedBySuit[suit.ordinal] or (1 shl index)
            }
        }
        val available = IntArray(subsetCount)
        for (card in unseen) {
            val allowed = allowedBySuit[card.suit.ordinal]
            for (subset in 1 until subsetCount) {
                if (allowed and subset != 0) available[subset]++
            }
        }
        val buckets = seats.indices.map { ArrayList<Card>(need[it]) }
        val weights = IntArray(seats.size)
        for (card in unseen) {
            val allowed = allowedBySuit[card.suit.ordinal]
            for (subset in 1 until subsetCount) {
                if (allowed and subset != 0) available[subset]--
            }
            for (index in seats.indices) {
                weights[index] = 0
                if (need[index] == 0 || allowed and (1 shl index) == 0) continue
                need[index]--
                if (canCompleteAssignment(need, available)) weights[index] = need[index] + 1
                need[index]++
            }
            // Keeps synthetic positions usable when their cards and stated voids are inconsistent.
            val feasible = if (weights.any { it > 0 }) weights else need
            var pick = rng.nextInt(feasible.sum())
            val chosen = seats.indices.first { index ->
                pick -= feasible[index]
                pick < 0
            }
            need[chosen]--
            buckets[chosen].add(card)
        }
        return buckets
    }

    private fun canCompleteAssignment(need: IntArray, available: IntArray): Boolean {
        for (subset in 1 until available.size) {
            var required = 0
            for (index in need.indices) {
                if (subset and (1 shl index) != 0) required += need[index]
            }
            if (available[subset] < required) return false
        }
        return true
    }

    internal fun outcomeFor(state: SpadesState, player: MatchPlayer): MatchOutcome =
        SpadesRules.outcomeFor(state, player.id)

    internal fun seedFor(state: SpadesState): Long {
        val completedBids = state.bids.count { it != null }
        val playedCards = state.completedTricks * SpadesRules.SEAT_COUNT + state.currentTrick.size
        val actionCount = state.handNumber.toLong() * ACTIONS_PER_HAND + completedBids + playedCards
        return state.match.seed xor (actionCount * SEED_STEP)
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
        return ((handStrength(hand) + BID_POINT_SCALE / 2) / BID_POINT_SCALE)
            .coerceAtMost(SpadesRules.TRICKS_PER_HAND)
    }

    private fun remainingCardMask(state: SpadesState): Long {
        // The save has no played-card list. The complement of this unordered union is the
        // public set of cards already played, with no information about who owns an unseen card.
        var mask = 0L
        for (hand in state.hands) {
            for (card in hand) mask = mask or cardBit(card)
        }
        return mask
    }

    private fun cardIndex(card: Card): Int = card.suit.ordinal * SpadesRules.TRICKS_PER_HAND + card.rank - 1

    private fun cardBit(card: Card): Long = 1L shl cardIndex(card)

    private fun shuffle(cards: MutableList<Card>, rng: SplitMix64) {
        for (index in cards.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = cards[index]
            cards[index] = cards[other]
            cards[other] = temporary
        }
    }

    private const val EASY_SCORE_WINDOW = 24
    private const val POLICY_NIL_RISK = 5
    private const val SEARCH_NIL_RISK = 18
    private const val BID_SAMPLES_HARD = 6
    private const val BID_SAMPLES = 24
    private const val HARD_PLAY_CANDIDATES = 3
    private const val HARD_PLAY_STEP_BUDGET = 1_200
    private const val MIN_HARD_PLAY_SAMPLES = 6
    private const val MAX_HARD_PLAY_SAMPLES = 16
    private const val PLAY_CANDIDATES = 5
    private const val PLAY_STEP_BUDGET = 3_200
    private const val MIN_PLAY_SAMPLES = 10
    private const val MAX_PLAY_SAMPLES = 36
    private const val MATCH_RESULT_VALUE = 300
    private const val BAG_LIABILITY_PER_BAG = 10
    private const val BID_POINT_SCALE = 6
    private const val ACTIONS_PER_HAND = 56L
    private const val SEED_STEP = -7046029254386353131L
}
