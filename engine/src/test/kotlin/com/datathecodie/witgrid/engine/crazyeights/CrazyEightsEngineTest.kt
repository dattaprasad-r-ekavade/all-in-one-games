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
    }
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
