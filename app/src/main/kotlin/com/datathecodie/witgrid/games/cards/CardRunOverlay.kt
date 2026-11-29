package com.datathecodie.witgrid.games.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Draws a run from its first card's top-left position in the parent, in pixels. */
@Composable
internal fun CardRunOverlay(
    cards: List<Card>,
    topLeft: () -> Offset,
    metrics: CardPileMetrics,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
    selected: Boolean,
) {
    Box(
        modifier = Modifier.offset {
            val position = topLeft()
            IntOffset(position.x.toInt(), position.y.toInt())
        },
    ) {
        cards.forEachIndexed { index, card ->
            Canvas(
                modifier = Modifier
                    .offset(y = (index * metrics.faceUpPeekDp).dp)
                    .size(metrics.cardWidthDp.dp, metrics.cardHeightDp.dp),
            ) {
                drawCardFace(card, selected, legalDest = false, colors, textMeasurer)
            }
        }
    }
}
