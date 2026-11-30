package com.datathecodie.witgrid.engine.spider.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderDeal
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.engine.spider.SpiderRules
import com.datathecodie.witgrid.engine.spider.SpiderState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Independent spec tests for plan 17.3 (Spider Solitaire): codec round trips and Continue. */
class SpiderSpecCodecTest {
    private fun puzzle(pack: Pack, seed: Long) = SpiderPuzzle(
        bankId = "sp-spec-codec",
        pack = pack,
        difficulty = "d2",
        seed = seed,
    )

    @Test
    fun puzzleCodecRoundTripsForEveryPack() {
        for (pack in Pack.entries) {
            val original = puzzle(pack, seed = 77L)
            assertEquals(original, SpiderEngine.decodePuzzle(SpiderEngine.encodePuzzle(original)))
        }
    }

    @Test
    fun dealtStateCodecRoundTrips() {
        for (pack in Pack.entries) {
            val state = SpiderDeal.deal(puzzle(pack, seed = 31L))
            assertEquals(state, SpiderEngine.decodeState(SpiderEngine.encodeState(state)))
        }
    }

    /**
     * Fixture for a lost game. Tops are two ranks apart and the stock is kings plus two aces,
     * so the deal covers every column and leaves no legal move. The rest of the expert deck is
     * buried face down, because a save must contain the whole pack.
     */
    private val lostPuzzle = puzzle(Pack.EXPERT, seed = 55L)
    private val beforeFatalDeal = fullDeckState(
        puzzle = lostPuzzle,
        tops = listOf(
            Card(2, Suit.CLUBS, true),
            Card(4, Suit.DIAMONDS, true),
            Card(6, Suit.HEARTS, true),
            Card(8, Suit.SPADES, true),
            Card(10, Suit.CLUBS, true),
            Card(12, Suit.DIAMONDS, true),
            Card(2, Suit.HEARTS, true),
            Card(4, Suit.SPADES, true),
            Card(6, Suit.DIAMONDS, true),
            Card(8, Suit.CLUBS, true),
        ),
        stockCards = Suit.entries.flatMap { suit -> List(2) { Card(13, suit, false) } } +
            List(2) { Card(1, Suit.CLUBS, false) },
        moveCount = 5,
    )

    @Test
    fun continueTwiceInARowRestoresPositionAndSurvivesSaveRoundTrips() {
        assertFalse(SpiderEngine.isLost(lostPuzzle, beforeFatalDeal))

        // First fatal deal: the game is lost and the position before the deal is kept in previousState.
        val firstFatal = SpiderEngine.applyAction(beforeFatalDeal, SpiderAction.DealRow)
        assertTrue(SpiderEngine.isLost(lostPuzzle, firstFatal))
        val firstFatalRestored = SpiderEngine.decodeState(SpiderEngine.encodeState(firstFatal))
        assertEquals(firstFatal, firstFatalRestored)
        assertNotNull(firstFatalRestored.previousState)
        assertEquals(beforeFatalDeal.tableau, firstFatalRestored.previousState?.tableau)
        assertEquals(beforeFatalDeal.stock, firstFatalRestored.previousState?.stock)

        // First Continue: back to the position before the deal, not lost, one extra undo granted.
        val firstContinue = SpiderEngine.applyContinue(firstFatalRestored)
        assertFalse(SpiderEngine.isLost(lostPuzzle, firstContinue))
        assertEquals(beforeFatalDeal.tableau, firstContinue.tableau)
        assertEquals(beforeFatalDeal.stock, firstContinue.stock)
        assertEquals(1, firstContinue.extraUndos)
        assertNull(firstContinue.previousState)
        val firstContinueRestored = SpiderEngine.decodeState(SpiderEngine.encodeState(firstContinue))
        assertEquals(firstContinue, firstContinueRestored)

        // The same fatal deal happens again after the Continue.
        val secondFatal = SpiderEngine.applyAction(firstContinueRestored, SpiderAction.DealRow)
        assertTrue(SpiderEngine.isLost(lostPuzzle, secondFatal))
        val secondFatalRestored = SpiderEngine.decodeState(SpiderEngine.encodeState(secondFatal))
        assertEquals(secondFatal, secondFatalRestored)
        // previousState must still hold the position before this second deal, explicitly checked.
        assertNotNull(secondFatalRestored.previousState)
        assertEquals(beforeFatalDeal.tableau, secondFatalRestored.previousState?.tableau)
        assertEquals(beforeFatalDeal.stock, secondFatalRestored.previousState?.stock)

        // Second Continue in a row: legal again, back to the same position, not lost.
        val secondContinue = SpiderEngine.applyContinue(secondFatalRestored)
        assertFalse(SpiderEngine.isLost(lostPuzzle, secondContinue))
        assertEquals(beforeFatalDeal.tableau, secondContinue.tableau)
        assertEquals(beforeFatalDeal.stock, secondContinue.stock)
        assertNull(secondContinue.previousState)
        val secondContinueRestored = SpiderEngine.decodeState(SpiderEngine.encodeState(secondContinue))
        assertEquals(secondContinue, secondContinueRestored)
        assertEquals(beforeFatalDeal.tableau, secondContinueRestored.tableau)
        assertEquals(1, secondContinueRestored.extraUndos)

        // A third fatal deal spends the fresh grace. The position is lost again, and Continue works.
        val thirdFatal = SpiderEngine.applyAction(secondContinueRestored, SpiderAction.DealRow)
        val thirdFatalRestored = SpiderEngine.decodeState(SpiderEngine.encodeState(thirdFatal))
        assertEquals(0, thirdFatalRestored.extraUndos)
        assertTrue(SpiderEngine.isLost(lostPuzzle, thirdFatalRestored))
        val thirdContinue = SpiderEngine.applyContinue(thirdFatalRestored)
        assertEquals(1, thirdContinue.extraUndos)
        assertFalse(SpiderEngine.isLost(lostPuzzle, thirdContinue))
        assertEquals(beforeFatalDeal.tableau, thirdContinue.tableau)
    }

    @Test
    fun decodeRejectsFaceUpStockAndADeckThatDoesNotMatchThePack() {
        val dealt = SpiderDeal.deal(puzzle(Pack.EASY, seed = 3L))
        val faceUpStock = dealt.copy(
            stock = dealt.stock.dropLast(1) + dealt.stock.last().withFaceUp(true),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.decodeState(SpiderEngine.encodeState(faceUpStock))
        }

        val wrongSuit = dealt.copy(
            stock = dealt.stock.dropLast(1) + Card(1, Suit.CLUBS, false),
        )
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.decodeState(SpiderEngine.encodeState(wrongSuit))
        }

        val faceUpInPrevious = dealt.copy(previousState = faceUpStock.copy(previousState = null))
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.decodeState(SpiderEngine.encodeState(faceUpInPrevious))
        }
    }

    private fun fullDeckState(
        puzzle: SpiderPuzzle,
        tops: List<Card>,
        stockCards: List<Card>,
        moveCount: Int,
    ): SpiderState {
        require(tops.size == SpiderRules.TABLEAU_COLUMNS)
        val remaining = SpiderDeal.buildDeck(puzzle.pack).toMutableList()
        fun take(rank: Int, suit: Suit): Card {
            val index = remaining.indexOfFirst { it.rank == rank && it.suit == suit }
            require(index >= 0) { "Deck has no $rank of $suit" }
            return remaining.removeAt(index)
        }
        val topCards = tops.map { take(it.rank, it.suit).withFaceUp(true) }
        val stock = stockCards.map { take(it.rank, it.suit).withFaceUp(false) }
        val buried = remaining.map { it.withFaceUp(false) }
        val tableau = List(SpiderRules.TABLEAU_COLUMNS) { column ->
            if (column == 0) buried + topCards[0] else listOf(topCards[column])
        }
        return SpiderState(
            puzzle = puzzle,
            tableau = tableau,
            completedRuns = emptyList(),
            stock = stock,
            moveCount = moveCount,
        )
    }

    @Test
    fun continueThrowsWhenTheGameIsNotLost() {
        // Before any deal the game is not lost, so Continue is refused.
        val notLost = beforeFatalDeal
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyContinue(notLost)
        }
    }
}
