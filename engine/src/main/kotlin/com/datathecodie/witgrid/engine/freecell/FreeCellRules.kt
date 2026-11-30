package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit

object FreeCellRules {
    const val ACE_RANK = 1
    const val KING_RANK = 13
    const val MAX_UNDO_STEPS = 10
    const val TABLEAU_COLUMNS = 8
    const val FREE_CELL_COUNT = 4
    const val TOTAL_CARDS = 52

    fun isTableauPlacementLegal(targetColumn: List<Card>, card: Card): Boolean {
        if (targetColumn.isEmpty()) return true
        val top = targetColumn.last()
        return top.faceUp && top.isRed != card.isRed && top.rank == card.rank + 1
    }

    fun isFoundationPlacementLegal(foundations: Map<Suit, List<Card>>, card: Card): Boolean {
        val pile = foundations[card.suit] ?: emptyList()
        if (pile.isEmpty()) return card.rank == ACE_RANK
        return pile.last().rank + 1 == card.rank
    }

    fun isValidRun(run: List<Card>): Boolean {
        if (run.isEmpty()) return false
        if (run.any { !it.faceUp }) return false
        for (index in 0 until run.lastIndex) {
            val current = run[index]
            val next = run[index + 1]
            if (current.isRed == next.isRed || current.rank != next.rank + 1) {
                return false
            }
        }
        return true
    }

    /**
     * Maximum alternating-colour run that can be moved to [targetColumn] using empty free cells
     * and empty tableau columns other than [targetColumn] itself.
     */
    fun maxMovableRunSize(state: FreeCellState, targetColumn: Int): Int {
        require(targetColumn in 0 until TABLEAU_COLUMNS) { "Invalid target column: $targetColumn" }
        val emptyFreeCells = state.freeCells.count { it == null }
        val emptyOtherColumns = (0 until TABLEAU_COLUMNS).count { column ->
            column != targetColumn && state.tableau[column].isEmpty()
        }
        return (emptyFreeCells + 1) shl emptyOtherColumns
    }

    /** A long chain would make every save larger, and each step back needs its own Continue. */
    private fun keepUndoSteps(state: FreeCellState, steps: Int): FreeCellState {
        val previous = state.previousState ?: return state
        return state.copy(previousState = if (steps == 0) null else keepUndoSteps(previous, steps - 1))
    }

    fun applyAction(state: FreeCellState, action: CardMove): FreeCellState {
        val nextUndos = if (state.extraUndos > 0) state.extraUndos - 1 else 0
        // Continue can step back more than once, including after a save.
        val snapshotPrevious = keepUndoSteps(state, MAX_UNDO_STEPS - 1)
        return when (action) {
            is CardMove.TableauToTableau -> applyTableauToTableau(
                state,
                action.fromColumn,
                action.cardIndex,
                action.toColumn,
                snapshotPrevious,
                nextUndos,
            )
            is CardMove.TableauToFreeCell -> applyTableauToFreeCell(
                state,
                action.fromColumn,
                action.freeCellIndex,
                snapshotPrevious,
                nextUndos,
            )
            is CardMove.TableauToFoundation -> applyTableauToFoundation(
                state,
                action.fromColumn,
                snapshotPrevious,
                nextUndos,
            )
            is CardMove.FreeCellToTableau -> applyFreeCellToTableau(
                state,
                action.freeCellIndex,
                action.toColumn,
                snapshotPrevious,
                nextUndos,
            )
            is CardMove.FreeCellToFoundation -> applyFreeCellToFoundation(
                state,
                action.freeCellIndex,
                snapshotPrevious,
                nextUndos,
            )
            is CardMove.FreeCellToFreeCell -> applyFreeCellToFreeCell(
                state,
                action.fromIndex,
                action.toIndex,
                snapshotPrevious,
                nextUndos,
            )
        }
    }

    private fun applyTableauToTableau(
        state: FreeCellState,
        fromColumn: Int,
        cardIndex: Int,
        toColumn: Int,
        snapshotPrevious: FreeCellState,
        nextUndos: Int,
    ): FreeCellState {
        require(fromColumn in 0 until TABLEAU_COLUMNS) { "Invalid source column: $fromColumn" }
        require(toColumn in 0 until TABLEAU_COLUMNS) { "Invalid target column: $toColumn" }
        require(fromColumn != toColumn) { "Source and target column must differ" }
        val sourcePile = state.tableau[fromColumn]
        require(sourcePile.isNotEmpty()) { "Source column $fromColumn is empty" }
        val resolvedIndex = if (cardIndex == -1) sourcePile.lastIndex else cardIndex
        require(resolvedIndex in sourcePile.indices) {
            "Card index $resolvedIndex out of range for column $fromColumn"
        }
        val run = sourcePile.subList(resolvedIndex, sourcePile.size)
        require(isValidRun(run)) { "Selected cards do not form a valid face-up run: $run" }
        val maxRun = maxMovableRunSize(state, toColumn)
        require(run.size <= maxRun) {
            "Run of size ${run.size} exceeds free-space limit $maxRun"
        }
        val baseCard = run.first()
        require(isTableauPlacementLegal(state.tableau[toColumn], baseCard)) {
            "Cannot place run starting with $baseCard onto tableau column $toColumn"
        }

        val nextTableau = state.tableau.toMutableList()
        nextTableau[fromColumn] = sourcePile.subList(0, resolvedIndex).toList()
        nextTableau[toColumn] = state.tableau[toColumn] + run

        return state.copy(
            tableau = nextTableau,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun applyTableauToFreeCell(
        state: FreeCellState,
        fromColumn: Int,
        freeCellIndex: Int,
        snapshotPrevious: FreeCellState,
        nextUndos: Int,
    ): FreeCellState {
        require(fromColumn in 0 until TABLEAU_COLUMNS) { "Invalid source column: $fromColumn" }
        require(freeCellIndex in 0 until FREE_CELL_COUNT) { "Invalid free cell index: $freeCellIndex" }
        val sourcePile = state.tableau[fromColumn]
        require(sourcePile.isNotEmpty()) { "Source column $fromColumn is empty" }
        require(state.freeCells[freeCellIndex] == null) { "Free cell $freeCellIndex is occupied" }
        val card = sourcePile.last()
        require(card.faceUp) { "Top card of column $fromColumn is not face-up" }

        val nextTableau = state.tableau.toMutableList()
        nextTableau[fromColumn] = sourcePile.dropLast(1)
        val nextFreeCells = state.freeCells.toMutableList()
        nextFreeCells[freeCellIndex] = card

        return state.copy(
            tableau = nextTableau,
            freeCells = nextFreeCells,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun applyTableauToFoundation(
        state: FreeCellState,
        fromColumn: Int,
        snapshotPrevious: FreeCellState,
        nextUndos: Int,
    ): FreeCellState {
        require(fromColumn in 0 until TABLEAU_COLUMNS) { "Invalid source column: $fromColumn" }
        val sourcePile = state.tableau[fromColumn]
        require(sourcePile.isNotEmpty()) { "Source column $fromColumn is empty" }
        val card = sourcePile.last()
        require(card.faceUp) { "Top card of column $fromColumn is not face-up" }
        require(isFoundationPlacementLegal(state.foundations, card)) {
            "Cannot place $card onto foundation"
        }

        val nextTableau = state.tableau.toMutableList()
        nextTableau[fromColumn] = sourcePile.dropLast(1)
        val nextFoundations = addCardToFoundation(state.foundations, card)

        return state.copy(
            tableau = nextTableau,
            foundations = nextFoundations,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun applyFreeCellToTableau(
        state: FreeCellState,
        freeCellIndex: Int,
        toColumn: Int,
        snapshotPrevious: FreeCellState,
        nextUndos: Int,
    ): FreeCellState {
        require(freeCellIndex in 0 until FREE_CELL_COUNT) { "Invalid free cell index: $freeCellIndex" }
        require(toColumn in 0 until TABLEAU_COLUMNS) { "Invalid target column: $toColumn" }
        val card = state.freeCells[freeCellIndex]
            ?: throw IllegalArgumentException("Free cell $freeCellIndex is empty")
        require(card.faceUp) { "Card in free cell $freeCellIndex is not face-up" }
        require(isTableauPlacementLegal(state.tableau[toColumn], card)) {
            "Cannot place $card onto tableau column $toColumn"
        }

        val nextFreeCells = state.freeCells.toMutableList()
        nextFreeCells[freeCellIndex] = null
        val nextTableau = state.tableau.toMutableList()
        nextTableau[toColumn] = state.tableau[toColumn] + card

        return state.copy(
            tableau = nextTableau,
            freeCells = nextFreeCells,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun applyFreeCellToFoundation(
        state: FreeCellState,
        freeCellIndex: Int,
        snapshotPrevious: FreeCellState,
        nextUndos: Int,
    ): FreeCellState {
        require(freeCellIndex in 0 until FREE_CELL_COUNT) { "Invalid free cell index: $freeCellIndex" }
        val card = state.freeCells[freeCellIndex]
            ?: throw IllegalArgumentException("Free cell $freeCellIndex is empty")
        require(card.faceUp) { "Card in free cell $freeCellIndex is not face-up" }
        require(isFoundationPlacementLegal(state.foundations, card)) {
            "Cannot place $card onto foundation"
        }

        val nextFreeCells = state.freeCells.toMutableList()
        nextFreeCells[freeCellIndex] = null
        val nextFoundations = addCardToFoundation(state.foundations, card)

        return state.copy(
            freeCells = nextFreeCells,
            foundations = nextFoundations,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun applyFreeCellToFreeCell(
        state: FreeCellState,
        fromIndex: Int,
        toIndex: Int,
        snapshotPrevious: FreeCellState,
        nextUndos: Int,
    ): FreeCellState {
        require(fromIndex in 0 until FREE_CELL_COUNT) { "Invalid source free cell index: $fromIndex" }
        require(toIndex in 0 until FREE_CELL_COUNT) { "Invalid target free cell index: $toIndex" }
        require(fromIndex != toIndex) { "Source and target free cell must differ" }
        val card = state.freeCells[fromIndex]
            ?: throw IllegalArgumentException("Free cell $fromIndex is empty")
        require(state.freeCells[toIndex] == null) { "Free cell $toIndex is occupied" }

        val nextFreeCells = state.freeCells.toMutableList()
        nextFreeCells[fromIndex] = null
        nextFreeCells[toIndex] = card

        return state.copy(
            freeCells = nextFreeCells,
            moveCount = state.moveCount + 1,
            previousState = snapshotPrevious,
            extraUndos = nextUndos,
        )
    }

    private fun addCardToFoundation(
        foundations: Map<Suit, List<Card>>,
        card: Card,
    ): Map<Suit, List<Card>> {
        val nextFoundations = foundations.toMutableMap()
        val currentPile = nextFoundations[card.suit] ?: emptyList()
        nextFoundations[card.suit] = currentPile + card
        return nextFoundations
    }

    fun isWon(state: FreeCellState): Boolean =
        Suit.entries.all { suit -> (state.foundations[suit]?.size ?: 0) == KING_RANK }

    fun totalCardCount(state: FreeCellState): Int =
        state.tableau.sumOf { it.size } +
            state.freeCells.count { it != null } +
            state.foundations.values.sumOf { it.size }

    /**
     * True when no legal non-redundant move exists.
     * Excludes moving an entire column onto an empty column and moving between free cells.
     */
    fun isDeadlocked(state: FreeCellState): Boolean {
        if (isWon(state)) return false

        for (column in 0 until TABLEAU_COLUMNS) {
            val card = state.tableau[column].lastOrNull() ?: continue
            if (card.faceUp && isFoundationPlacementLegal(state.foundations, card)) {
                return false
            }
        }

        for (card in state.freeCells) {
            if (card != null && card.faceUp && isFoundationPlacementLegal(state.foundations, card)) {
                return false
            }
        }

        if (state.freeCells.any { it == null } && state.tableau.any { it.isNotEmpty() }) {
            return false
        }

        for (card in state.freeCells) {
            if (card == null || !card.faceUp) continue
            for (toColumn in 0 until TABLEAU_COLUMNS) {
                if (isTableauPlacementLegal(state.tableau[toColumn], card)) {
                    return false
                }
            }
        }

        for (fromColumn in 0 until TABLEAU_COLUMNS) {
            val pile = state.tableau[fromColumn]
            if (pile.isEmpty()) continue
            for (start in pile.lastIndex downTo 0) {
                val run = pile.subList(start, pile.size)
                if (!isValidRun(run)) break
                val base = run.first()
                for (toColumn in 0 until TABLEAU_COLUMNS) {
                    if (toColumn == fromColumn) continue
                    // Moving an entire column to an empty column only permutes column positions.
                    if (start == 0 && state.tableau[toColumn].isEmpty()) continue
                    if (run.size <= maxMovableRunSize(state, toColumn) &&
                        isTableauPlacementLegal(state.tableau[toColumn], base)
                    ) {
                        return false
                    }
                }
            }
        }

        return true
    }
}
