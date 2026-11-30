package com.datathecodie.witgrid.engine.crazyeights.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.ActionCard
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsEngine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrazyEightsPlaySpecTest {
    // Plan 17.4 gives no play rules; these follow the standard shedding rules named in the task card.

    @Test
    fun cardOfTheActiveSuitIsPlayableAndCardOfNeitherSuitNorRankIsNot() {
        // Top is 9 of hearts, hearts is active. 7 of hearts shares the suit; 4 of clubs shares nothing.
        val sevenHearts = standardCard(Suit.HEARTS, 7)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(sevenHearts, fourClubs), standardCard(Suit.HEARTS, 9), Suit.HEARTS)

        assertEquals(listOf(CrazyEightsAction.Play(sevenHearts.id)), CrazyEightsEngine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(fourClubs.id))
        }
    }

    @Test
    fun cardOfTheTopRankIsPlayableEvenInAnotherSuit() {
        // Top is 9 of hearts. 9 of clubs matches the rank only.
        val nineClubs = standardCard(Suit.CLUBS, 9)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(nineClubs, fourClubs), standardCard(Suit.HEARTS, 9), Suit.HEARTS)

        assertEquals(listOf(CrazyEightsAction.Play(nineClubs.id)), CrazyEightsEngine.legalActions(state))
    }

    @Test
    fun activeSuitSetByAnEightDecidesPlayNotThePrintedSuitOfTheTop() {
        // Top is 8 of clubs, but the eight set spades as the active suit.
        val sevenSpades = standardCard(Suit.SPADES, 7)
        val sevenHearts = standardCard(Suit.HEARTS, 7)
        val state = crazyEightsState(listOf(sevenSpades, sevenHearts), standardCard(Suit.CLUBS, 8), Suit.SPADES)

        assertEquals(listOf(CrazyEightsAction.Play(sevenSpades.id)), CrazyEightsEngine.legalActions(state))
    }

    @Test
    fun playingAPlainCardSetsTheActiveSuitAndPassesTheTurn() {
        val sevenHearts = standardCard(Suit.HEARTS, 7)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(sevenHearts, fourClubs), standardCard(Suit.HEARTS, 9), Suit.HEARTS)

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(sevenHearts.id))

        assertEquals(Suit.HEARTS, after.activeSuit)
        assertEquals(sevenHearts, after.discard.last())
        assertEquals(1, after.currentPlayer)
        assertEquals(1, after.hands[0].size)
        assertTrue(after.hands[0].contains(fourClubs))
    }

    @Test
    fun eightIsWildAndOffersEverySuitAsTheNextSuit() {
        val eightSpades = standardCard(Suit.SPADES, 8)
        // Active suit is clubs and top is 2 of clubs: spades only matches because the eight is wild.
        val fourHearts = standardCard(Suit.HEARTS, 4)
        val state = crazyEightsState(listOf(eightSpades, fourHearts), standardCard(Suit.CLUBS, 2), Suit.CLUBS)

        assertEquals(
            Suit.entries.map { CrazyEightsAction.Play(eightSpades.id, it) },
            CrazyEightsEngine.legalActions(state),
        )
        assertFalse(CrazyEightsEngine.legalActions(state).contains(CrazyEightsAction.Play(eightSpades.id)))
        assertThrows(IllegalArgumentException::class.java) {
            CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(eightSpades.id))
        }

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(eightSpades.id, Suit.DIAMONDS))
        assertEquals(Suit.DIAMONDS, after.activeSuit)
        assertEquals(eightSpades, after.discard.last())
        assertEquals(1, after.currentPlayer)
    }

    @Test
    fun drawIsLegalOnlyWhenNoCardIsPlayable() {
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val blocked = crazyEightsState(listOf(fourClubs), standardCard(Suit.HEARTS, 9), Suit.HEARTS)
        assertEquals(listOf(CrazyEightsAction.Draw), CrazyEightsEngine.legalActions(blocked))

        val open = crazyEightsState(
            listOf(standardCard(Suit.HEARTS, 7), fourClubs),
            standardCard(Suit.HEARTS, 9),
            Suit.HEARTS,
        )
        assertFalse(CrazyEightsEngine.legalActions(open).contains(CrazyEightsAction.Draw))
    }

    @Test
    fun drawTakesExactlyOneCardFromTheTopOfThePileAndPassesTheTurn() {
        // Plan 17.4 does not say whether a drawn card can be played in the same turn.
        // This test assumes it cannot: the turn passes to the next seat after one draw.
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(fourClubs), standardCard(Suit.HEARTS, 9), Suit.HEARTS)
        val nextDraw = state.stock.last()

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Draw)

        assertEquals(2, after.hands[0].size)
        assertTrue(after.hands[0].contains(fourClubs))
        assertTrue(after.hands[0].contains(nextDraw))
        assertEquals(state.stock.size - 1, after.stock.size)
        assertEquals(state.discard, after.discard)
        assertEquals(1, after.currentPlayer)
    }

    @Test
    fun cometIsAnActionCardThatSkipsTheNextSeat() {
        val comet = actionCard(ActionCard.COMET, Suit.HEARTS)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(comet, fourClubs), standardCard(Suit.HEARTS, 7), Suit.HEARTS)
        assertEquals(listOf(CrazyEightsAction.Play(comet.id)), CrazyEightsEngine.legalActions(state))

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(comet.id))

        assertEquals(2, after.currentPlayer)
        assertEquals(1, after.hands[1].size)
        assertEquals(1, after.direction)
        assertEquals(Suit.HEARTS, after.activeSuit)
    }

    @Test
    fun mirrorReversesTheDirectionSoTheTurnGoesBackwards() {
        val mirror = actionCard(ActionCard.MIRROR, Suit.HEARTS)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(mirror, fourClubs), standardCard(Suit.HEARTS, 7), Suit.HEARTS)

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(mirror.id))

        assertEquals(-1, after.direction)
        assertEquals(3, after.currentPlayer)
    }

    @Test
    fun tollMakesTheNextSeatDrawTwoAndTheTurnStillPassesOn() {
        val toll = actionCard(ActionCard.TOLL, Suit.HEARTS)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val seatOne = listOf(standardCard(Suit.SPADES, 3))
        val state = crazyEightsState(
            listOf(toll, fourClubs),
            standardCard(Suit.HEARTS, 7),
            Suit.HEARTS,
            seatOneHand = seatOne,
        )

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(toll.id))

        assertEquals(3, after.hands[1].size)
        assertEquals(
            (seatOne + state.stock.takeLast(2)).map { it.id }.toSet(),
            after.hands[1].map { it.id }.toSet(),
        )
        assertEquals(state.stock.size - 2, after.stock.size)
        assertEquals(2, after.currentPlayer)
    }

    @Test
    fun prismIsWildWithNoFixedSuitAndSetsWhateverSuitIsChosen() {
        val prism = firstActionCard(ActionCard.PRISM)
        val fourClubs = standardCard(Suit.CLUBS, 4)
        val state = crazyEightsState(listOf(prism, fourClubs), standardCard(Suit.HEARTS, 9), Suit.HEARTS)

        assertEquals(
            Suit.entries.map { CrazyEightsAction.Play(prism.id, it) },
            CrazyEightsEngine.legalActions(state),
        )

        val after = CrazyEightsEngine.applyAction(state, CrazyEightsAction.Play(prism.id, Suit.SPADES))
        assertEquals(Suit.SPADES, after.activeSuit)
        assertEquals(1, after.currentPlayer)
    }
}
