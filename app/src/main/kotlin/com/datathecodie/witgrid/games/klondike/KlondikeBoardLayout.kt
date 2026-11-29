package com.datathecodie.witgrid.games.klondike

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.klondike.KlondikeDeal
import com.datathecodie.witgrid.engine.klondike.KlondikeState
import com.datathecodie.witgrid.games.cards.CardPileLayout
import com.datathecodie.witgrid.games.cards.CardPileMetrics

internal object KlondikeBoardLayout {
    const val COLUMN_COUNT = KlondikeDeal.TABLEAU_COLUMNS

    fun calculate(
        availableWidthDp: Float,
        availableHeightDp: Float,
        tallestTableau: Int,
    ): CardPileMetrics = CardPileLayout.calculate(availableWidthDp, availableHeightDp, tallestTableau, COLUMN_COUNT)

    fun hitAt(
        xDp: Float,
        yDp: Float,
        state: KlondikeState,
        metrics: CardPileMetrics,
        snapForDrop: Boolean,
    ): KlondikeHit? {
        val column = CardPileLayout.columnIndexAt(xDp, metrics, snapGaps = snapForDrop) ?: return null
        if (yDp >= 0f && yDp < metrics.cardHeightDp) {
            return when (column) {
                0 -> KlondikeHit.Stock
                1 -> KlondikeHit.Waste
                2 -> null
                else -> KlondikeHit.Foundation(Suit.entries[column - 3])
            }
        }
        val tableauTop = metrics.cardHeightDp + metrics.rowGapDp
        if (yDp < tableauTop) {
            return if (snapForDrop) KlondikeHit.Tableau(column, null) else null
        }
        val localY = yDp - tableauTop
        val pile = state.tableau[column]
        if (snapForDrop) return KlondikeHit.Tableau(column, null)
        val geometry = CardPileLayout.columnGeometry(pile, metrics)
        if (!CardPileLayout.containsPileY(geometry, localY)) return null
        val index = if (pile.isEmpty()) null else CardPileLayout.cardIndexAt(geometry, localY)
        return KlondikeHit.Tableau(column, index)
    }
}
