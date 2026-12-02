package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.hearts.HeartsRules.cardOrder
import kotlin.math.abs

internal object HeartsAi {
    fun chooseAction(state: HeartsState, strength: Pack): HeartsAction? {
        val player = HeartsEngine.sideToMove(state) ?: return null
        val rng = SplitMix64(actionSeed(state, player.id))

        if (state.phase == HeartsPhase.PASSING) {
            if (state.round % 4 == 3) return HeartsAction.Pass(emptyList())
            val hand = state.hands[player.id]
            if (strength == Pack.EASY || strength == Pack.MEDIUM) return simplePass(hand, strength)

            val passes = rankedPasses(state)
            return if (strength == Pack.EXPERT) searchHand(state, player, passes, rng) else passes.first()
        }

        val plays = legalPlays(state)
        if (plays.size == 1) return plays.single()
        if (rng.nextInt(100) < carelessPercent(strength)) return plays[rng.nextInt(plays.size)]
        val playPolicy = PlayPolicy(state, strength)
        if (strength != Pack.EXPERT || !playPolicy.pointsRemain) {
            return plays.maxBy(playPolicy::score)
        }
        val candidates = plays.sortedByDescending(playPolicy::score).take(SEARCH_CANDIDATES)
        return searchHand(state, player, candidates, rng)
    }

    /** A careless player sometimes plays any legal card, as a beginner does. */
    private fun carelessPercent(strength: Pack): Int = when (strength) {
        Pack.EASY -> EASY_CARELESS_PERCENT
        Pack.MEDIUM -> MEDIUM_CARELESS_PERCENT
        Pack.HARD, Pack.EXPERT -> 0
    }

    private fun simplePass(hand: List<Card>, strength: Pack): HeartsAction.Pass {
        val cards = hand.sortedWith(compareByDescending<Card> {
            if (strength == Pack.EASY) HeartsRules.strength(it) else passRisk(it)
        }.thenBy(::cardId))
        return HeartsAction.Pass(cards.take(HeartsRules.PASS_COUNT).sortedWith(cardOrder))
    }

    internal fun rankedPasses(state: HeartsState): List<HeartsAction.Pass> {
        val hand = state.hands[state.turn]
        val suitCounts = IntArray(Suit.entries.size)
        val risks = IntArray(Suit.entries.size * HeartsRules.CARDS_PER_HAND)
        for (card in hand) {
            suitCounts[card.suit.ordinal]++
            risks[cardId(card)] = passRisk(card)
        }
        return HeartsEngine.legalActions(state).filterIsInstance<HeartsAction.Pass>()
            .map { pass ->
                val passedCounts = IntArray(Suit.entries.size)
                var score = 0
                for (card in pass.cards) {
                    val suit = card.suit.ordinal
                    score += risks[cardId(card)]
                    passedCounts[suit]++
                    if (passedCounts[suit] == suitCounts[suit]) {
                        score += if (card.suit == Suit.SPADES) 14 else 26
                    }
                }
                pass to score
            }
            .sortedByDescending { it.second }
            .take(SEARCH_CANDIDATES)
            .map { it.first }
    }

    private fun passRisk(card: Card): Int {
        val rank = HeartsRules.strength(card)
        val hazard = when {
            isSpadeQueen(card) -> 36
            card.suit == Suit.SPADES && rank > 12 -> 25
            card.suit == Suit.HEARTS && rank >= 10 -> 12
            else -> 0
        }
        return rank * rank / 5 + hazard
    }

    private fun legalPlays(state: HeartsState): List<HeartsAction.Play> =
        HeartsEngine.legalActions(state).filterIsInstance<HeartsAction.Play>()

    internal fun preferredPlay(state: HeartsState, strength: Pack): HeartsAction.Play {
        val actions = legalPlays(state)
        if (actions.size == 1) return actions.single()
        return actions.maxBy(PlayPolicy(state, strength)::score)
    }

    private class PlayPolicy(state: HeartsState, private val strength: Pack) {
        private val leadSuit = state.trick.firstOrNull()?.card?.suit
        private val highest = state.trick.filter { it.card.suit == leadSuit }
            .maxByOrNull { HeartsRules.strength(it.card) }
        private val winningRank = highest?.let { HeartsRules.strength(it.card) } ?: 0
        private val trickPoints = state.trick.sumOf { points(it.card) }
        private val last = state.trick.size == HeartsRules.PLAYER_COUNT - 1
        private val firstTrick = state.tricksPlayed == 0
        private val handRanks = IntArray(Suit.entries.size)
        private val outsideRanks = IntArray(Suit.entries.size)

        init {
            // Completed tricks are public. Only the set of cards still out matters, never their seats.
            for (card in state.hands[state.turn]) {
                handRanks[card.suit.ordinal] = handRanks[card.suit.ordinal] or rankBit(card)
            }
            if (strength == Pack.HARD || strength == Pack.EXPERT) {
                for (hand in state.hands) {
                    for (card in hand) {
                        val suit = card.suit.ordinal
                        outsideRanks[suit] = outsideRanks[suit] or rankBit(card)
                    }
                }
                for (suit in outsideRanks.indices) {
                    outsideRanks[suit] = outsideRanks[suit] and handRanks[suit].inv()
                }
            }
        }

        private val queenOutside = (outsideRanks[Suit.SPADES.ordinal] and QUEEN_BIT) != 0
        val pointsRemain = trickPoints > 0 || queenOutside ||
            (handRanks[Suit.SPADES.ordinal] and QUEEN_BIT) != 0 ||
            (handRanks[Suit.HEARTS.ordinal] or outsideRanks[Suit.HEARTS.ordinal]) != 0

        private val canBreakMoon = last && trickPoints in 1..4 && highest?.let { winner ->
            val roundPoints = state.scores[winner.playerId] - state.roundStartScores[winner.playerId]
            roundPoints >= 13 && state.scores.indices.all { seat ->
                seat == winner.playerId || state.scores[seat] == state.roundStartScores[seat]
            }
        } == true

        fun score(action: HeartsAction.Play): Int =
            playValue(action.card) * DECK_SIZE - cardId(action.card)

        private fun playValue(card: Card): Int {
            val rank = HeartsRules.strength(card)
            val cardPoints = points(card)
            val loses = leadSuit != null && (card.suit != leadSuit || rank < winningRank)
            if (strength == Pack.EASY) {
                // A casual player ducks visible points and sheds high cards when unable to follow.
                return when {
                    leadSuit != null && card.suit != leadSuit -> rank + cardPoints * 2
                    !loses && trickPoints + cardPoints > 0 -> -50 - rank
                    last && !loses -> rank
                    else -> -abs(rank - 6)
                }
            }
            if (strength == Pack.MEDIUM) {
                return when {
                    leadSuit != null && card.suit != leadSuit -> rank + cardPoints * 4
                    last && trickPoints == 0 -> rank - cardPoints * 20
                    else -> -rank
                }
            }

            val suit = card.suit.ordinal
            val outside = outsideRanks[suit]
            val outsideCount = outside.countOneBits()
            val higher = (outside ushr (rank + 1)).countOneBits()
            val suitLength = handRanks[suit].countOneBits()
            val spadeRisk = if (card.suit == Suit.SPADES && rank > 12 && queenOutside) 30 else 0
            val danger = rank * 4 + cardPoints * 7 + spadeRisk
            if (leadSuit == null) {
                val openingForQueen = if (card.suit == Suit.SPADES && rank < 12 && queenOutside) 40 else 0
                val voidValue = if (outsideCount > 0 && suitLength == 1) 17 else 0
                val forcedLead = if (higher == 0) 35 else 0
                return openingForQueen + voidValue - forcedLead - rank * 3 - cardPoints * 8
            }
            if (card.suit != leadSuit) {
                return danger + if (suitLength == 1) 14 else 0
            }
            if (loses) return 55 + danger
            if (canBreakMoon && trickPoints + cardPoints <= 4) return 170 + danger

            val pointsAtStake = trickPoints + cardPoints
            if (pointsAtStake == 0 && (firstTrick || last)) return 85 + danger
            val queenThreat = leadSuit == Suit.SPADES && queenOutside
            if (pointsAtStake == 0 && !queenThreat && outsideCount >= 7) return 30 + danger
            val unloadValue = if (last) danger else 0
            return higher * 7 - pointsAtStake * 12 - rank * 2 + unloadValue
        }
    }

    private fun searchHand(
        state: HeartsState,
        player: MatchPlayer,
        candidates: List<HeartsAction>,
        rng: SplitMix64,
    ): HeartsAction {
        if (candidates.size == 1) return candidates.single()
        val passing = state.phase == HeartsPhase.PASSING
        val cardPlays = (HeartsRules.CARDS_PER_HAND - state.tricksPlayed) * HeartsRules.PLAYER_COUNT - state.trick.size
        val stepsPerCandidate = if (passing) cardPlays + 1 else cardPlays
        val samples = (SEARCH_STEP_BUDGET / (stepsPerCandidate * candidates.size)).coerceIn(1, MAX_SAMPLES)
        val totals = IntArray(candidates.size)
        repeat(samples) {
            val sampled = determinise(state, player, rng)
            // The exchange is simultaneous. Sample all private opponent choices once for this deal.
            val start = if (passing) sampled.copy(
                passSelections = sampled.hands.mapIndexed { seat, hand ->
                    if (seat == player.id) null else simplePass(hand, Pack.MEDIUM).cards
                },
            ) else sampled
            for ((index, action) in candidates.withIndex()) {
                var position = applyPlayoutAction(start, action, rng)
                while (position.phase == HeartsPhase.PLAYING && position.round == state.round) {
                    position = applyPlayoutAction(position, preferredPlay(position, Pack.HARD), rng)
                }
                totals[index] += roundValue(position, player)
            }
        }
        // Keep the tactical preference when the sample offers only a small advantage.
        return candidates[totals.indices.maxBy { totals[it] - it * POLICY_PRIOR }]
    }

    private fun roundValue(state: HeartsState, player: MatchPlayer): Int {
        val ownPoints = state.scores[player.id] - state.roundStartScores[player.id]
        val outcomeBonus = when (outcomeFor(state, player)) {
            MatchOutcome.WIN -> 320
            MatchOutcome.DRAW -> 70
            MatchOutcome.LOSS -> -180
            MatchOutcome.ONGOING -> 0
        }
        return estimate(state, player) * 5 - ownPoints * 7 + outcomeBonus
    }

    internal fun applyPlayoutAction(state: HeartsState, action: HeartsAction, rng: SplitMix64): HeartsState {
        val endsRound = state.tricksPlayed == HeartsRules.CARDS_PER_HAND - 1 &&
            state.trick.size == HeartsRules.PLAYER_COUNT - 1
        // The engine may deal at the boundary. Give it a synthetic seed and discard that deal.
        val source = if (endsRound) state.copy(match = state.match.copy(seed = rng.nextLong())) else state
        val next = HeartsEngine.applyAction(source, action)
        if (!endsRound) return next
        if (next.phase == HeartsPhase.COMPLETE) return next.copy(match = state.match)
        return next.copy(
            match = state.match,
            hands = List(HeartsRules.PLAYER_COUNT) { emptyList() },
            roundStartScores = state.roundStartScores,
            passSelections = List(HeartsRules.PLAYER_COUNT) { null },
            tricksPlayed = HeartsRules.CARDS_PER_HAND,
        )
    }

    internal fun determinise(state: HeartsState, player: MatchPlayer, rng: SplitMix64): HeartsState {
        require(player.id in state.hands.indices)
        val hiddenCards = state.hands.indices
            .filter { it != player.id }
            .flatMap { state.hands[it] }
            .sortedWith(cardOrder)
            .toMutableList()
        shuffle(hiddenCards, rng)

        // The full trick shown before the first play belongs to the previous deal.
        val currentDealTrick = state.trick.takeUnless {
            state.tricksPlayed == 0 && it.size == HeartsRules.PLAYER_COUNT
        }.orEmpty()
        val leadSuit = currentDealTrick.firstOrNull()?.card?.suit
        val voidSeats = currentDealTrick.filter { it.card.suit != leadSuit }.map { it.playerId }
        val hiddenSeats = state.hands.indices.filter { it != player.id }
        val hands = state.hands.toMutableList()
        // Seats that already discarded on this trick share the same suit constraint.
        for (seat in hiddenSeats.sortedByDescending { it in voidSeats }) {
            val count = state.hands[seat].size
            val available = if (seat in voidSeats) hiddenCards.filter { it.suit != leadSuit } else hiddenCards
            val cards = available.take(count)
            check(cards.size == count)
            hands[seat] = cards.sortedWith(cardOrder)
            hiddenCards.removeAll(cards.toSet())
        }
        check(hiddenCards.isEmpty())

        val passSelections = state.passSelections.mapIndexed { seat, selection ->
            if (seat != player.id && selection != null) simplePass(hands[seat], Pack.MEDIUM).cards else selection
        }
        return state.copy(hands = hands, passSelections = passSelections)
    }

    internal fun outcomeFor(state: HeartsState, player: MatchPlayer): MatchOutcome =
        HeartsRules.outcomeFor(state, player.id)

    internal fun estimate(state: HeartsState, player: MatchPlayer): Int {
        val burdens = IntArray(HeartsRules.PLAYER_COUNT) { seat ->
            state.scores[seat] + HeartsRules.points(state.hands[seat])
        }
        if (state.trick.isNotEmpty()) {
            val leadSuit = state.trick.first().card.suit
            val winner = state.trick.filter { it.card.suit == leadSuit }
                .maxBy { HeartsRules.strength(it.card) }.playerId
            burdens[winner] += state.trick.sumOf { points(it.card) }
        }
        val opponent = burdens.indices.filter { it != player.id }.minOf { burdens[it] }
        return (opponent - burdens[player.id]).coerceIn(-100, 100)
    }

    internal fun actionSeed(state: HeartsState, playerId: Int): Long {
        require(playerId in state.hands.indices)
        val passes = when {
            state.phase == HeartsPhase.PASSING -> state.passSelections.count { it != null }
            state.round % 4 == 3 -> 0
            else -> HeartsRules.PLAYER_COUNT
        }
        val priorPasses = (state.round.toLong() - state.round / 4) * HeartsRules.PLAYER_COUNT
        val priorPlays = state.round.toLong() * DECK_SIZE
        val currentPlays = state.tricksPlayed * HeartsRules.PLAYER_COUNT + state.trick.size
        val actionCount = priorPasses + priorPlays + passes + currentPlays
        var hash = state.match.seed xor (actionCount * HASH_MULTIPLIER)
        hash = mix(hash, playerId.toLong())
        state.scores.forEach { hash = mix(hash, it.toLong()) }
        state.hands[playerId].sortedWith(cardOrder).forEach { hash = mix(hash, cardId(it).toLong()) }
        state.trick.forEach { played ->
            hash = mix(hash, played.playerId.toLong())
            hash = mix(hash, cardId(played.card).toLong())
        }
        return hash
    }

    private fun shuffle(cards: MutableList<Card>, rng: SplitMix64) {
        for (index in cards.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = cards[index]
            cards[index] = cards[other]
            cards[other] = temporary
        }
    }

    private fun points(card: Card): Int = when {
        card.suit == Suit.HEARTS -> 1
        isSpadeQueen(card) -> 13
        else -> 0
    }

    private fun isSpadeQueen(card: Card): Boolean = card.suit == Suit.SPADES && card.rank == 12
    private fun rankBit(card: Card): Int = 1 shl HeartsRules.strength(card)
    private fun cardId(card: Card): Int = card.suit.ordinal * HeartsRules.CARDS_PER_HAND + card.rank - 1
    private fun mix(hash: Long, value: Long): Long = (hash xor value) * HASH_MULTIPLIER

    private const val SEARCH_CANDIDATES = 4
    private const val SEARCH_STEP_BUDGET = 8_000
    private const val MAX_SAMPLES = 96
    private const val EASY_CARELESS_PERCENT = 40
    private const val MEDIUM_CARELESS_PERCENT = 10
    private const val POLICY_PRIOR = 14
    private const val QUEEN_BIT = 0x1000
    private const val DECK_SIZE = HeartsRules.PLAYER_COUNT * HeartsRules.CARDS_PER_HAND
    private const val HASH_MULTIPLIER = -7046029254386353131L
}
