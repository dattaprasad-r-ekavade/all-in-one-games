package com.datathecodie.witgrid.engine.cards

import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DeckTest {
    @Test
    fun standardDeckContainsEachCardFaceDownInSuitAndRankOrder() {
        val deck = Deck.standard()
        val expected = listOf('C', 'D', 'H', 'S').flatMap { suit ->
            (1..13).map { rank -> rank to suit }
        }

        assertEquals(Deck.STANDARD_SIZE, deck.size)
        assertEquals(expected, deck.map { it.rank to it.suit.symbol })
        assertTrue(deck.none(Card::faceUp))
    }

    @Test
    fun seededShuffleMatchesTheOriginalDeckOrder() {
        assertShuffle(
            seed = -1L,
            expected = """
            7S 9C TD AD 5D 2C 9H TC 9D JH 6D 6C 4S
            7H 2S KH 9S 8C TH 6S JC 8S 2H QS AH 5S
            3S KD 8H 6H 7D 5H QC 4C 7C 3D 4H 4D JD
            QH 3C KC 8D 2D KS JS TS AS QD AC 5C 3H
            """,
        )
        assertShuffle(
            seed = 1L,
            expected = """
            TH 9C AH 3S 8H JD 5C 5S TC 4H 3C 5D 6S
            4D QH 9H 2D 8C KD 9D AS 7C QC 8S 6C JC
            QD 2S 8D TD 6D 4C KC 7D 5H AD 3D JS KS
            7H 6H 9S QS AC 2C JH 2H 3H KH 7S 4S TS
            """,
        )
    }

    private fun assertShuffle(seed: Long, expected: String) {
        val deck = Deck.shuffled(SplitMix64(seed))
        val labels = deck.map { card ->
            val rank = if (card.rank == 10) "T" else card.rankEnum.symbol
            "$rank${card.suit.symbol}"
        }
        assertEquals(expected.trim().split(Regex("\\s+")), labels)
        assertEquals(Deck.standard().toSet(), deck.toSet())
    }
}
