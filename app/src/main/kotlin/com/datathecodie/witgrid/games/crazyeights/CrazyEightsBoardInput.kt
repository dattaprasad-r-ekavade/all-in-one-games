package com.datathecodie.witgrid.games.crazyeights

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsRules
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState

internal data class CrazyEightsActiveSuitMarker(
    val suit: Suit,
    val label: CrazyEightsStringSpec,
    @StringRes val discardTemplate: Int,
    @StringRes val discardSuitResourceId: Int,
)

internal fun crazyEightsActiveSuitMarker(state: CrazyEightsState): CrazyEightsActiveSuitMarker {
    val suitLabel = crazyEightsSuitLabel(state.activeSuit)
    return CrazyEightsActiveSuitMarker(
        suit = state.activeSuit,
        label = CrazyEightsStringSpec(
            template = R.string.crazyeights_active_suit,
            argumentResourceIds = listOf(suitLabel),
        ),
        discardTemplate = R.string.crazyeights_discard_accessibility,
        discardSuitResourceId = suitLabel,
    )
}

internal data class CrazyEightsBoardPresentation(
    val humanTurn: Boolean,
    val canDraw: Boolean,
    val stockActionCount: Int,
    val currentPlayer: Int,
    val direction: Int,
    val activeSuitMarker: CrazyEightsActiveSuitMarker,
    val discardCardLabel: CrazyEightsStringSpec,
    val playableCardIds: Set<Int>,
    val suggestedWildCardId: Int?,
)

/** Resolves a hand tap to the engine action represented by that card and suit choice. */
internal object CrazyEightsBoardInput {
    fun playAction(
        state: CrazyEightsState,
        cardId: Int,
        chosenSuit: Suit? = null,
    ): CrazyEightsAction.Play? {
        val action = CrazyEightsAction.Play(cardId, chosenSuit)
        return action.takeIf { it in CrazyEightsRules.legalActions(state) }
    }

    fun canDraw(state: CrazyEightsState): Boolean =
        CrazyEightsAction.Draw in CrazyEightsRules.legalActions(state)

    fun presentation(
        state: CrazyEightsState,
        enabled: Boolean,
        suggestedAction: CrazyEightsAction?,
    ): CrazyEightsBoardPresentation {
        val legalActions = CrazyEightsRules.legalActions(state)
        val suggestedPlay = suggestedAction as? CrazyEightsAction.Play
        return CrazyEightsBoardPresentation(
            humanTurn = enabled && state.currentPlayer == 0 && !CrazyEightsRules.isFinished(state),
            canDraw = CrazyEightsAction.Draw in legalActions,
            stockActionCount = stockActionCount(state),
            currentPlayer = state.currentPlayer,
            direction = state.direction,
            activeSuitMarker = crazyEightsActiveSuitMarker(state),
            discardCardLabel = crazyEightsCardDescription(state.discard.lastOrNull()),
            playableCardIds = legalActions.filterIsInstance<CrazyEightsAction.Play>().mapTo(mutableSetOf()) { it.cardId },
            suggestedWildCardId = suggestedPlay?.cardId?.takeIf { cardId ->
                state.hands[0].any { it.id == cardId && it.isWild }
            },
        )
    }

    fun stockActionCount(state: CrazyEightsState): Int = when {
        CrazyEightsRules.stockWillPass(state) -> 0
        state.stock.isNotEmpty() -> state.stock.size
        else -> state.discard.size - 1
    }
}
