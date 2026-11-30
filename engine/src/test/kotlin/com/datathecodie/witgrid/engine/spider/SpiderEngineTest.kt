package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpiderEngineTest {
    private val engine = SpiderEngine

    private val testPuzzle = SpiderPuzzle(
        bankId = "sp-fixture-1",
        pack = Pack.MEDIUM,
        difficulty = "d1",
        seed = 42L,
    )

    @Test
    fun engineIdAndInitialDealIsNotWonOrLost() {
        assertEquals("spider", engine.id)
        val initial = engine.initialState(testPuzzle)
        assertFalse(engine.isWon(testPuzzle, initial))
        assertFalse(engine.isLost(testPuzzle, initial))
        assertEquals(0, initial.moveCount)
    }

    @Test
    fun illegalMovesThrowIllegalArgumentException() {
        val state = SpiderState(
            puzzle = testPuzzle,
            tableau = listOf(
                listOf(Card(8, Suit.SPADES, true), Card(7, Suit.HEARTS, true)),
                listOf(Card(9, Suit.CLUBS, true)),
                listOf(Card(5, Suit.DIAMONDS, false), Card(4, Suit.SPADES, true)),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
            completedRuns = emptyList(),
            stock = emptyList(),
        )

        // Cannot move mixed-suit run [8S, 7H] together.
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, SpiderAction.CardMove(fromColumn = 0, cardIndex = 0, toColumn = 1))
        }
        // Cannot move to same column.
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, SpiderAction.CardMove(fromColumn = 0, cardIndex = 1, toColumn = 0))
        }
        // Cannot move from empty column.
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, SpiderAction.CardMove(fromColumn = 3, cardIndex = 0, toColumn = 1))
        }
        // Cannot move face-down card.
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, SpiderAction.CardMove(fromColumn = 2, cardIndex = 0, toColumn = 3))
        }
        // Cannot place 4S onto 9C (wrong rank).
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, SpiderAction.CardMove(fromColumn = 2, cardIndex = 1, toColumn = 1))
        }
        // Out-of-range column.
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(state, SpiderAction.CardMove(fromColumn = 10, cardIndex = 0, toColumn = 1))
        }
    }

    @Test
    fun isWonWhenAllEightRunsCompletedAndBoardEmpty() {
        val finalState = SpiderState(
            puzzle = testPuzzle,
            tableau = listOf(
                (13 downTo 2).map { Card(it, Suit.SPADES, true) },
                listOf(Card(1, Suit.SPADES, true)),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
            completedRuns = List(7) { Suit.SPADES },
            stock = emptyList(),
            moveCount = 99,
        )
        assertFalse(engine.isWon(testPuzzle, finalState))

        val won = engine.applyAction(finalState, SpiderAction.CardMove(fromColumn = 1, toColumn = 0))
        assertTrue(engine.isWon(testPuzzle, won))
        assertFalse(engine.isLost(testPuzzle, won))
        assertEquals(8, won.completedRunCount)
    }

    @Test
    fun isLostWhenDeadlockedAfterPlayIncludingEmptyColumnSwap() {
        // Nine single-card columns with non-adjacent ranks and one empty column; stock has 10 cards
        // but DealRow is blocked by the empty column and only redundant whole-column swaps exist.
        val deadlockedAfterMove = SpiderState(
            puzzle = testPuzzle,
            tableau = listOf(
                listOf(Card(2, Suit.SPADES, true)),
                listOf(Card(4, Suit.HEARTS, true)),
                listOf(Card(6, Suit.CLUBS, true)),
                listOf(Card(8, Suit.DIAMONDS, true)),
                listOf(Card(10, Suit.SPADES, true)),
                listOf(Card(12, Suit.HEARTS, true)),
                listOf(Card(2, Suit.CLUBS, true)),
                listOf(Card(4, Suit.DIAMONDS, true)),
                listOf(Card(6, Suit.SPADES, true)),
                emptyList(),
            ),
            completedRuns = emptyList(),
            stock = List(10) { Card(13, Suit.SPADES, false) },
            moveCount = 1,
        )
        assertTrue(engine.isLost(testPuzzle, deadlockedAfterMove))

        // At moveCount == 0, isLost must still be false even on a deadlocked layout.
        assertFalse(engine.isLost(testPuzzle, deadlockedAfterMove.copy(moveCount = 0)))

        // Splitting a two-card column into the empty column is non-redundant (enables DealRow).
        val splittable = deadlockedAfterMove.copy(
            tableau = deadlockedAfterMove.tableau.mapIndexed { idx, col ->
                if (idx == 0) listOf(Card(3, Suit.HEARTS, true), Card(2, Suit.SPADES, true)) else col
            },
        )
        assertFalse(engine.isLost(testPuzzle, splittable))
    }

    @Test
    fun continueRestoresPreviousStateAndSurvivesSaveRoundTrip() {
        // Medium has four copies of each heart and spade. Tops are two ranks apart, and the ten
        // stock cards are fives and kings, so the deal that covers them leaves no legal move.
        val beforeFatalDeal = fullDeckState(
            puzzle = testPuzzle,
            tops = listOf(2, 4, 6, 8, 10, 12, 2, 4, 6, 8).map { Card(it, Suit.SPADES, true) },
            stockCards = List(4) { Card(5, Suit.SPADES, false) } +
                List(4) { Card(5, Suit.HEARTS, false) } +
                List(2) { Card(13, Suit.SPADES, false) },
            moveCount = 5,
        )
        // Suppose column 9 instead had a single card moved away or we trigger a deadlocked state via DealRow
        // where dealt Kings leave no matching ranks (all tops: 13S, 13S, ...; no Queens exist on top).
        val afterDeal = engine.applyAction(beforeFatalDeal, SpiderAction.DealRow)
        // Notice 13S sits on 12H (legal!) — Wait: K on Q is legal to build? No, 12 on 13 is legal, 13 on 12 is NOT!
        // Tops are all 13S, none can sit on anything and stock is empty -> deadlocked!
        assertTrue(engine.isLost(testPuzzle, afterDeal))

        val restored = engine.decodeState(engine.encodeState(afterDeal))
        assertEquals(afterDeal, restored)
        assertNotNull(restored.previousState)
        assertEquals(beforeFatalDeal.tableau, restored.previousState?.tableau)
        assertEquals(beforeFatalDeal.stock, restored.previousState?.stock)
        assertNull(restored.previousState?.previousState)
        assertTrue(engine.isLost(testPuzzle, restored))

        val continued = engine.applyContinue(restored)
        assertFalse(engine.isLost(testPuzzle, continued))
        assertEquals(beforeFatalDeal.tableau, continued.tableau)
        assertEquals(beforeFatalDeal.stock, continued.stock)
        assertEquals(1, continued.extraUndos)
        assertNull(continued.previousState)

        // Next action consumes extraUndos.
        val afterGraceAction = engine.applyAction(continued, SpiderAction.DealRow)
        assertEquals(0, afterGraceAction.extraUndos)
        assertTrue(engine.isLost(testPuzzle, afterGraceAction))
        assertNotNull(afterGraceAction.previousState)
        assertNull(afterGraceAction.previousState?.previousState)

        val secondContinue = engine.applyContinue(afterGraceAction)
        assertFalse(engine.isLost(testPuzzle, secondContinue))
        assertEquals(1, secondContinue.extraUndos)

        val thirdFatal = engine.applyAction(secondContinue, SpiderAction.DealRow)
        val thirdRestored = engine.decodeState(engine.encodeState(thirdFatal))
        assertEquals(0, thirdRestored.extraUndos)
        assertTrue(engine.isLost(testPuzzle, thirdRestored))
        val thirdContinue = engine.applyContinue(thirdRestored)
        assertEquals(1, thirdContinue.extraUndos)
        assertFalse(engine.isLost(testPuzzle, thirdContinue))
        assertEquals(beforeFatalDeal.tableau, thirdContinue.tableau)

        // Continue throws if not lost.
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyContinue(continued)
        }
    }

    @Test
    fun bankCodecAndStateCodecRoundTripsAndValidation() {
        val encoded = engine.encodePuzzle(testPuzzle)
        assertEquals(testPuzzle, engine.decodePuzzle(encoded))

        val seededLine = "sp-test|104|seed=987654|HARD|d3"
        val decoded = engine.decodePuzzle(seededLine)
        assertEquals(987654L, decoded.seed)
        assertEquals(Pack.HARD, decoded.pack)
        assertEquals(104, decoded.size)

        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("sp-bad|52|42|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("sp-bad|104|not-a-seed|EASY|d1")
        }

        val initial = engine.initialState(testPuzzle)
        val afterDeal = engine.applyAction(initial, SpiderAction.DealRow)
        val bytes = engine.encodeState(afterDeal)
        assertEquals(afterDeal, engine.decodeState(bytes))

        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3, 4))
        }
    }

    @Test
    fun eachMoveKeepsOnlyOnePreviousStateAcrossSaveRoundTrip() {
        val initial = fullDeckState(
            puzzle = testPuzzle,
            tops = listOf(
                Card(8, Suit.SPADES, true),
                Card(9, Suit.HEARTS, true),
                Card(7, Suit.SPADES, true),
                Card(10, Suit.SPADES, true),
                Card(11, Suit.SPADES, true),
                Card(12, Suit.SPADES, true),
                Card(13, Suit.SPADES, true),
                Card(10, Suit.HEARTS, true),
                Card(11, Suit.HEARTS, true),
                Card(12, Suit.HEARTS, true),
            ),
            stockCards = emptyList(),
            moveCount = 0,
        )
        val afterFirst = engine.applyAction(
            initial,
            SpiderAction.CardMove(fromColumn = 0, toColumn = 1),
        )
        val afterSecond = engine.applyAction(
            afterFirst,
            SpiderAction.CardMove(fromColumn = 2, toColumn = 1),
        )

        assertNotNull(afterSecond.previousState)
        assertEquals(afterFirst.tableau, afterSecond.previousState?.tableau)
        assertNull(afterSecond.previousState?.previousState)

        val restored = engine.decodeState(engine.encodeState(afterSecond))
        assertNotNull(restored.previousState)
        assertEquals(afterFirst.tableau, restored.previousState?.tableau)
        assertNull(restored.previousState?.previousState)
    }

    /**
     * A position whose tableau and stock together are exactly one pack deck.
     * Leftover cards sit face down under column 0 so the named tops and stock stay visible.
     */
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
}
