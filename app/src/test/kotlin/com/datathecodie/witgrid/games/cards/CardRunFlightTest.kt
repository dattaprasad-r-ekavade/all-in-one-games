package com.datathecodie.witgrid.games.cards

import androidx.compose.ui.geometry.Offset
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.cards.Suit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CardRunFlightTest {
    @Test
    fun flightCarriesTheRunFromSourceToDestination() {
        val flight = CardRunFlight(
            cards = listOf(Card(Rank.KING, Suit.SPADES, true), Card(Rank.QUEEN, Suit.HEARTS, true)),
            start = Offset(20f, 80f),
            destination = Offset(100f, 40f),
        )

        assertEquals(flight.start, flight.positionAt(0f))
        assertEquals(Offset(40f, 70f), flight.positionAt(0.25f))
        assertEquals(flight.destination, flight.positionAt(1f))
    }
}
