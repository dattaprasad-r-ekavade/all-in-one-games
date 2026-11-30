package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpiderDealAndRulesTest {
    private fun puzzle(pack: Pack = Pack.MEDIUM, seed: Long = 42L) = SpiderPuzzle(
        bankId = "sp-fixture-${pack.name.lowercase()}",
        pack = pack,
        difficulty = "d1",
        seed = seed,
    )

    @Test
    fun suitsAndDeckCountsMatchPackSpecification() {
        assertEquals(listOf(Suit.SPADES), SpiderDeal.suitsForPack(Pack.EASY))
        assertEquals(listOf(Suit.HEARTS, Suit.SPADES), SpiderDeal.suitsForPack(Pack.MEDIUM))
        assertEquals(Suit.entries, SpiderDeal.suitsForPack(Pack.HARD))
        assertEquals(Suit.entries, SpiderDeal.suitsForPack(Pack.EXPERT))

        for (pack in Pack.entries) {
            val deck = SpiderDeal.buildDeck(pack)
            assertEquals(SpiderDeal.DECK_SIZE, deck.size)
            val expectedSuits = SpiderDeal.suitsForPack(pack)
            val copiesPerSuit = SpiderDeal.TOTAL_SUIT_RUNS / expectedSuits.size
            for (suit in expectedSuits) {
                for (rank in Rank.entries) {
                    assertEquals(copiesPerSuit, deck.count { it.suit == suit && it.rankEnum == rank })
                }
            }
        }
    }

    @Test
    fun dealShapeFaceUpCountsAndDeterminism() {
        val easy = SpiderDeal.deal(puzzle(Pack.EASY, seed = 7L))
        val easyRepeat = SpiderDeal.deal(puzzle(Pack.EASY, seed = 7L))
        val easyOther = SpiderDeal.deal(puzzle(Pack.EASY, seed = 8L))
        assertEquals(easy, easyRepeat)
        assertNotEquals(easy.stock, easyOther.stock)

        for (pack in Pack.entries) {
            val state = SpiderDeal.deal(puzzle(pack, seed = 123L))
            assertEquals(10, state.tableau.size)
            assertEquals(50, state.stock.size)
            assertTrue(state.stock.none { it.faceUp })
            assertTrue(state.completedRuns.isEmpty())
            assertEquals(104, SpiderRules.totalCardCount(state))

            val expectedFaceUp = if (pack == Pack.HARD) 2 else 1
            for (col in 0 until 10) {
                val pile = state.tableau[col]
                val expectedSize = if (col < 4) 6 else 5
                assertEquals(expectedSize, pile.size)
                assertEquals(expectedFaceUp, pile.count { it.faceUp })
                for (idx in 0 until expectedFaceUp) {
                    assertTrue(pile[pile.lastIndex - idx].faceUp)
                }
            }
        }
    }

    @Test
    fun tableauPlacementAllowsMixedSuitsAndAnyCardOnEmpty() {
        val queenHearts = Card(12, Suit.HEARTS, true)
        val jackClubs = Card(11, Suit.CLUBS, true)
        val jackHearts = Card(11, Suit.HEARTS, true)
        val tenSpades = Card(10, Suit.SPADES, true)
        val faceDownTen = Card(10, Suit.SPADES, false)

        assertTrue(SpiderRules.isTableauPlacementLegal(emptyList(), jackClubs))
        assertTrue(SpiderRules.isTableauPlacementLegal(listOf(queenHearts), jackClubs))
        assertTrue(SpiderRules.isTableauPlacementLegal(listOf(queenHearts), jackHearts))
        assertFalse(SpiderRules.isTableauPlacementLegal(listOf(queenHearts), tenSpades))
        assertFalse(SpiderRules.isTableauPlacementLegal(listOf(queenHearts), faceDownTen))
        assertFalse(SpiderRules.isTableauPlacementLegal(listOf(Card(12, Suit.HEARTS, false)), jackClubs))
    }

    @Test
    fun movableRunRequiresFaceUpSameSuitDescending() {
        assertFalse(SpiderRules.isValidMovableRun(emptyList()))
        assertFalse(SpiderRules.isValidMovableRun(listOf(Card(5, Suit.SPADES, false))))
        assertTrue(SpiderRules.isValidMovableRun(listOf(Card(5, Suit.SPADES, true))))
        assertTrue(
            SpiderRules.isValidMovableRun(
                listOf(
                    Card(7, Suit.HEARTS, true),
                    Card(6, Suit.HEARTS, true),
                    Card(5, Suit.HEARTS, true),
                ),
            ),
        )
        assertFalse(
            SpiderRules.isValidMovableRun(
                listOf(
                    Card(7, Suit.HEARTS, true),
                    Card(6, Suit.SPADES, true),
                ),
            ),
        )
        assertFalse(
            SpiderRules.isValidMovableRun(
                listOf(
                    Card(7, Suit.HEARTS, true),
                    Card(5, Suit.HEARTS, true),
                ),
            ),
        )
    }

    @Test
    fun completedSuitRunDetectionAndExtraction() {
        val completeSpades = (13 downTo 1).map { Card(it, Suit.SPADES, true) }
        assertTrue(SpiderRules.hasCompletedSuitRun(completeSpades))

        val mixedAce = (13 downTo 2).map { Card(it, Suit.SPADES, true) } + Card(1, Suit.HEARTS, true)
        assertFalse(SpiderRules.hasCompletedSuitRun(mixedAce))

        val faceDownKing = listOf(Card(13, Suit.SPADES, false)) + (12 downTo 1).map { Card(it, Suit.SPADES, true) }
        assertFalse(SpiderRules.hasCompletedSuitRun(faceDownKing))
    }

    @Test
    fun moveCardAndRunAcrossTableauWithAutoFlipAndCompletion() {
        val state = SpiderState(
            puzzle = puzzle(Pack.MEDIUM),
            tableau = listOf(
                listOf(Card(9, Suit.HEARTS, false), Card(8, Suit.SPADES, true), Card(7, Suit.SPADES, true)),
                listOf(Card(9, Suit.CLUBS, true)),
                (13 downTo 2).map { Card(it, Suit.HEARTS, true) },
                listOf(Card(4, Suit.DIAMONDS, false), Card(1, Suit.HEARTS, true)),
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

        // Move same-suit run [8S, 7S] onto 9C (different suit target is legal).
        val afterRun = SpiderRules.applyAction(state, SpiderAction.CardMove(fromColumn = 0, cardIndex = 1, toColumn = 1))
        assertEquals(listOf(Card(9, Suit.HEARTS, true)), afterRun.tableau[0]) // auto-flipped
        assertEquals(
            listOf(Card(9, Suit.CLUBS, true), Card(8, Suit.SPADES, true), Card(7, Suit.SPADES, true)),
            afterRun.tableau[1],
        )

        // Move single card (default cardIndex = -1) AH onto 2H..KH to complete K->A run.
        val afterComplete = SpiderRules.applyAction(afterRun, SpiderAction.CardMove(fromColumn = 3, toColumn = 2))
        assertTrue(afterComplete.tableau[2].isEmpty())
        assertEquals(listOf(Suit.HEARTS), afterComplete.completedRuns)
        assertEquals(1, afterComplete.completedRunCount)
        assertEquals(13, afterComplete.totalCompletedCards)
        assertEquals(listOf(Card(4, Suit.DIAMONDS, true)), afterComplete.tableau[3])

        // Move single card onto an empty column (any rank allowed, not just King).
        val afterToEmpty = SpiderRules.applyAction(afterComplete, SpiderAction.CardMove(fromColumn = 0, toColumn = 4))
        assertTrue(afterToEmpty.tableau[0].isEmpty())
        assertEquals(listOf(Card(9, Suit.HEARTS, true)), afterToEmpty.tableau[4])
    }

    @Test
    fun dealRowRequiresAllColumnsNonEmptyAndCompletesRunOnAceDeal() {
        val kTo2 = (13 downTo 2).map { Card(it, Suit.SPADES, true) }
        val nonEmptyTableau = List(10) { col ->
            if (col == 0) kTo2 else listOf(Card(5, Suit.HEARTS, true))
        }
        // Stock pops from the end: index 9 goes to column 0, index 8 to column 1, ...
        val stockRow = (0..9).map { idx ->
            if (idx == 9) Card(1, Suit.SPADES, false) else Card(3, Suit.HEARTS, false)
        }
        val state = SpiderState(
            puzzle = puzzle(Pack.MEDIUM),
            tableau = nonEmptyTableau,
            completedRuns = emptyList(),
            stock = stockRow,
        )

        assertTrue(SpiderRules.canDealRow(state))
        val afterDeal = SpiderRules.applyAction(state, SpiderAction.DealRow)
        assertTrue(afterDeal.stock.isEmpty())
        assertTrue(afterDeal.tableau[0].isEmpty()) // K->A completed and removed
        assertEquals(listOf(Suit.SPADES), afterDeal.completedRuns)
        for (col in 1 until 10) {
            assertEquals(2, afterDeal.tableau[col].size)
            assertTrue(afterDeal.tableau[col].last().faceUp)
        }
        assertFalse(SpiderRules.canDealRow(afterDeal))

        // Dealing when an empty column exists throws.
        val emptyColState = state.copy(
            tableau = state.tableau.mapIndexed { idx, col -> if (idx == 5) emptyList() else col },
        )
        assertFalse(SpiderRules.canDealRow(emptyColState))
        assertThrows(IllegalArgumentException::class.java) {
            SpiderRules.applyAction(emptyColState, SpiderAction.DealRow)
        }
    }

    @Test
    fun generatorUsesTheConfiguredDifficultyForEachPack() {
        assertEquals("d1", SpiderGenerator.configFor(Pack.EASY).difficulty)
        assertEquals("d2", SpiderGenerator.configFor(Pack.MEDIUM).difficulty)
        assertEquals("d3", SpiderGenerator.configFor(Pack.HARD).difficulty)
        assertEquals("d4", SpiderGenerator.configFor(Pack.EXPERT).difficulty)
    }

    @Test
    fun bankIdDoesNotChangeTheSeededLayout() {
        for (pack in Pack.entries) {
            val original = puzzle(pack, seed = 123L)
            val generatedId = original.copy(bankId = "SP-${pack.name}-000000000000007b")
            val decoded = SpiderEngine.decodePuzzle(SpiderEngine.encodePuzzle(generatedId))
            val expected = SpiderEngine.initialState(original).copy(puzzle = decoded)
            assertEquals(expected, SpiderEngine.initialState(decoded))
        }
    }
}
