package com.datathecodie.witgrid.engine.cards

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CardTest {
    @Test
    fun cardModelAndRanks() {
        val aceOfSpades = Card(1, Suit.SPADES, faceUp = true)
        assertEquals(Rank.ACE, aceOfSpades.rankEnum)
        assertTrue(aceOfSpades.isBlack)
        assertFalse(aceOfSpades.isRed)
        assertTrue(aceOfSpades.faceUp)

        val kingOfHearts = Card(Rank.KING, Suit.HEARTS)
        assertEquals(13, kingOfHearts.rank)
        assertTrue(kingOfHearts.isRed)
        assertFalse(kingOfHearts.faceUp)

        val flipped = kingOfHearts.withFaceUp(true)
        assertTrue(flipped.faceUp)
        assertSame(flipped, flipped.withFaceUp(true))

        assertEquals(Rank.TEN, Rank.fromValue(10))
        assertThrows(IllegalArgumentException::class.java) { Rank.fromValue(0) }
        assertThrows(IllegalArgumentException::class.java) { Card(0, Suit.CLUBS) }
        assertThrows(IllegalArgumentException::class.java) { Card(14, Suit.DIAMONDS) }
    }
}
