package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.SplitMix64

object FreeCellDeal {
    const val DECK_SIZE = Deck.STANDARD_SIZE
    const val TABLEAU_COLUMNS = FreeCellRules.TABLEAU_COLUMNS
    const val FREE_CELL_COUNT = FreeCellRules.FREE_CELL_COUNT

    /**
     * Deals all 52 cards face up round-robin across 8 tableau columns
     * (columns 0..3 receive 7 cards; columns 4..7 receive 6 cards).
     */
    fun deal(puzzle: FreeCellPuzzle): FreeCellState {
        val deck = Deck.shuffled(SplitMix64(puzzle.seed))
        val tableau = List(TABLEAU_COLUMNS) { ArrayList<Card>(7) }
        for (index in deck.indices) {
            tableau[index % TABLEAU_COLUMNS].add(deck[index].withFaceUp(true))
        }
        val freeCells = List<Card?>(FREE_CELL_COUNT) { null }
        val foundations = Suit.entries.associateWith { emptyList<Card>() }
        return FreeCellState(
            puzzle = puzzle,
            tableau = tableau.map { it.toList() },
            freeCells = freeCells,
            foundations = foundations,
            moveCount = 0,
        )
    }
}
