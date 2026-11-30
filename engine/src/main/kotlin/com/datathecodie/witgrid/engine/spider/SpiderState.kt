package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.cards.Suit

/**
 * In-progress Spider Solitaire play state: 10 tableau columns, completed K->A runs, and stock.
 *
 * [previousState] retains one immediate prior position so Continue can step back after a fatal move.
 * [extraUndos] is a one-action grace counter granted after Continue: [SpiderEngine.applyContinue]
 * restores [previousState] and sets [extraUndos] to one so [SpiderEngine.isLost] remains suppressed
 * for one grace action; the next [SpiderRules.applyAction] decrements it.
 */
data class SpiderState(
    val puzzle: SpiderPuzzle,
    val tableau: List<List<Card>>,
    val completedRuns: List<Suit>,
    val stock: List<Card>,
    val moveCount: Int = 0,
    val previousState: SpiderState? = null,
    val extraUndos: Int = 0,
) {
    val completedRunCount: Int get() = completedRuns.size
    val totalCompletedCards: Int get() = completedRuns.size * Rank.entries.size

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpiderState) return false
        return puzzle == other.puzzle &&
            tableau == other.tableau &&
            completedRuns == other.completedRuns &&
            stock == other.stock &&
            moveCount == other.moveCount &&
            extraUndos == other.extraUndos
    }

    override fun hashCode(): Int {
        var result = puzzle.hashCode()
        result = 31 * result + tableau.hashCode()
        result = 31 * result + completedRuns.hashCode()
        result = 31 * result + stock.hashCode()
        result = 31 * result + moveCount
        result = 31 * result + extraUndos
        return result
    }
}
