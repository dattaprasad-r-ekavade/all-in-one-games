package com.datathecodie.witgrid.engine.spider.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderDeal
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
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
     * Fixture for a lost game. Ten single-card columns with tops 2,4,6,8,10,12,2,4,6,8 (no two
     * ranks one apart, no empty column), and ten face-down KS in stock. DealRow places a KS on
     * every column, so no move is left and the game is lost. Before the deal the game is not lost.
     */
    private val lostPuzzle = puzzle(Pack.EXPERT, seed = 55L)
    private val beforeFatalDeal = SpiderState(
        puzzle = lostPuzzle,
        tableau = listOf(
            listOf(Card(2, Suit.CLUBS, true)),
            listOf(Card(4, Suit.DIAMONDS, true)),
            listOf(Card(6, Suit.HEARTS, true)),
            listOf(Card(8, Suit.SPADES, true)),
            listOf(Card(10, Suit.CLUBS, true)),
            listOf(Card(12, Suit.DIAMONDS, true)),
            listOf(Card(2, Suit.HEARTS, true)),
            listOf(Card(4, Suit.SPADES, true)),
            listOf(Card(6, Suit.DIAMONDS, true)),
            listOf(Card(8, Suit.CLUBS, true)),
        ),
        completedRuns = emptyList(),
        stock = List(10) { Card(13, Suit.SPADES, false) },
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
