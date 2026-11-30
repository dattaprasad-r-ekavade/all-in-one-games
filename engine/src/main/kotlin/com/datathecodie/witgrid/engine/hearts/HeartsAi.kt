package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.DeterminisedMonteCarlo
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Hearts' hidden-hand search and strength-aware pass candidate selection. */
internal object HeartsAi {
    private val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })

    private val searchEngine = object : MatchEngine<HeartsMatch, HeartsState, HeartsAction> by HeartsEngine {
        override fun legalActions(state: HeartsState): List<HeartsAction> {
            val actions = HeartsEngine.legalActions(state)
            if (state.phase != HeartsPhase.PASSING) return actions
            return actions.filterIsInstance<HeartsAction.Pass>()
                .sortedWith(
                    compareByDescending<HeartsAction.Pass> { passValue(state, it) }
                        .thenBy { action -> action.cards.sumOf(::cardId) },
                )
                .take(PASS_CANDIDATE_LIMIT)
        }
    }

    private val search = DeterminisedMonteCarlo(
        engine = searchEngine,
        determinise = ::determinise,
        terminalOutcome = ::outcomeFor,
        stepCap = { state, _ -> minOf(PLAYOUT_STEP_CAP, remainingRoundActions(state)) },
        estimate = ::estimate,
    )

    /** Uses a reproducible seed derived from the match and the acting seat's observed position. */
    fun chooseAction(state: HeartsState, strength: Pack): HeartsAction? {
        val player = HeartsEngine.sideToMove(state) ?: return null
        return search.chooseAction(state, AiStrength.forPack(strength), actionSeed(state, player.id))
    }

    internal fun determinise(state: HeartsState, player: MatchPlayer, rng: SplitMix64): HeartsState {
        require(player.id in state.hands.indices)
        val actorHand = state.hands[player.id]
        val hiddenCards = state.hands.indices
            .filter { it != player.id }
            .flatMap { state.hands[it] }
            .toMutableList()
        val hiddenHumanPass = state.phase == HeartsPhase.PASSING && player.id != 0 &&
            state.passSelections[0] != null
        val reservedPasses = List(HeartsRules.PLAYER_COUNT) { seat ->
            if (state.phase == HeartsPhase.PASSING && seat != player.id && !(seat == 0 && hiddenHumanPass)) {
                state.passSelections[seat].orEmpty()
            } else {
                emptyList()
            }
        }
        reservedPasses.forEachIndexed { seat, cards ->
            cards.forEach { card -> check(hiddenCards.remove(card)) { "A selected card is not in seat $seat's hand" } }
        }
        shuffle(hiddenCards, rng)

        val hands = state.hands.toMutableList()
        var nextCard = 0
        for (seat in state.hands.indices) {
            if (seat == player.id) continue
            val reserved = reservedPasses[seat]
            val unknownCount = state.hands[seat].size - reserved.size
            val sampled = hiddenCards.subList(nextCard, nextCard + unknownCount)
            hands[seat] = (reserved + sampled).sortedWith(cardOrder)
            nextCard += unknownCount
        }
        check(nextCard == hiddenCards.size)
        hands[player.id] = actorHand
        val passSelections = state.passSelections.toMutableList()
        if (hiddenHumanPass) {
            val humanCards = hands[0].toMutableList()
            shuffle(humanCards, rng)
            val humanSelection = humanCards.take(HeartsRules.PASS_COUNT).sortedWith(cardOrder)
            passSelections[0] = humanSelection
        }
        return state.copy(hands = hands, passSelections = passSelections)
    }

    internal fun outcomeFor(state: HeartsState, player: MatchPlayer): MatchOutcome {
        if (state.phase != HeartsPhase.COMPLETE) return MatchOutcome.ONGOING
        val lowestScore = state.scores.minOrNull() ?: return MatchOutcome.DRAW
        val winners = state.scores.indices.filter { state.scores[it] == lowestScore }
        return when {
            winners.size != 1 -> MatchOutcome.DRAW
            winners.single() == player.id -> MatchOutcome.WIN
            else -> MatchOutcome.LOSS
        }
    }

    internal fun estimate(state: HeartsState, player: MatchPlayer): Int {
        val burdens = state.scores.indices.map { seat ->
            state.scores[seat] + HeartsRules.points(state.hands[seat])
        }.toMutableList()
        if (state.trick.isNotEmpty()) {
            val leadSuit = state.trick.first().card.suit
            val provisionalWinner = state.trick
                .filter { it.card.suit == leadSuit }
                .maxBy { HeartsRules.strength(it.card) }
                .playerId
            burdens[provisionalWinner] += HeartsRules.points(state.trick.map { it.card })
        }
        val ownBurden = burdens[player.id]
        val lowestOpponentBurden = burdens.indices
            .filter { it != player.id }
            .minOf { burdens[it] }
        return (lowestOpponentBurden - ownBurden).coerceIn(-ESTIMATE_LIMIT, ESTIMATE_LIMIT)
    }

    internal fun actionSeed(state: HeartsState, playerId: Int): Long {
        require(playerId in state.hands.indices)
        var hash = state.match.seed xor (actionCount(state) * HASH_MULTIPLIER)
        hash = mix(hash, state.round.toLong())
        hash = mix(hash, playerId.toLong())
        hash = mix(hash, state.turn.toLong())
        state.scores.forEach { hash = mix(hash, it.toLong()) }
        state.hands[playerId].sortedWith(cardOrder).forEach { hash = mix(hash, cardId(it).toLong()) }
        state.trick.forEach { played ->
            hash = mix(hash, played.playerId.toLong())
            hash = mix(hash, cardId(played.card).toLong())
        }
        return hash
    }

    private fun passValue(state: HeartsState, action: HeartsAction.Pass): Int {
        val passedBySuit = action.cards.groupingBy(Card::suit).eachCount()
        val remainingBySuit = state.hands[state.turn].groupingBy(Card::suit).eachCount()
        val danger = action.cards.sumOf(::cardDanger)
        val voidBonus = passedBySuit.entries.sumOf { (suit, count) ->
            if (remainingBySuit.getValue(suit) == count) VOID_SUIT_BONUS else 0
        }
        return danger + voidBonus
    }

    private fun cardDanger(card: Card): Int {
        val pointRisk = HeartsRules.points(listOf(card)) * POINT_RISK_WEIGHT
        val high = HeartsRules.strength(card)
        val highCardRisk = if (high >= 10) (high - 9) * HIGH_CARD_RISK_WEIGHT else 0
        val spadeControlRisk = if (card.suit == Suit.SPADES && high >= 12) SPADES_RISK_BONUS else 0
        return pointRisk + highCardRisk + spadeControlRisk
    }

    private fun remainingRoundActions(state: HeartsState): Int {
        val cardActions = (HeartsRules.CARDS_PER_HAND - state.tricksPlayed) * HeartsRules.PLAYER_COUNT -
            state.trick.size
        val passActions = if (state.phase == HeartsPhase.PASSING) {
            state.passSelections.count { it == null }
        } else {
            0
        }
        return (cardActions + passActions).coerceAtLeast(1)
    }

    private fun actionCount(state: HeartsState): Long {
        val priorRounds = state.round.toLong() * ACTIONS_PER_ROUND - (state.round / 4).toLong() * PASS_ACTIONS
        val actionsThisRound = when (state.phase) {
            HeartsPhase.PASSING -> state.passSelections.count { it != null }.toLong()
            HeartsPhase.PLAYING, HeartsPhase.COMPLETE -> {
                val passes = if (state.round % 4 == 3) 0L else PASS_ACTIONS
                passes + state.tricksPlayed.toLong() * HeartsRules.PLAYER_COUNT + state.trick.size
            }
        }
        return priorRounds + actionsThisRound
    }

    private fun shuffle(cards: MutableList<Card>, rng: SplitMix64) {
        for (index in cards.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = cards[index]
            cards[index] = cards[other]
            cards[other] = temporary
        }
    }

    private fun mix(hash: Long, value: Long): Long = (hash xor value) * HASH_MULTIPLIER

    private fun cardId(card: Card): Int = card.suit.ordinal * 13 + card.rank

    private const val PASS_CANDIDATE_LIMIT = 8
    private const val PLAYOUT_STEP_CAP = 16
    private const val ESTIMATE_LIMIT = 100
    private const val POINT_RISK_WEIGHT = 20
    private const val HIGH_CARD_RISK_WEIGHT = 3
    private const val SPADES_RISK_BONUS = 20
    private const val VOID_SUIT_BONUS = 25
    private const val PASS_ACTIONS = 4L
    private const val ACTIONS_PER_ROUND = 56L
    private const val HASH_MULTIPLIER = -7046029254386353131L
}
