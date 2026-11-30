package com.datathecodie.witgrid.engine.spider.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderDeal
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderPuzzle
import com.datathecodie.witgrid.engine.spider.SpiderRules
import com.datathecodie.witgrid.engine.spider.SpiderState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Independent spec tests for plan 17.3 (Spider Solitaire): packs, deck, deal and DealRow. */
class SpiderSpecDealTest {
    private fun puzzle(pack: Pack, seed: Long = 3L) = SpiderPuzzle(
        bankId = "sp-spec-deal",
        pack = pack,
        difficulty = "d1",
        seed = seed,
    )

    @Test
    fun suitsPerPackAreOneTwoFourFour() {
        // Plan 17.3: Easy 1 suit, Medium 2, Hard 4, Expert 4.
        assertEquals(1, SpiderDeal.suitsForPack(Pack.EASY).size)
        assertEquals(2, SpiderDeal.suitsForPack(Pack.MEDIUM).size)
        assertEquals(4, SpiderDeal.suitsForPack(Pack.HARD).size)
        assertEquals(4, SpiderDeal.suitsForPack(Pack.EXPERT).size)
    }

    @Test
    fun deckHas104CardsSplitEvenlyOverThePackSuits() {
        // 104 cards in every pack. Each rank appears 8 times for 1 suit, 4 times for 2 suits,
        // and 2 times for 4 suits, so each suit holds 104 / suit count cards.
        val expectedCopiesPerRank = mapOf(Pack.EASY to 8, Pack.MEDIUM to 4, Pack.HARD to 2, Pack.EXPERT to 2)
        for (pack in Pack.entries) {
            val deck = SpiderDeal.buildDeck(pack)
            assertEquals(104, deck.size, "deck size for $pack")
            assertEquals(SpiderDeal.suitsForPack(pack).toSet(), deck.map { it.suit }.toSet(), "suits for $pack")
            for (suit in SpiderDeal.suitsForPack(pack)) {
                val copies = deck.count { it.suit == suit && it.rank == 13 }
                assertEquals(expectedCopiesPerRank.getValue(pack), copies, "copies of one rank for $pack")
                assertEquals(104 / SpiderDeal.suitsForPack(pack).size, deck.count { it.suit == suit }, "cards of $suit in $pack")
            }
        }
    }

    @Test
    fun dealGivesSixSixSixSixFiveFiveFiveFiveFiveFiveAndFiftyInStock() {
        for (pack in Pack.entries) {
            val state = SpiderDeal.deal(puzzle(pack))
            assertEquals(listOf(6, 6, 6, 6, 5, 5, 5, 5, 5, 5), state.tableau.map { it.size }, "columns for $pack")
            assertEquals(50, state.stock.size, "stock for $pack")
            assertEquals(104, SpiderRules.totalCardCount(state), "total cards for $pack")
            // Every column ends in a face-up card.
            for (column in state.tableau) {
                assertTrue(column.last().faceUp)
            }
        }
    }

    @Test
    fun hardPackStartsWithMoreFaceUpCardsThanEasy() {
        // Plan 17.3: Hard has more face-up cards than Easy. Easy shows only the top card of each column.
        val easyFaceUp = SpiderDeal.deal(puzzle(Pack.EASY)).tableau.sumOf { column -> column.count { it.faceUp } }
        val hardFaceUp = SpiderDeal.deal(puzzle(Pack.HARD)).tableau.sumOf { column -> column.count { it.faceUp } }
        assertEquals(10, easyFaceUp)
        assertTrue(hardFaceUp > easyFaceUp, "Hard face-up $hardFaceUp should exceed Easy $easyFaceUp")
    }

    @Test
    fun sameSeedGivesSameDealAndDifferentSeedGivesDifferentDeal() {
        val first = SpiderDeal.deal(puzzle(Pack.MEDIUM, seed = 9L))
        val repeat = SpiderDeal.deal(puzzle(Pack.MEDIUM, seed = 9L))
        val other = SpiderDeal.deal(puzzle(Pack.MEDIUM, seed = 10L))
        assertEquals(first, repeat)
        assertNotEquals(first.tableau, other.tableau)
    }

    @Test
    fun generateWithSameSeedGivesSamePuzzle() {
        val first = SpiderEngine.generate(SplitMix64(5L), Pack.MEDIUM)
        val second = SpiderEngine.generate(SplitMix64(5L), Pack.MEDIUM)
        assertEquals(first, second)
    }

    @Test
    fun dealRowNeedsNoEmptyColumnAndAddsOneCardToEachOfTenColumns() {
        // Fixture: every column holds one face-up 5H; the stock holds ten face-down 3C.
        val state = SpiderState(
            puzzle = puzzle(Pack.MEDIUM),
            tableau = List(10) { listOf(Card(5, Suit.HEARTS, true)) },
            completedRuns = emptyList(),
            stock = List(10) { Card(3, Suit.CLUBS, false) },
        )

        assertTrue(SpiderRules.canDealRow(state))
        val after = SpiderEngine.applyAction(state, SpiderAction.DealRow)

        assertTrue(after.stock.isEmpty())
        for (column in after.tableau) {
            assertEquals(2, column.size)
            assertEquals(3, column.last().rank)
            assertTrue(column.last().faceUp)
        }
    }

    @Test
    fun dealRowIsBlockedByAnEmptyColumn() {
        // Fixture: same as above, but column 4 is empty.
        val state = SpiderState(
            puzzle = puzzle(Pack.MEDIUM),
            tableau = List(10) { col -> if (col == 4) emptyList() else listOf(Card(5, Suit.HEARTS, true)) },
            completedRuns = emptyList(),
            stock = List(10) { Card(3, Suit.CLUBS, false) },
        )

        assertFalse(SpiderRules.canDealRow(state))
        assertThrows(IllegalArgumentException::class.java) {
            SpiderEngine.applyAction(state, SpiderAction.DealRow)
        }
    }
}
