package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.cards.Suit

/**
 * Pure movement, stock-deal, run-completion, win, and deadlock rules for Spider Solitaire.
 */
object SpiderRules {
    const val KING_RANK = 13
    const val ACE_RANK = 1
    const val RUN_LENGTH = 13
    const val TABLEAU_COLUMNS = SpiderDeal.TABLEAU_COLUMNS
    const val TOTAL_SUIT_RUNS = SpiderDeal.TOTAL_SUIT_RUNS
    const val TOTAL_CARDS = SpiderDeal.DECK_SIZE

    /**
     * Returns true when [card] may be placed onto [targetColumn]: any face-up card fits an empty
     * column, and a non-empty column accepts one rank lower than its face-up top regardless of suit.
     */
    fun isTableauPlacementLegal(targetColumn: List<Card>, card: Card): Boolean {
        if (!card.faceUp) return false
        if (targetColumn.isEmpty()) return true
        val top = targetColumn.last()
        return top.faceUp && top.rank == card.rank + 1
    }

    /** Returns true when [run] is non-empty, all face-up, descending by 1, and of a single suit. */
    fun isValidMovableRun(run: List<Card>): Boolean {
        if (run.isEmpty()) return false
        if (run.any { !it.faceUp }) return false
        for (index in 0 until run.lastIndex) {
            val current = run[index]
            val next = run[index + 1]
            if (current.suit != next.suit || current.rank != next.rank + 1) {
                return false
            }
        }
        return true
    }

    /** Returns true when [column] ends with a face-up same-suit run from King down to Ace. */
    fun hasCompletedSuitRun(column: List<Card>): Boolean {
        if (column.size < RUN_LENGTH) return false
        val start = column.size - RUN_LENGTH
        val suit = column[start].suit
        for (offset in 0 until RUN_LENGTH) {
            val card = column[start + offset]
            if (!card.faceUp || card.suit != suit || card.rank != KING_RANK - offset) {
                return false
            }
        }
        return true
    }

    /** Returns true when dealing a row from stock onto all 10 tableau columns is legal. */
    fun canDealRow(state: SpiderState): Boolean =
        state.stock.size >= TABLEAU_COLUMNS && state.tableau.none { it.isEmpty() }

    /** Applies [action] to [state], throwing [IllegalArgumentException] on any illegal action. */
    fun applyAction(state: SpiderState, action: SpiderAction): SpiderState =
        applyAction(state, action, recordHistory = true)

    internal fun applyAction(state: SpiderState, action: SpiderAction, recordHistory: Boolean): SpiderState {
        val nextUndos = if (state.extraUndos > 0) state.extraUndos - 1 else 0
        val snapshotPrevious = if (recordHistory) state.copy(previousState = null) else null
        return when (action) {
            is SpiderAction.CardMove -> applyCardMove(
                state,
                action.fromColumn,
                action.cardIndex,
                action.toColumn,
                snapshotPrevious,
                nextUndos,
            )
            is SpiderAction.DealRow -> applyDealRow(state, snapshotPrevious, nextUndos)
        }
    }

    private fun applyCardMove(
        state: SpiderState,
        fromColumn: Int,
        cardIndex: Int,
        toColumn: Int,
        snapshotPrevious: SpiderState?,
        nextUndos: Int,
    ): SpiderState {
        require(fromColumn in 0 until TABLEAU_COLUMNS) { "Invalid source column: $fromColumn" }
        require(toColumn in 0 until TABLEAU_COLUMNS) { "Invalid target column: $toColumn" }
        require(fromColumn != toColumn) { "Source and target column must differ" }
        val sourcePile = state.tableau[fromColumn]
        require(sourcePile.isNotEmpty()) { "Source column $fromColumn is empty" }
        val resolvedIndex = if (cardIndex == -1) sourcePile.lastIndex else cardIndex
        require(resolvedIndex in sourcePile.indices) { "Card index $resolvedIndex out of range for column $fromColumn" }
        val run = sourcePile.subList(resolvedIndex, sourcePile.size)
        require(isValidMovableRun(run)) { "Selected cards do not form a valid same-suit run: $run" }
        val baseCard = run.first()
        require(isTableauPlacementLegal(state.tableau[toColumn], baseCard)) {
            "Cannot place run starting with $baseCard onto tableau column $toColumn"
        }

        val remainingSource = sourcePile.subList(0, resolvedIndex).toMutableList()
        flipTopIfFaceDown(remainingSource)

        val targetColumn = state.tableau[toColumn].toMutableList()
        targetColumn.addAll(run)
        val nextCompletedRuns = state.completedRuns.toMutableList()
        extractCompletedRuns(targetColumn, nextCompletedRuns)

        val nextTableau = state.tableau.toMutableList()
        nextTableau[fromColumn] = remainingSource
        nextTableau[toColumn] = targetColumn
        return state.copy(
            tableau = nextTableau,
            completedRuns = nextCompletedRuns,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun applyDealRow(
        state: SpiderState,
        snapshotPrevious: SpiderState?,
        nextUndos: Int,
    ): SpiderState {
        require(state.stock.size >= TABLEAU_COLUMNS) { "Not enough cards in stock to deal a row" }
        require(state.tableau.none { it.isEmpty() }) { "Cannot deal from stock while any tableau column is empty" }

        val nextStock = state.stock.toMutableList()
        val nextTableau = state.tableau.map { it.toMutableList() }
        val nextCompletedRuns = state.completedRuns.toMutableList()

        for (column in 0 until TABLEAU_COLUMNS) {
            val dealt = nextStock.removeAt(nextStock.lastIndex).withFaceUp(true)
            nextTableau[column].add(dealt)
            extractCompletedRuns(nextTableau[column], nextCompletedRuns)
        }

        return state.copy(
            tableau = nextTableau,
            completedRuns = nextCompletedRuns,
            stock = nextStock,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun extractCompletedRuns(column: MutableList<Card>, completedRuns: MutableList<Suit>) {
        while (hasCompletedSuitRun(column)) {
            val suit = column[column.size - RUN_LENGTH].suit
            column.subList(column.size - RUN_LENGTH, column.size).clear()
            completedRuns.add(suit)
            flipTopIfFaceDown(column)
        }
    }

    private fun flipTopIfFaceDown(column: MutableList<Card>) {
        if (column.isNotEmpty() && !column.last().faceUp) {
            column[column.lastIndex] = column.last().withFaceUp(true)
        }
    }

    /** Returns true when all 8 K->A runs are cleared and no cards remain in tableau or stock. */
    fun isWon(state: SpiderState): Boolean =
        state.completedRuns.size == TOTAL_SUIT_RUNS &&
            state.tableau.all { it.isEmpty() } &&
            state.stock.isEmpty()

    /** Total number of cards across tableau, stock, and completed runs. */
    fun totalCardCount(state: SpiderState): Int =
        state.tableau.sumOf { it.size } +
            state.stock.size +
            state.completedRuns.size * Rank.entries.size

    /**
     * Returns true when neither a stock deal nor any non-redundant [SpiderAction.CardMove] exists.
     * Moving an entire column (`cardIndex == 0`) into an empty column is excluded because it only
     * permutes columns without exposing cards or enabling a stock deal.
     */
    fun isDeadlocked(state: SpiderState): Boolean {
        if (isWon(state)) return false
        if (canDealRow(state)) return false

        for (from in 0 until TABLEAU_COLUMNS) {
            val pile = state.tableau[from]
            if (pile.isEmpty()) continue
            var start = pile.lastIndex
            while (start >= 0 && pile[start].faceUp) {
                if (start < pile.lastIndex) {
                    val upper = pile[start]
                    val lower = pile[start + 1]
                    if (upper.suit != lower.suit || upper.rank != lower.rank + 1) {
                        break
                    }
                }
                val base = pile[start]
                for (to in 0 until TABLEAU_COLUMNS) {
                    if (to == from) continue
                    if (isTableauPlacementLegal(state.tableau[to], base)) {
                        val isRedundantEmptyMove = start == 0 && state.tableau[to].isEmpty()
                        if (!isRedundantEmptyMove) {
                            return false
                        }
                    }
                }
                start--
            }
        }
        return true
    }
}
