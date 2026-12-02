package com.datathecodie.witgrid.games.klondike

import com.datathecodie.witgrid.engine.cards.Suit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KlondikePileHighlightTest {
    @Test
    fun stockHasNoHighlightCell() {
        assertNull(klondikePileHighlightIndex(KlondikePile.Stock))
    }

    @Test
    fun everyOtherPileMapsToANonNegativeCell() {
        val piles = listOf(KlondikePile.Waste) +
            Suit.entries.map { KlondikePile.Foundation(it) } +
            (0 until KlondikeBoardLayout.COLUMN_COUNT).map { KlondikePile.Tableau(it) }
        piles.forEach { pile -> assertTrue(requireNotNull(klondikePileHighlightIndex(pile)) >= 0) }
        assertEquals(7, klondikePileHighlightIndex(KlondikePile.Tableau(0)))
    }
}
