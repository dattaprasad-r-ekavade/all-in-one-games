package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.SplitMix64

object CrazyEightsRules {
    const val PLAYER_COUNT = 4
    const val SUIT_COUNT = 4
    const val STARTING_HAND_SIZE = 7
    const val ACTION_CARDS_PER_SUIT = 4
    const val TOTAL_CARDS = Deck.STANDARD_SIZE + SUIT_COUNT * ACTION_CARDS_PER_SUIT

    /** A match that is still going after this many actions ends on the fewest cards. */
    const val ACTION_LIMIT = 300

    val players: List<MatchPlayer> = (0 until PLAYER_COUNT).map { MatchPlayer(it, it == 0) }

    fun createDeck(): List<CrazyEightsCard> {
        val standard = Deck.standard().mapIndexed { index, card ->
            CrazyEightsCard(id = index, suit = card.suit, rank = card.rank)
        }
        var nextId = standard.size
        val actions = Suit.entries.flatMap { suit ->
            ActionCard.entries.map { action ->
                CrazyEightsCard(id = nextId++, suit = suit, action = action)
            }
        }
        return standard + actions
    }

    fun legalActions(state: CrazyEightsState): List<CrazyEightsAction> {
        if (isFinished(state)) return emptyList()
        val hand = state.hands[state.currentPlayer]
        val playable = hand.filter { canPlay(it, state) }
        if (playable.isEmpty()) return listOf(CrazyEightsAction.Draw)
        return playable.flatMap { card ->
            if (card.isWild) {
                Suit.entries.map { suit -> CrazyEightsAction.Play(card.id, suit) }
            } else {
                listOf(CrazyEightsAction.Play(card.id))
            }
        }
    }

    fun canPlay(card: CrazyEightsCard, state: CrazyEightsState): Boolean {
        val top = state.discard.lastOrNull() ?: return true
        if (card.isWild) return true
        if (card.suit == state.activeSuit) return true
        if (card.rank != null && card.rank == top.rank) return true
        return card.action != null && card.action == top.action
    }

    /**
     * [recycleRng] shuffles a rebuilt discard during search. Live play leaves it null and keeps
     * the match-seeded recycle, so a saved game draws the same cards again.
     */
    fun applyAction(
        state: CrazyEightsState,
        action: CrazyEightsAction,
        recycleRng: SplitMix64? = null,
    ): CrazyEightsState {
        require(action in legalActions(state)) { "Action is not legal in this position" }
        return when (action) {
            is CrazyEightsAction.Play -> play(state, action, recycleRng)
            CrazyEightsAction.Draw -> drawOrPass(state, recycleRng)
        }
    }

    fun isFinished(state: CrazyEightsState): Boolean =
        state.winner != null ||
            state.consecutivePasses >= PLAYER_COUNT ||
            state.moveCount >= ACTION_LIMIT

    /** [seat] is the player whose win, loss, or draw this result describes. */
    fun outcomeFor(state: CrazyEightsState, seat: Int): MatchOutcome {
        if (!isFinished(state)) return MatchOutcome.ONGOING
        if (state.winner != null) {
            return if (state.winner == seat) MatchOutcome.WIN else MatchOutcome.LOSS
        }
        if (state.moveCount >= ACTION_LIMIT) return fewestCardsOutcome(state, seat)
        return MatchOutcome.DRAW
    }

    fun stockWillPass(state: CrazyEightsState): Boolean =
        state.stock.isEmpty() && state.discard.size <= 1

    private fun fewestCardsOutcome(state: CrazyEightsState, seat: Int): MatchOutcome {
        val fewest = state.hands.minOf { it.size }
        val leaders = state.hands.indices.filter { state.hands[it].size == fewest }
        return when {
            leaders.size == 1 && leaders[0] == seat -> MatchOutcome.WIN
            seat in leaders -> MatchOutcome.DRAW
            else -> MatchOutcome.LOSS
        }
    }

    private fun play(
        state: CrazyEightsState,
        action: CrazyEightsAction.Play,
        recycleRng: SplitMix64?,
    ): CrazyEightsState {
        val player = state.currentPlayer
        val card = state.hands[player].single { it.id == action.cardId }
        var hands = state.hands.mapIndexed { index, hand ->
            if (index == player) hand.filterNot { it.id == card.id } else hand
        }
        val winner = if (hands[player].isEmpty()) player else null
        var direction = state.direction
        var stock = state.stock
        var shuffleCount = state.shuffleCount
        var discard = state.discard
        var nextPlayer = player
        var skipped = false

        when (card.action) {
            ActionCard.COMET -> skipped = true
            ActionCard.MIRROR -> direction = -direction
            ActionCard.TOLL -> {
                val target = nextSeat(player, direction)
                val drawn = drawCards(state, hands, stock, shuffleCount, target, 2, recycleRng)
                hands = drawn.hands
                stock = drawn.stock
                shuffleCount = drawn.shuffleCount
                discard = drawn.discard
                skipped = true
            }
            ActionCard.PRISM, null -> Unit
        }
        if (winner == null) {
            nextPlayer = nextSeat(player, direction)
            if (skipped) nextPlayer = nextSeat(nextPlayer, direction)
        }
        val activeSuit = action.chosenSuit ?: card.suit ?: state.activeSuit
        return state.copy(
            hands = hands,
            stock = stock,
            discard = discard + card,
            activeSuit = activeSuit,
            currentPlayer = nextPlayer,
            direction = direction,
            winner = winner,
            consecutivePasses = 0,
            shuffleCount = shuffleCount,
            moveCount = state.moveCount + 1,
        )
    }

    private fun drawOrPass(state: CrazyEightsState, recycleRng: SplitMix64?): CrazyEightsState {
        val player = state.currentPlayer
        val drawn = drawCards(state, state.hands, state.stock, state.shuffleCount, player, 1, recycleRng)
        return state.copy(
            hands = drawn.hands,
            stock = drawn.stock,
            discard = drawn.discard,
            currentPlayer = nextSeat(player, state.direction),
            consecutivePasses = if (drawn.cardsDrawn == 0) state.consecutivePasses + 1 else 0,
            shuffleCount = drawn.shuffleCount,
            moveCount = state.moveCount + 1,
        )
    }

    private fun drawCards(
        state: CrazyEightsState,
        originalHands: List<List<CrazyEightsCard>>,
        originalStock: List<CrazyEightsCard>,
        originalShuffleCount: Int,
        player: Int,
        count: Int,
        recycleRng: SplitMix64?,
    ): DrawResult {
        var hands = originalHands
        var stock = originalStock
        var shuffleCount = originalShuffleCount
        var discard = state.discard
        var drawnCount = 0
        repeat(count) {
            if (stock.isEmpty() && discard.size > 1) {
                val recyclable = discard.dropLast(1)
                val rng = recycleRng ?: SplitMix64(state.match.seed xor (shuffleCount.toLong() + RECYCLE_SEED_OFFSET))
                stock = shuffle(recyclable, rng)
                discard = listOf(discard.last())
                shuffleCount++
            }
            val card = stock.lastOrNull() ?: return@repeat
            stock = stock.dropLast(1)
            hands = hands.mapIndexed { index, hand -> if (index == player) hand + card else hand }
            drawnCount++
        }
        return DrawResult(hands, stock, shuffleCount, drawnCount, discard)
    }

    private fun shuffle(cards: List<CrazyEightsCard>, rng: SplitMix64): List<CrazyEightsCard> {
        val shuffled = cards.toMutableList()
        for (index in shuffled.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = shuffled[index]
            shuffled[index] = shuffled[other]
            shuffled[other] = temporary
        }
        return shuffled
    }

    private fun nextSeat(player: Int, direction: Int): Int =
        (player + direction + PLAYER_COUNT) % PLAYER_COUNT

    private data class DrawResult(
        val hands: List<List<CrazyEightsCard>>,
        val stock: List<CrazyEightsCard>,
        val shuffleCount: Int,
        val cardsDrawn: Int,
        val discard: List<CrazyEightsCard>,
    )

    private const val RECYCLE_SEED_OFFSET = -7046029254386353131L
}
