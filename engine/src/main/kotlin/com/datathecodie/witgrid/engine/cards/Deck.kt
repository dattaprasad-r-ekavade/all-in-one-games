package com.datathecodie.witgrid.engine.cards

import com.datathecodie.witgrid.engine.core.SplitMix64

object Deck {
    const val STANDARD_SIZE = 52

    /** Suit-major order, Ace through King. This ordering is part of the seeded deal format. */
    fun standard(): List<Card> = Suit.entries.flatMap { suit ->
        Rank.entries.map { rank -> Card(rank, suit) }
    }

    /** Shuffles a standard deck with the Fisher–Yates sequence used by existing deals. */
    fun shuffled(rng: SplitMix64): List<Card> {
        val deck = standard().toMutableList()
        for (index in deck.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = deck[index]
            deck[index] = deck[other]
            deck[other] = temporary
        }
        return deck
    }
}
