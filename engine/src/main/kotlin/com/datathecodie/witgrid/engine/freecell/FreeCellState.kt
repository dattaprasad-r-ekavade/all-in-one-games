package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit

/**
 * In-progress FreeCell play state: 8 tableau columns, 4 free cells, and 4 suit foundations.
 *
 * [previousState] retains one immediate prior position so Continue can step back after a fatal move.
 * [extraUndos] is a one-action grace counter granted after Continue (not a spendable undo token):
 * [FreeCellEngine.applyContinue] restores [previousState] and sets [extraUndos] to one so `isLost`
 * remains suppressed for one grace action; the next [FreeCellEngine.applyAction] decrements it.
 */
data class FreeCellState(
    val puzzle: FreeCellPuzzle,
    val tableau: List<List<Card>>,
    val freeCells: List<Card?>,
    val foundations: Map<Suit, List<Card>>,
    val moveCount: Int = 0,
    val previousState: FreeCellState? = null,
    val extraUndos: Int = 0,
) {
    init {
        require(tableau.size == FreeCellRules.TABLEAU_COLUMNS) {
            "Expected ${FreeCellRules.TABLEAU_COLUMNS} tableau columns, got ${tableau.size}"
        }
        require(freeCells.size == FreeCellRules.FREE_CELL_COUNT) {
            "Expected ${FreeCellRules.FREE_CELL_COUNT} free cells, got ${freeCells.size}"
        }
        require(moveCount >= 0) { "Move count must not be negative: $moveCount" }
        require(extraUndos >= 0) { "Extra undos must not be negative: $extraUndos" }
    }

    val totalFoundationCards: Int get() = foundations.values.sumOf { it.size }
    val emptyFreeCellCount: Int get() = freeCells.count { it == null }
    val emptyTableauColumnCount: Int get() = tableau.count { it.isEmpty() }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FreeCellState) return false
        return puzzle == other.puzzle &&
            tableau == other.tableau &&
            freeCells == other.freeCells &&
            foundations == other.foundations &&
            moveCount == other.moveCount &&
            extraUndos == other.extraUndos
    }

    override fun hashCode(): Int {
        var result = puzzle.hashCode()
        result = 31 * result + tableau.hashCode()
        result = 31 * result + freeCells.hashCode()
        result = 31 * result + foundations.hashCode()
        result = 31 * result + moveCount
        result = 31 * result + extraUndos
        return result
    }
}
