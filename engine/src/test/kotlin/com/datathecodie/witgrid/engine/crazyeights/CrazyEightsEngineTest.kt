package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrazyEightsEngineTest {
    @Test
    fun seededMatchDealsFourHandsAndHasAStableCodec() {
        val match = CrazyEightsEngine.newMatch(501L, Pack.MEDIUM)
        val first = CrazyEightsEngine.initialState(match)
        val second = CrazyEightsEngine.initialState(match)

        assertEquals(first, second)
        assertEquals(4, CrazyEightsEngine.players(match).size)
        assertEquals(listOf(7, 7, 7, 7), first.hands.map { it.size })
        assertEquals(39, first.stock.size)
        assertEquals(1, first.discard.size)
        assertEquals(68, CrazyEightsRules.createDeck().size)
        val suggestion = requireNotNull(CrazyEightsEngine.computerAction(first, Pack.EASY))
        assertTrue(suggestion in CrazyEightsEngine.legalActions(first))
        val encoded = CrazyEightsEngine.encodeState(first)
        val restored = CrazyEightsEngine.decodeState(encoded)
        assertEquals(first, restored)
        assertEquals(match, CrazyEightsEngine.matchOf(restored))
        assertArrayEquals(encoded, CrazyEightsEngine.encodeState(restored))
    }

    @Test
    fun legalActionsMatchSuitRankAndOfferEveryWildSuit() {
        val deck = CrazyEightsRules.createDeck()
        val nineHearts = deck.single { it.suit == Suit.HEARTS && it.rank == 9 }
        val nineClubs = deck.single { it.suit == Suit.CLUBS && it.rank == 9 }
        val eightSpades = deck.single { it.suit == Suit.SPADES && it.rank == 8 }
        val state = fixture(deck, listOf(nineClubs, eightSpades), nineHearts, activeSuit = Suit.HEARTS)

        assertEquals(
            listOf(CrazyEightsAction.Play(nineClubs.id)) + Suit.entries.map {
                CrazyEightsAction.Play(eightSpades.id, it)
            },
            CrazyEightsRules.legalActions(state),
        )
        assertFalse(CrazyEightsRules.canPlay(deck.single { it.suit == Suit.CLUBS && it.rank == 4 }, state))
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsRules.applyAction(state, CrazyEightsAction.Draw)
        }
    }

    @Test
    fun originalActionCardsChangeTurnAndSuit() {
        val deck = CrazyEightsRules.createDeck()
        val comet = deck.single { it.action == ActionCard.COMET && it.suit == Suit.HEARTS }
        val mirror = deck.single { it.action == ActionCard.MIRROR && it.suit == Suit.HEARTS }
        val toll = deck.single { it.action == ActionCard.TOLL && it.suit == Suit.HEARTS }
        val prism = deck.single { it.action == ActionCard.PRISM && it.suit == Suit.HEARTS }
        val sevenHearts = deck.single { it.suit == Suit.HEARTS && it.rank == 7 }
        val state = fixture(deck, listOf(comet, prism), sevenHearts, activeSuit = Suit.HEARTS)

        val afterComet = CrazyEightsRules.applyAction(state, CrazyEightsAction.Play(comet.id))
        assertEquals(2, afterComet.currentPlayer)
        assertEquals(1, afterComet.hands[1].size)
        assertEquals(Suit.HEARTS, afterComet.activeSuit)

        val afterPrism = CrazyEightsRules.applyAction(state, CrazyEightsAction.Play(prism.id, Suit.SPADES))
        assertEquals(1, afterPrism.currentPlayer)
        assertEquals(Suit.SPADES, afterPrism.activeSuit)

        val mirrorState = fixture(deck, listOf(mirror, prism), sevenHearts, activeSuit = Suit.HEARTS)
        val afterMirror = CrazyEightsRules.applyAction(mirrorState, CrazyEightsAction.Play(mirror.id))
        assertEquals(-1, afterMirror.direction)
        assertEquals(3, afterMirror.currentPlayer)

        val sixHearts = deck.single { it.suit == Suit.HEARTS && it.rank == 6 }
        val tollState = fixture(deck, listOf(toll, sixHearts), sevenHearts, activeSuit = Suit.HEARTS)
        val afterToll = CrazyEightsRules.applyAction(tollState, CrazyEightsAction.Play(toll.id))
        assertEquals(2, afterToll.currentPlayer)
        assertEquals(3, afterToll.hands[1].size)
        val totalCardsAfterToll = afterToll.hands.sumOf { it.size } + afterToll.stock.size + afterToll.discard.size
        assertEquals(CrazyEightsRules.TOTAL_CARDS, totalCardsAfterToll)
    }

    @Test
    fun drawAddsOneCardAndNoStockEventuallyEndsInDraw() {
        val deck = CrazyEightsRules.createDeck()
        val top = deck.single { it.suit == Suit.HEARTS && it.rank == 2 }
        val held = deck.filterNot { it.id == top.id }
        val humanCard = held.first { it.suit != Suit.HEARTS && it.rank != 2 && !it.isWild }
        val otherCards = held.filterNot { it.id == humanCard.id }
        val noStock = CrazyEightsState(
            match = CrazyEightsMatch(9L, Pack.EASY),
            hands = listOf(
                listOf(humanCard),
                otherCards.take(22),
                otherCards.drop(22).take(22),
                otherCards.drop(44),
            ),
            stock = emptyList(),
            discard = listOf(top),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
            consecutivePasses = 3,
        )
        assertEquals(listOf(CrazyEightsAction.Draw), CrazyEightsRules.legalActions(noStock))
        val ended = CrazyEightsEngine.applyAction(noStock, CrazyEightsAction.Draw)
        assertEquals(MatchOutcome.DRAW, CrazyEightsEngine.outcome(ended))
        assertNull(CrazyEightsEngine.sideToMove(ended))
        assertTrue(CrazyEightsEngine.legalActions(ended).isEmpty())
    }

    @Test
    fun drawRecyclesDiscardDeterministicallyAndCodecRejectsMalformedData() {
        val deck = CrazyEightsRules.createDeck()
        val top = deck.single { it.suit == Suit.HEARTS && it.rank == 2 }
        val held = deck.filterNot { it.id == top.id }
        val recyclable = held.first { it.suit == Suit.CLUBS && it.rank == 5 }
        val humanCard = held.first { it.id != recyclable.id && it.suit != Suit.HEARTS && it.rank != 2 && !it.isWild }
        val otherCards = held.filterNot { it.id == recyclable.id || it.id == humanCard.id }
        val state = CrazyEightsState(
            match = CrazyEightsMatch(19L, Pack.HARD),
            hands = listOf(
                listOf(humanCard),
                otherCards.take(22),
                otherCards.drop(22).take(22),
                otherCards.drop(44),
            ),
            stock = emptyList(),
            discard = listOf(recyclable, top),
            activeSuit = Suit.HEARTS,
            currentPlayer = 0,
        )

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Draw)
        assertEquals(2, after.hands[0].size)
        assertEquals(listOf(top), after.discard)
        assertEquals(1, after.shuffleCount)
        assertEquals(after, CrazyEightsEngine.applyAction(state, CrazyEightsAction.Draw))
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.decodeState(CrazyEightsEngine.encodeState(state).copyOf(6))
        }
    }

    @Test
    fun lastCardWinsForTheHumanAndEndsTheMatch() {
        val deck = CrazyEightsRules.createDeck()
        val sixHearts = deck.single { it.suit == Suit.HEARTS && it.rank == 6 }
        val sevenHearts = deck.single { it.suit == Suit.HEARTS && it.rank == 7 }
        val state = fixture(deck, listOf(sixHearts), sevenHearts, activeSuit = Suit.HEARTS)

        val won = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sixHearts.id))
        assertEquals(0, won.winner)
        assertEquals(MatchOutcome.WIN, CrazyEightsEngine.outcome(won))
        assertNull(CrazyEightsEngine.sideToMove(won))
        assertTrue(CrazyEightsEngine.legalActions(won).isEmpty())
        assertEquals(won, CrazyEightsEngine.decodeState(CrazyEightsEngine.encodeState(won)))
    }

    @Test
    fun repeatingTollCycleEndsAfterThreeHundredActionsOnTheFewestCards() {
        val deck = CrazyEightsRules.createDeck()
        val aceClubs = deck.single { it.suit == Suit.CLUBS && it.rank == 1 }
        val threeClubs = deck.single { it.suit == Suit.CLUBS && it.rank == 3 }
        val fourClubs = deck.single { it.suit == Suit.CLUBS && it.rank == 4 }
        val nineDiamonds = deck.single { it.suit == Suit.DIAMONDS && it.rank == 9 }
        val diamondsToll = deck.single { it.action == ActionCard.TOLL && it.suit == Suit.DIAMONDS }
        val heartsToll = deck.single { it.action == ActionCard.TOLL && it.suit == Suit.HEARTS }
        val spadesPrism = deck.single { it.action == ActionCard.PRISM && it.suit == Suit.SPADES }
        val named = setOf(aceClubs, threeClubs, fourClubs, nineDiamonds, diamondsToll, heartsToll, spadesPrism)
        val start = CrazyEightsState(
            match = CrazyEightsMatch(31L, Pack.EASY),
            hands = listOf(
                listOf(aceClubs, diamondsToll),
                deck.filterNot { it in named },
                listOf(threeClubs, heartsToll),
                listOf(fourClubs),
            ),
            stock = emptyList(),
            discard = listOf(spadesPrism, nineDiamonds),
            activeSuit = Suit.DIAMONDS,
            currentPlayer = 0,
        )

        fun nextAction(state: CrazyEightsState): CrazyEightsAction = when (state.moveCount % 6) {
            0 -> CrazyEightsAction.Play(diamondsToll.id)
            1 -> CrazyEightsAction.Play(heartsToll.id)
            2 -> CrazyEightsAction.Draw
            3 -> CrazyEightsAction.Play(spadesPrism.id, Suit.DIAMONDS)
            4 -> CrazyEightsAction.Draw
            else -> CrazyEightsAction.Play(nineDiamonds.id)
        }

        var state = start
        repeat(6) { state = CrazyEightsRules.applyAction(state, nextAction(state)) }
        assertEquals(start.copy(moveCount = 6, shuffleCount = 4), state)
        assertEquals(MatchOutcome.ONGOING, CrazyEightsEngine.outcome(state))

        repeat(CrazyEightsRules.ACTION_LIMIT - 6) {
            state = CrazyEightsRules.applyAction(state, nextAction(state))
        }
        assertEquals(start.copy(moveCount = CrazyEightsRules.ACTION_LIMIT, shuffleCount = 200), state)
        assertEquals(MatchOutcome.LOSS, CrazyEightsEngine.outcome(state))
        assertNull(CrazyEightsEngine.sideToMove(state))
        assertTrue(CrazyEightsEngine.legalActions(state).isEmpty())
    }

    @Test
    fun actionLimitScoresFewestCardsAndSavesTheActionCount() {
        val opening = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(3L, Pack.EASY))
        val tied = opening.copy(moveCount = CrazyEightsRules.ACTION_LIMIT)
        assertEquals(MatchOutcome.DRAW, CrazyEightsEngine.outcome(tied))
        assertNull(CrazyEightsEngine.sideToMove(tied))
        assertTrue(CrazyEightsEngine.legalActions(tied).isEmpty())
        val restored = CrazyEightsEngine.decodeState(CrazyEightsEngine.encodeState(tied))
        assertEquals(CrazyEightsRules.ACTION_LIMIT, restored.moveCount)
        assertEquals(tied, restored)
        assertEquals(2, CrazyEightsStateCodec.FORMAT_VERSION)

        assertEquals(MatchOutcome.WIN, CrazyEightsEngine.outcome(withHandSizes(opening, listOf(1, 7, 7, 7))))
        assertEquals(MatchOutcome.LOSS, CrazyEightsEngine.outcome(withHandSizes(opening, listOf(7, 1, 7, 7))))
        assertEquals(MatchOutcome.DRAW, CrazyEightsEngine.outcome(withHandSizes(opening, listOf(1, 1, 7, 7))))
        assertEquals(MatchOutcome.LOSS, CrazyEightsEngine.outcome(withHandSizes(opening, listOf(7, 1, 1, 7))))
    }

    @Test
    fun decodeRejectsAWinnerWhoStillHoldsCardsAndAnEmptyHandWithoutAWinner() {
        val opening = CrazyEightsEngine.initialState(CrazyEightsEngine.newMatch(4L, Pack.EASY))
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.decodeState(CrazyEightsEngine.encodeState(opening.copy(winner = 0)))
        }
        val emptied = opening.copy(
            hands = listOf(emptyList(), opening.hands[1], opening.hands[2], opening.hands[3]),
            stock = opening.stock + opening.hands[0],
        )
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.decodeState(CrazyEightsEngine.encodeState(emptied))
        }
    }
}

private fun withHandSizes(opening: CrazyEightsState, sizes: List<Int>): CrazyEightsState {
    val spare = opening.hands.flatMapIndexed { index, hand -> hand.drop(sizes[index]) }
    return opening.copy(
        hands = opening.hands.mapIndexed { index, hand -> hand.take(sizes[index]) },
        stock = opening.stock + spare,
        moveCount = CrazyEightsRules.ACTION_LIMIT,
    )
}

private fun fixture(
    deck: List<CrazyEightsCard>,
    humanHand: List<CrazyEightsCard>,
    top: CrazyEightsCard,
    activeSuit: Suit,
): CrazyEightsState {
    val usedIds = humanHand.map { it.id }.toSet() + top.id
    val remaining = deck.filterNot { it.id in usedIds }
    return CrazyEightsState(
        match = CrazyEightsMatch(42L, Pack.EASY),
        hands = listOf(humanHand, listOf(remaining[0]), listOf(remaining[1]), listOf(remaining[2])),
        stock = remaining.drop(3),
        discard = listOf(top),
        activeSuit = activeSuit,
        currentPlayer = 0,
    )
}
