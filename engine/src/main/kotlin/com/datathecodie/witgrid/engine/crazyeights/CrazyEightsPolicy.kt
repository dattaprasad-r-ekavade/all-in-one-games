package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack

/**
 * Shedding policy for Crazy Eights.
 *
 * Random playouts barely separate packs: a longer search still samples legal cards, so Medium
 * only just beat Easy. Each pack therefore adds one skill the pack below does not have, and the
 * two middle packs sometimes play the pack below. Scores use the acting hand, the discard, and
 * public hand sizes. They never read another seat's cards or the stock order.
 */
internal object CrazyEightsPolicy {
    fun easyShedScore(state: CrazyEightsState, action: CrazyEightsAction): Int {
        val play = action as? CrazyEightsAction.Play ?: return DRAW_SCORE
        val hand = state.hands[state.currentPlayer]
        val card = playedCard(hand, play)
        if (hand.size == 1) return WIN_SCORE
        val top = state.discard.lastOrNull()
        val heldAfterWild = play.chosenSuit?.let { followCount(hand, card.id, it) } ?: 0
        return when {
            !card.isWild && card.suit == state.activeSuit && card.rank != null -> ACTIVE_NUMBER
            !card.isWild && card.suit == state.activeSuit -> ACTIVE_ACTION
            !card.isWild && card.rank != null && card.rank == top?.rank -> RANK_MATCH
            !card.isWild && card.action != null && card.action == top?.action -> ACTION_MATCH
            card.isWild -> WILD_BASE + heldAfterWild * WILD_HELD
            else -> OFF_SUIT
        }
    }

    fun suitControlScore(state: CrazyEightsState, action: CrazyEightsAction): Int {
        val play = action as? CrazyEightsAction.Play ?: return DRAW_SCORE
        val hand = state.hands[state.currentPlayer]
        val card = playedCard(hand, play)
        if (hand.size == 1) return WIN_SCORE
        val suit = resultingSuit(card, play, state.activeSuit)
        val follow = followCount(hand, card.id, suit)
        val wildsLeft = hand.count { it.id != card.id && it.isWild }
        var score = follow * SUIT_CARD + wildsLeft * WILD_KEPT
        if (follow == 0) score -= EMPTY_SUIT
        if (card.isWild && hasOtherNaturalPlay(state, hand, card.id)) score -= WILD_WASTE
        return score
    }

    /**
     * Penalty for handing the turn to a short hand. Hard only fears a one-card seat.
     * Expert also fears a two-card seat, which is how the pack above Hard pulls ahead.
     */
    fun tempoScore(state: CrazyEightsState, action: CrazyEightsAction, strength: Pack): Int {
        if (strength == Pack.EASY || strength == Pack.MEDIUM) return 0
        val play = action as? CrazyEightsAction.Play ?: return 0
        val hand = state.hands[state.currentPlayer]
        val card = playedCard(hand, play)
        if (hand.size == 1) return 0
        val receiver = receiverSeat(state, card)
        var score = threatPenalty(state.hands[receiver].size, strength)
        if (card.action == ActionCard.TOLL && isThreat(state.hands[victimSeat(state)].size, strength)) {
            score += drawableCount(state).coerceAtMost(TOLL_DRAW) * TOLL_DRAW_BONUS
        }
        return score
    }

    /**
     * Public discard count for the suit this play sets. Urgent when the seat about to play
     * has one or two cards; otherwise it only breaks a tie, so it cannot overturn a longer suit.
     */
    fun denialScore(state: CrazyEightsState, action: CrazyEightsAction): Int {
        val play = action as? CrazyEightsAction.Play ?: return 0
        val hand = state.hands[state.currentPlayer]
        val card = playedCard(hand, play)
        val suit = resultingSuit(card, play, state.activeSuit)
        val discarded = state.discard.count { !it.isWild && it.suit == suit }.coerceAtMost(DENIAL_CAP)
        val perDiscard = when (state.hands[receiverSeat(state, card)].size) {
            0, 1 -> DENIAL_ONE_CARD
            2 -> DENIAL_TWO_CARDS
            else -> DENIAL_QUIET
        }
        return discarded * perDiscard
    }

    /** Keep a rank that can switch into another suit later. One card of value, not a new suit. */
    fun bridgeScore(state: CrazyEightsState, action: CrazyEightsAction): Int {
        val play = action as? CrazyEightsAction.Play ?: return 0
        val hand = state.hands[state.currentPlayer]
        val card = playedCard(hand, play)
        if (card.rank == null || card.isWild) return 0
        val keepsSwitch = hand.any { other ->
            other.id != card.id && !other.isWild && other.rank == card.rank && other.suit != card.suit
        }
        return if (keepsSwitch) BRIDGE_PENALTY else 0
    }

    fun policyScore(state: CrazyEightsState, action: CrazyEightsAction, strength: Pack): Int =
        when (strength) {
            Pack.EASY -> easyShedScore(state, action)
            Pack.MEDIUM -> suitControlScore(state, action)
            Pack.HARD -> suitControlScore(state, action) + tempoScore(state, action, strength)
            Pack.EXPERT ->
                suitControlScore(state, action) +
                    tempoScore(state, action, strength) +
                    denialScore(state, action) +
                    bridgeScore(state, action)
        }

    fun preferredAction(state: CrazyEightsState, strength: Pack): CrazyEightsAction {
        val legal = CrazyEightsRules.legalActions(state)
        check(legal.isNotEmpty()) { "No legal action" }
        if (legal.size == 1) return legal.single()
        val winning = legal.filter { isImmediateWin(state, it) }
        if (winning.isNotEmpty()) return winning.minWith(ACTION_ORDER)
        return legal.minWith(
            compareByDescending<CrazyEightsAction> { policyScore(state, it, strength) }
                .then(ACTION_ORDER),
        )
    }

    fun weakerPack(strength: Pack): Pack? = when (strength) {
        Pack.EASY, Pack.EXPERT -> null
        Pack.MEDIUM -> Pack.EASY
        Pack.HARD -> Pack.MEDIUM
    }

    fun weakMovePercent(strength: Pack): Int = when (strength) {
        Pack.EASY, Pack.EXPERT -> 0
        Pack.MEDIUM -> MEDIUM_WEAK_PERCENT
        Pack.HARD -> HARD_WEAK_PERCENT
    }

    private fun playedCard(hand: List<CrazyEightsCard>, play: CrazyEightsAction.Play): CrazyEightsCard =
        hand.single { it.id == play.cardId }

    private fun hasOtherNaturalPlay(state: CrazyEightsState, hand: List<CrazyEightsCard>, playedId: Int): Boolean =
        hand.any { it.id != playedId && !it.isWild && CrazyEightsRules.canPlay(it, state) }

    private fun followCount(hand: List<CrazyEightsCard>, playedId: Int, suit: Suit): Int =
        hand.count { it.id != playedId && !it.isWild && it.suit == suit }

    private fun resultingSuit(card: CrazyEightsCard, action: CrazyEightsAction.Play, fallback: Suit): Suit =
        action.chosenSuit ?: card.suit ?: fallback

    private fun receiverSeat(state: CrazyEightsState, card: CrazyEightsCard): Int {
        val direction = if (card.action == ActionCard.MIRROR) -state.direction else state.direction
        val next = nextSeat(state.currentPlayer, direction)
        val skipped = card.action == ActionCard.COMET || card.action == ActionCard.TOLL
        return if (skipped) nextSeat(next, direction) else next
    }

    private fun victimSeat(state: CrazyEightsState): Int =
        nextSeat(state.currentPlayer, state.direction)

    private fun nextSeat(player: Int, direction: Int): Int =
        (player + direction + CrazyEightsRules.PLAYER_COUNT) % CrazyEightsRules.PLAYER_COUNT

    private fun threatPenalty(size: Int, strength: Pack): Int = when {
        // A one-card seat can win on its next turn, so Expert must never fear it less than a two-card seat.
        size <= 1 && strength == Pack.EXPERT -> TWO_CARD_THREAT + ONE_CARD_THREAT
        size <= 1 -> ONE_CARD_THREAT
        size == 2 && strength == Pack.EXPERT -> TWO_CARD_THREAT
        else -> 0
    }

    private fun isThreat(size: Int, strength: Pack): Boolean = when {
        size <= 1 -> true
        size == 2 && strength == Pack.EXPERT -> true
        else -> false
    }

    /** Stock size and the buried discard are public. The stock order is not. */
    private fun drawableCount(state: CrazyEightsState): Int =
        state.stock.size + (state.discard.size - 1).coerceAtLeast(0)

    private fun isImmediateWin(state: CrazyEightsState, action: CrazyEightsAction): Boolean =
        action is CrazyEightsAction.Play && state.hands[state.currentPlayer].size == 1

    private val ACTION_ORDER = compareBy<CrazyEightsAction>(
        { (it as? CrazyEightsAction.Play)?.cardId ?: Int.MAX_VALUE },
        { (it as? CrazyEightsAction.Play)?.chosenSuit?.ordinal ?: Int.MAX_VALUE },
    )

    private const val WIN_SCORE = 10_000
    private const val DRAW_SCORE = -1_000
    private const val ACTIVE_NUMBER = 1_000
    private const val ACTIVE_ACTION = 700
    private const val RANK_MATCH = 400
    private const val ACTION_MATCH = 350
    private const val WILD_BASE = 1_100
    private const val WILD_HELD = 20
    private const val OFF_SUIT = 50
    private const val SUIT_CARD = 100
    private const val WILD_KEPT = 40
    private const val EMPTY_SUIT = 80
    private const val WILD_WASTE = 500
    private const val ONE_CARD_THREAT = -600
    private const val TWO_CARD_THREAT = -1_200
    private const val TOLL_DRAW = 2
    private const val TOLL_DRAW_BONUS = 30
    private const val DENIAL_CAP = 10
    private const val DENIAL_ONE_CARD = 80
    private const val DENIAL_TWO_CARDS = 35
    private const val DENIAL_QUIET = 9
    private const val BRIDGE_PENALTY = -70
    private const val MEDIUM_WEAK_PERCENT = 15
    private const val HARD_WEAK_PERCENT = 8
}
