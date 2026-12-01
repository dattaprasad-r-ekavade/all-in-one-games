package com.datathecodie.witgrid.engine.hearts

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome

object HeartsRules {
    const val PLAYER_COUNT = 4
    const val HUMAN_SEAT = 0
    const val CARDS_PER_HAND = 13
    const val PASS_COUNT = 3
    const val POINTS_TO_END = 100
    private val twoOfClubs = Card(2, Suit.CLUBS)
    internal val cardOrder = compareBy<Card>({ it.suit.ordinal }, { it.rank })

    fun strength(card: Card): Int = if (card.rank == 1) 14 else card.rank

    fun outcomeFor(state: HeartsState, playerId: Int): MatchOutcome {
        require(playerId in 0 until PLAYER_COUNT)
        if (state.phase != HeartsPhase.COMPLETE) return MatchOutcome.ONGOING
        val lowest = state.scores.minOrNull() ?: return MatchOutcome.DRAW
        if (state.scores[playerId] > lowest) return MatchOutcome.LOSS
        return if (state.scores.count { it == lowest } > 1) MatchOutcome.DRAW else MatchOutcome.WIN
    }

    fun passingTarget(playerId: Int, round: Int): Int {
        require(playerId in 0 until PLAYER_COUNT)
        require(round >= 0)
        return when (round % 4) {
            0 -> (playerId + 1) % PLAYER_COUNT
            1 -> (playerId + PLAYER_COUNT - 1) % PLAYER_COUNT
            2 -> (playerId + 2) % PLAYER_COUNT
            else -> playerId
        }
    }

    fun legalActions(state: HeartsState): List<HeartsAction> {
        if (state.phase == HeartsPhase.COMPLETE) return emptyList()
        val hand = state.hands[state.turn]
        if (state.phase == HeartsPhase.PASSING) {
            if (state.round % 4 == 3) return listOf(HeartsAction.Pass(emptyList()))
            return combinations(hand.sortedWith(cardOrder), PASS_COUNT).map(HeartsAction::Pass)
        }

        val currentTrick = state.trick.takeIf { it.size < PLAYER_COUNT }.orEmpty()
        val leadSuit = currentTrick.firstOrNull()?.card?.suit
        var playable = if (leadSuit == null) {
            if (state.tricksPlayed == 0 && twoOfClubs in hand) {
                listOf(twoOfClubs)
            } else if (!state.heartsBroken && hand.any { it.suit != Suit.HEARTS }) {
                hand.filter { it.suit != Suit.HEARTS }
            } else {
                hand
            }
        } else {
            val following = hand.filter { it.suit == leadSuit }
            if (following.isNotEmpty()) following else hand
        }
        if (state.tricksPlayed == 0 && currentTrick.isNotEmpty()) {
            val nonPoints = playable.filterNot(::isPointCard)
            if (nonPoints.isNotEmpty()) playable = nonPoints
        }
        return playable.map(HeartsAction::Play)
    }

    fun isPointCard(card: Card): Boolean = card.suit == Suit.HEARTS ||
        (card.suit == Suit.SPADES && card.rank == 12)

    fun points(cards: List<Card>): Int = cards.sumOf { card ->
        when {
            card.suit == Suit.HEARTS -> 1
            card.suit == Suit.SPADES && card.rank == 12 -> 13
            else -> 0
        }
    }

    private fun combinations(cards: List<Card>, count: Int): List<List<Card>> {
        val result = mutableListOf<List<Card>>()
        fun visit(start: Int, chosen: MutableList<Card>) {
            if (chosen.size == count) {
                result += chosen.toList()
                return
            }
            val remaining = count - chosen.size
            for (index in start..cards.size - remaining) {
                chosen.add(cards[index])
                visit(index + 1, chosen)
                chosen.removeAt(chosen.lastIndex)
            }
        }
        if (cards.size >= count) visit(0, mutableListOf())
        return result
    }
}
