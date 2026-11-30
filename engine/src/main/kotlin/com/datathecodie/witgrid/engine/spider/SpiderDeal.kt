package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Deterministic 104-card Spider Solitaire deck construction and initial deal.
 */
object SpiderDeal {
    const val DECK_SIZE = Deck.STANDARD_SIZE * 2
    const val TABLEAU_COLUMNS = 10
    const val STOCK_SIZE = 50
    const val TOTAL_SUIT_RUNS = 8
    private const val TABLEAU_DEAL_ROUNDS = 6
    private const val SIXTH_ROUND_COLUMNS = 4

    /** Distinct suits used by [pack]: 1 for Easy, 2 for Medium, 4 for Hard and Expert. */
    fun suitsForPack(pack: Pack): List<Suit> = when (pack) {
        Pack.EASY -> listOf(Suit.SPADES)
        Pack.MEDIUM -> listOf(Suit.HEARTS, Suit.SPADES)
        Pack.HARD, Pack.EXPERT -> Suit.entries
    }

    /** Unshuffled 104-card deck (8 full Ace..King suit sets) for [pack]. */
    fun buildDeck(pack: Pack): List<Card> {
        val suits = suitsForPack(pack)
        val copiesPerSuit = TOTAL_SUIT_RUNS / suits.size
        return buildList(DECK_SIZE) {
            repeat(copiesPerSuit) {
                for (suit in suits) {
                    for (rank in Rank.entries) {
                        add(Card(rank, suit))
                    }
                }
            }
        }
    }

    /** Deals 54 cards to 10 tableau columns and 50 cards to stock using [puzzle]'s seed. */
    fun deal(puzzle: SpiderPuzzle): SpiderState {
        if (puzzle.bankId.startsWith("SP-${puzzle.pack.name}-")) {
            val constructed = SpiderReverseDealBuilder.construct(puzzle)
            SpiderSolver.rememberKnownWinningLine(constructed.state, constructed.winningMoves)
            return constructed.state
        }

        val deck = buildDeck(puzzle.pack).toMutableList()
        val rng = SplitMix64(puzzle.seed)
        for (index in deck.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = deck[index]
            deck[index] = deck[other]
            deck[other] = temporary
        }

        // First 4 columns receive 6 cards each; remaining 6 columns receive 5 cards each.
        val tableau = List(TABLEAU_COLUMNS) { ArrayList<Card>() }
        var cardIndex = 0
        for (round in 0 until TABLEAU_DEAL_ROUNDS) {
            val columnLimit = if (round == TABLEAU_DEAL_ROUNDS - 1) SIXTH_ROUND_COLUMNS else TABLEAU_COLUMNS
            for (column in 0 until columnLimit) {
                tableau[column].add(deck[cardIndex++])
            }
        }

        // Hard deals 4 suits with 2 face-up cards per column; other packs deal 1 face-up card.
        val faceUpPerColumn = if (puzzle.pack == Pack.HARD) 2 else 1
        for (column in 0 until TABLEAU_COLUMNS) {
            val pile = tableau[column]
            val firstFaceUpIndex = pile.size - minOf(pile.size, faceUpPerColumn)
            for (index in firstFaceUpIndex until pile.size) {
                pile[index] = pile[index].withFaceUp(true)
            }
        }

        // Reverse remaining 50 cards so deck[54] sits at stock.last() and deals first.
        val stock = deck.subList(cardIndex, DECK_SIZE).asReversed().map { it.withFaceUp(false) }

        return SpiderState(
            puzzle = puzzle,
            tableau = tableau.map { it.toList() },
            completedRuns = emptyList(),
            stock = stock,
            moveCount = 0,
        )
    }
}
