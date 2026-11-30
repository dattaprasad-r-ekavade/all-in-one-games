package com.datathecodie.witgrid.games.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellRules
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellState

internal enum class FreeCellTapFeedback {
    NONE,
    SELECTED,
    DESELECTED,
    MOVED,
}

internal data class FreeCellTapResult(
    val selection: FreeCellSelection?,
    val action: CardMove?,
    val feedback: FreeCellTapFeedback,
)

internal sealed interface FreeCellSelection {
    data class Tableau(val column: Int, val cardIndex: Int) : FreeCellSelection
    data class FreeCell(val index: Int) : FreeCellSelection
}

internal sealed interface FreeCellHit {
    data class FreeCell(val index: Int) : FreeCellHit
    data class Foundation(val suit: Suit) : FreeCellHit
    data class Tableau(val column: Int, val cardIndex: Int?) : FreeCellHit
}

internal sealed interface FreeCellPile {
    data class FreeCell(val index: Int) : FreeCellPile
    data class Foundation(val suit: Suit) : FreeCellPile
    data class Tableau(val column: Int) : FreeCellPile
}

internal data class FreeCellPileLabel(
    val topCard: Card?,
    val selected: Boolean,
)

internal object FreeCellBoardInput {
    fun tap(
        state: FreeCellState,
        selection: FreeCellSelection?,
        hit: FreeCellHit,
    ): FreeCellTapResult {
        validate(state, hit)
        if (isClosed(state)) {
            return none(null)
        }
        val current = activeSelection(state, selection)
        return when (hit) {
            is FreeCellHit.FreeCell -> tapFreeCell(state, current, hit.index)
            is FreeCellHit.Foundation -> foundationMove(state, current, hit.suit)?.let(::moved)
                ?: if (current != null) deselected() else none(null)
            is FreeCellHit.Tableau -> tapTableau(state, current, hit)
        }
    }

    fun activeSelection(state: FreeCellState, selection: FreeCellSelection?): FreeCellSelection? {
        return when (selection) {
            null -> null
            is FreeCellSelection.FreeCell -> {
                val card = state.freeCells.getOrNull(selection.index)
                if (card != null && card.faceUp) selection else null
            }
            is FreeCellSelection.Tableau -> {
                val pile = state.tableau.getOrNull(selection.column)
                if (pile == null || selection.cardIndex !in pile.indices || !isSelectable(pile, selection.cardIndex)) {
                    null
                } else {
                    selection
                }
            }
        }
    }

    fun selectionAt(state: FreeCellState, hit: FreeCellHit): FreeCellSelection? {
        if (isClosed(state)) return null
        return when (hit) {
            is FreeCellHit.FreeCell -> {
                val card = state.freeCells.getOrNull(hit.index)
                if (card != null && card.faceUp) FreeCellSelection.FreeCell(hit.index) else null
            }
            is FreeCellHit.Foundation -> null
            is FreeCellHit.Tableau -> {
                val pile = state.tableau.getOrNull(hit.column) ?: return null
                val index = hit.cardIndex ?: return null
                if (isSelectable(pile, index)) FreeCellSelection.Tableau(hit.column, index) else null
            }
        }
    }

    fun isLegalDestination(state: FreeCellState, selection: FreeCellSelection?, hit: FreeCellHit): Boolean =
        dragMove(state, selection, hit) != null

    fun dragMove(state: FreeCellState, selection: FreeCellSelection?, destination: FreeCellHit): CardMove? {
        if (isClosed(state)) return null
        val current = activeSelection(state, selection) ?: return null
        return when (destination) {
            is FreeCellHit.FreeCell -> freeCellMove(state, current, destination.index)
            is FreeCellHit.Foundation -> foundationMove(state, current, destination.suit)
            is FreeCellHit.Tableau -> tableauMove(state, current, destination.column)
        }
    }

    fun cardsForSelection(state: FreeCellState, selection: FreeCellSelection?): List<Card> = when (val current = activeSelection(state, selection)) {
        is FreeCellSelection.FreeCell -> listOfNotNull(state.freeCells.getOrNull(current.index))
        is FreeCellSelection.Tableau -> state.tableau[current.column].drop(current.cardIndex)
        null -> emptyList()
    }

    fun accessibilityHit(state: FreeCellState, pile: FreeCellPile): FreeCellHit = when (pile) {
        is FreeCellPile.FreeCell -> FreeCellHit.FreeCell(pile.index)
        is FreeCellPile.Foundation -> FreeCellHit.Foundation(pile.suit)
        is FreeCellPile.Tableau -> FreeCellHit.Tableau(
            pile.column,
            selectableRunBase(state.tableau.getOrNull(pile.column).orEmpty()),
        )
    }

    fun pileLabel(state: FreeCellState, pile: FreeCellPile, selection: FreeCellSelection?): FreeCellPileLabel {
        val active = activeSelection(state, selection)
        return when (pile) {
            is FreeCellPile.FreeCell -> FreeCellPileLabel(
                state.freeCells.getOrNull(pile.index),
                active is FreeCellSelection.FreeCell && active.index == pile.index,
            )
            is FreeCellPile.Foundation -> FreeCellPileLabel(
                state.foundations[pile.suit].orEmpty().lastOrNull(),
                false,
            )
            is FreeCellPile.Tableau -> FreeCellPileLabel(
                state.tableau.getOrNull(pile.column)?.lastOrNull(),
                active is FreeCellSelection.Tableau && active.column == pile.column,
            )
        }
    }

    /** Every face-up run ending at the top card, shortest first. */
    fun legalSuffixes(pile: List<Card>): List<Int> {
        if (pile.isEmpty()) return emptyList()
        val suffixes = ArrayList<Int>()
        var index = pile.lastIndex
        while (index >= 0 && isSelectable(pile, index)) {
            suffixes.add(index)
            index--
        }
        return suffixes
    }

    fun selectableRunBase(pile: List<Card>): Int? {
        if (pile.isEmpty()) return null
        var base = pile.lastIndex
        while (base > 0 && isSelectable(pile, base - 1)) base--
        return base
    }

    private fun tapFreeCell(state: FreeCellState, current: FreeCellSelection?, index: Int): FreeCellTapResult {
        val move = current?.let { freeCellMove(state, it, index) }
        if (move != null) return moved(move)
        if (current == FreeCellSelection.FreeCell(index)) return deselected()
        val occupant = state.freeCells[index]
        return if (occupant != null && occupant.faceUp) selected(FreeCellSelection.FreeCell(index))
        else if (current != null) deselected() else none(null)
    }

    private fun tapTableau(
        state: FreeCellState,
        current: FreeCellSelection?,
        hit: FreeCellHit.Tableau,
    ): FreeCellTapResult {
        val pile = state.tableau[hit.column]
        val move = current?.let { tableauMove(state, it, hit.column) }
        if (move != null) return moved(move)
        val index = hit.cardIndex
        if (index == null) return if (current != null) deselected() else none(null)
        if (current == FreeCellSelection.Tableau(hit.column, index)) {
            val foundation = foundationMove(state, current, pile[index].suit)
            return foundation?.let(::moved) ?: deselected()
        }
        return if (isSelectable(pile, index)) selected(FreeCellSelection.Tableau(hit.column, index))
        else if (current != null) deselected() else none(null)
    }

    private fun freeCellMove(state: FreeCellState, selection: FreeCellSelection, target: Int): CardMove? {
        if (target !in state.freeCells.indices) return null
        if (state.freeCells[target] != null) return null
        val moving = selectedCard(state, selection) ?: return null
        if (!moving.faceUp) return null
        return when (selection) {
            is FreeCellSelection.FreeCell -> if (selection.index != target) {
                CardMove.FreeCellToFreeCell(selection.index, target)
            } else {
                null
            }
            is FreeCellSelection.Tableau -> {
                val pile = state.tableau.getOrNull(selection.column) ?: return null
                if (selection.cardIndex != pile.lastIndex) return null
                CardMove.TableauToFreeCell(selection.column, target)
            }
        }
    }

    private fun foundationMove(state: FreeCellState, selection: FreeCellSelection?, suit: Suit): CardMove? {
        val card = selectedCard(state, selection) ?: return null
        if (!card.faceUp || card.suit != suit || !FreeCellRules.isFoundationPlacementLegal(state.foundations, card)) {
            return null
        }
        return when (selection) {
            is FreeCellSelection.FreeCell -> CardMove.FreeCellToFoundation(selection.index)
            is FreeCellSelection.Tableau -> if (selection.cardIndex == state.tableau[selection.column].lastIndex) {
                CardMove.TableauToFoundation(selection.column)
            } else {
                null
            }
            null -> null
        }
    }

    private fun tableauMove(state: FreeCellState, selection: FreeCellSelection, target: Int): CardMove? {
        if (target !in state.tableau.indices) return null
        val card = selectedCard(state, selection) ?: return null
        if (!card.faceUp || !FreeCellRules.isTableauPlacementLegal(state.tableau[target], card)) return null
        return when (selection) {
            is FreeCellSelection.FreeCell -> CardMove.FreeCellToTableau(selection.index, target)
            is FreeCellSelection.Tableau -> {
                if (selection.column == target) return null
                val run = state.tableau[selection.column].drop(selection.cardIndex)
                if (!FreeCellRules.isValidRun(run) || run.size > FreeCellRules.maxMovableRunSize(state, target)) null
                else CardMove.TableauToTableau(selection.column, selection.cardIndex, target)
            }
        }
    }

    private fun selectedCard(state: FreeCellState, selection: FreeCellSelection?): Card? = when (selection) {
        is FreeCellSelection.FreeCell -> state.freeCells.getOrNull(selection.index)
        is FreeCellSelection.Tableau -> state.tableau.getOrNull(selection.column)?.getOrNull(selection.cardIndex)
        null -> null
    }

    private fun isSelectable(pile: List<Card>, index: Int): Boolean =
        index in pile.indices && pile[index].faceUp && FreeCellRules.isValidRun(pile.subList(index, pile.size))

    private fun validate(state: FreeCellState, hit: FreeCellHit) {
        when (hit) {
            is FreeCellHit.FreeCell -> require(hit.index in state.freeCells.indices) { "Free cell ${hit.index} outside board" }
            is FreeCellHit.Foundation -> Unit
            is FreeCellHit.Tableau -> {
                require(hit.column in state.tableau.indices) { "Tableau column ${hit.column} outside board" }
                if (hit.cardIndex != null) require(hit.cardIndex in state.tableau[hit.column].indices) {
                    "Card ${hit.cardIndex} outside tableau column ${hit.column}"
                }
            }
        }
    }

    private fun isClosed(state: FreeCellState): Boolean =
        FreeCellEngine.isWon(state.puzzle, state) || FreeCellEngine.isLost(state.puzzle, state)

    private fun none(selection: FreeCellSelection?) = FreeCellTapResult(selection, null, FreeCellTapFeedback.NONE)
    private fun selected(selection: FreeCellSelection) = FreeCellTapResult(selection, null, FreeCellTapFeedback.SELECTED)
    private fun deselected() = FreeCellTapResult(null, null, FreeCellTapFeedback.DESELECTED)
    private fun moved(action: CardMove) = FreeCellTapResult(null, action, FreeCellTapFeedback.MOVED)
}
