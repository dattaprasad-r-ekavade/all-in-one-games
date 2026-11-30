package com.datathecodie.witgrid.games.spider

import com.datathecodie.witgrid.engine.spider.SpiderDeal
import com.datathecodie.witgrid.engine.spider.SpiderState
import com.datathecodie.witgrid.games.cards.CardPileLayout
import com.datathecodie.witgrid.games.cards.CardPileMetrics

internal object SpiderBoardLayout {
    const val COLUMN_COUNT = SpiderDeal.TABLEAU_COLUMNS

    fun calculate(availableWidthDp: Float, availableHeightDp: Float, tallestTableau: Int): CardPileMetrics =
        CardPileLayout.calculate(availableWidthDp, availableHeightDp, tallestTableau, COLUMN_COUNT)

    fun hitAt(
        xDp: Float,
        yDp: Float,
        state: SpiderState,
        metrics: CardPileMetrics,
        snapForDrop: Boolean,
    ): SpiderHit? {
        val column = CardPileLayout.columnIndexAt(xDp, metrics, snapGaps = snapForDrop) ?: return null
        if (yDp >= 0f && yDp < metrics.cardHeightDp) {
            return if (column == 0) SpiderHit.Stock else null
        }
        val tableauTop = metrics.cardHeightDp + metrics.rowGapDp
        if (yDp < tableauTop) return if (snapForDrop) SpiderHit.Tableau(column, null) else null
        if (snapForDrop) return SpiderHit.Tableau(column, null)
        val localY = yDp - tableauTop
        val pile = state.tableau[column]
        val geometry = CardPileLayout.columnGeometry(pile, metrics)
        if (!CardPileLayout.containsPileY(geometry, localY)) return null
        val index = if (pile.isEmpty()) null else CardPileLayout.cardIndexAt(geometry, localY)
        return SpiderHit.Tableau(column, index)
    }
}
