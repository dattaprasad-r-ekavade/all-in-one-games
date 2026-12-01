package com.datathecodie.witgrid.games.spider

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderRules
import com.datathecodie.witgrid.engine.spider.SpiderState

internal enum class SpiderTapFeedback {
    NONE,
    SELECTED,
    DESELECTED,
    MOVED,
}

internal data class SpiderTapResult(
    val selection: SpiderSelection?,
    val action: SpiderAction?,
    val feedback: SpiderTapFeedback,
)

internal data class SpiderSelection(val column: Int, val cardIndex: Int)

internal sealed interface SpiderHit {
    data object Stock : SpiderHit
    data class Tableau(val column: Int, val cardIndex: Int?) : SpiderHit
}

internal data class SpiderColumnLabel(
    val topCard: Card?,
    val faceDownCount: Int,
    val selected: Boolean,
)

/** Converts taps and drags into legal Spider actions. */
internal object SpiderBoardInput {
    fun tap(state: SpiderState, selection: SpiderSelection?, hit: SpiderHit): SpiderTapResult {
        validate(state, hit)
        if (isClosed(state)) return result(null, null, SpiderTapFeedback.NONE)
        val active = activeSelection(state, selection)
        if (hit == SpiderHit.Stock) {
            return if (SpiderRules.canDealRow(state)) {
                result(active, SpiderAction.DealRow, SpiderTapFeedback.MOVED)
            } else {
                result(active, null, SpiderTapFeedback.NONE)
            }
        }
        hit as SpiderHit.Tableau
        val move = tableauMove(state, active, hit.column)
        if (move != null) return result(null, move, SpiderTapFeedback.MOVED)
        val next = selectionAt(state, hit)
        return when {
            next == null -> result(active, null, SpiderTapFeedback.NONE)
            next == active -> result(null, null, SpiderTapFeedback.DESELECTED)
            else -> result(next, null, SpiderTapFeedback.SELECTED)
        }
    }

    fun activeSelection(state: SpiderState, selection: SpiderSelection?): SpiderSelection? {
        if (selection == null) return null
        val pile = state.tableau.getOrNull(selection.column) ?: return null
        return selection.takeIf { it.cardIndex in pile.indices && SpiderRules.isValidMovableRun(pile.subList(it.cardIndex, pile.size)) }
    }

    fun selectionAt(state: SpiderState, hit: SpiderHit): SpiderSelection? {
        if (isClosed(state) || hit !is SpiderHit.Tableau) return null
        val pile = state.tableau.getOrNull(hit.column) ?: return null
        val index = hit.cardIndex ?: return null
        if (index !in pile.indices || !pile[index].faceUp) return null
        // The tapped card is the start of the run. A longer face-up run above it stays put,
        // so a shorter suffix can move when the whole run cannot.
        val suffix = pile.subList(index, pile.size)
        if (!SpiderRules.isValidMovableRun(suffix)) return null
        return SpiderSelection(hit.column, index)
    }

    fun accessibilityHit(state: SpiderState, column: Int, selection: SpiderSelection?): SpiderHit.Tableau {
        val pile = state.tableau[column]
        val active = activeSelection(state, selection)
        if (tableauMove(state, active, column) != null) {
            return SpiderHit.Tableau(column, pile.lastIndex.takeIf { it >= 0 })
        }
        return SpiderHit.Tableau(column, selectableRunBase(pile))
    }

    fun selectableRunBase(pile: List<Card>): Int? {
        if (pile.isEmpty() || !pile.last().faceUp) return null
        var base = pile.lastIndex
        while (base > 0 && SpiderRules.isValidMovableRun(pile.subList(base - 1, pile.size))) base--
        return base
    }

    fun selectableRunBases(pile: List<Card>): List<Int> =
        pile.indices.filter { index ->
            pile[index].faceUp && SpiderRules.isValidMovableRun(pile.subList(index, pile.size))
        }

    fun cardsForSelection(state: SpiderState, selection: SpiderSelection?): List<Card> {
        val active = activeSelection(state, selection) ?: return emptyList()
        val pile = state.tableau[active.column]
        return pile.subList(active.cardIndex, pile.size)
    }

    fun isLegalDestination(state: SpiderState, selection: SpiderSelection?, hit: SpiderHit): Boolean =
        !isClosed(state) && hit is SpiderHit.Tableau && tableauMove(state, activeSelection(state, selection), hit.column) != null

    fun dragMove(state: SpiderState, selection: SpiderSelection?, destination: SpiderHit): SpiderAction.CardMove? =
        if (!isClosed(state) && destination is SpiderHit.Tableau) {
            tableauMove(state, activeSelection(state, selection), destination.column)
        } else {
            null
        }

    fun columnLabel(state: SpiderState, column: Int, selection: SpiderSelection?): SpiderColumnLabel {
        val pile = state.tableau[column]
        val active = activeSelection(state, selection)
        return SpiderColumnLabel(
            topCard = pile.lastOrNull(),
            faceDownCount = pile.count { !it.faceUp },
            selected = active?.column == column,
        )
    }

    private fun tableauMove(state: SpiderState, selection: SpiderSelection?, target: Int): SpiderAction.CardMove? {
        val active = selection ?: return null
        if (target !in state.tableau.indices || target == active.column) return null
        val source = state.tableau[active.column]
        val targetPile = state.tableau[target]
        if (active.cardIndex !in source.indices) return null
        val run = source.subList(active.cardIndex, source.size)
        if (!SpiderRules.isValidMovableRun(run) || !SpiderRules.isTableauPlacementLegal(targetPile, run.first())) return null
        return SpiderAction.CardMove(active.column, active.cardIndex, target)
    }

    private fun isClosed(state: SpiderState): Boolean =
        SpiderEngine.isWon(state.puzzle, state) || SpiderEngine.isLost(state.puzzle, state)

    private fun validate(state: SpiderState, hit: SpiderHit) {
        if (hit is SpiderHit.Tableau) {
            require(hit.column in state.tableau.indices) { "Invalid tableau column: ${hit.column}" }
            val index = hit.cardIndex
            require(index == null || index in state.tableau[hit.column].indices) { "Invalid card index: $index" }
        }
    }

    private fun result(selection: SpiderSelection?, action: SpiderAction?, feedback: SpiderTapFeedback) =
        SpiderTapResult(selection, action, feedback)
}
