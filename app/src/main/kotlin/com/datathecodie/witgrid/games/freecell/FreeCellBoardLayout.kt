package com.datathecodie.witgrid.games.freecell

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.freecell.FreeCellRules
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.games.cards.CardPileLayout
import com.datathecodie.witgrid.games.cards.CardPileMetrics

internal object FreeCellBoardLayout {
    const val COLUMN_COUNT = FreeCellRules.TABLEAU_COLUMNS

    fun calculate(
        availableWidthDp: Float,
        availableHeightDp: Float,
        tallestTableau: Int,
    ): CardPileMetrics = CardPileLayout.calculate(availableWidthDp, availableHeightDp, tallestTableau, COLUMN_COUNT)

    fun hitAt(
        xDp: Float,
        yDp: Float,
        state: FreeCellState,
        metrics: CardPileMetrics,
        snapForDrop: Boolean,
    ): FreeCellHit? {
        val column = CardPileLayout.columnIndexAt(xDp, metrics, snapGaps = snapForDrop) ?: return null
        if (yDp >= 0f && yDp < metrics.cardHeightDp) {
            return when (column) {
                in 0 until FreeCellRules.FREE_CELL_COUNT -> FreeCellHit.FreeCell(column)
                else -> FreeCellHit.Foundation(Suit.entries[column - FreeCellRules.FREE_CELL_COUNT])
            }
        }
        val tableauTop = metrics.cardHeightDp + metrics.rowGapDp
        if (yDp < tableauTop) return if (snapForDrop) FreeCellHit.Tableau(column, null) else null
        val pile = state.tableau[column]
        if (snapForDrop) return FreeCellHit.Tableau(column, null)
        val geometry = CardPileLayout.columnGeometry(pile, metrics)
        if (!CardPileLayout.containsPileY(geometry, yDp - tableauTop)) return null
        val index = if (pile.isEmpty()) null else CardPileLayout.cardIndexAt(geometry, yDp - tableauTop)
        return FreeCellHit.Tableau(column, index)
    }
}
