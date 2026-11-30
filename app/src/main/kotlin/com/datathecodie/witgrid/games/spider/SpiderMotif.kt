package com.datathecodie.witgrid.games.spider

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.spider.SpiderDeal
import com.datathecodie.witgrid.engine.spider.SpiderState
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawSpiderMotif(colors: WitgridColors) {
    val edge = size.minDimension
    val origin = center - Offset(edge / 2, edge / 2)
    val cardSize = Size(edge * .47f, edge * .62f)
    drawSpiderCard(origin + Offset(edge * .14f, edge * .12f), cardSize, colors.accentSoft, colors)
    drawSpiderCard(origin + Offset(edge * .25f, edge * .20f), cardSize, colors.cardEdge, colors)
    drawSpiderCard(origin + Offset(edge * .36f, edge * .28f), cardSize, colors.card, colors)

    val spade = Path().apply {
        moveTo(origin.x + edge * .595f, origin.y + edge * .40f)
        cubicTo(
            origin.x + edge * .56f, origin.y + edge * .48f,
            origin.x + edge * .44f, origin.y + edge * .54f,
            origin.x + edge * .44f, origin.y + edge * .61f,
        )
        cubicTo(
            origin.x + edge * .44f, origin.y + edge * .69f,
            origin.x + edge * .54f, origin.y + edge * .71f,
            origin.x + edge * .58f, origin.y + edge * .65f,
        )
        lineTo(origin.x + edge * .55f, origin.y + edge * .77f)
        lineTo(origin.x + edge * .64f, origin.y + edge * .77f)
        lineTo(origin.x + edge * .61f, origin.y + edge * .65f)
        cubicTo(
            origin.x + edge * .65f, origin.y + edge * .71f,
            origin.x + edge * .75f, origin.y + edge * .69f,
            origin.x + edge * .75f, origin.y + edge * .61f,
        )
        cubicTo(
            origin.x + edge * .75f, origin.y + edge * .54f,
            origin.x + edge * .63f, origin.y + edge * .48f,
            origin.x + edge * .595f, origin.y + edge * .40f,
        )
        close()
    }
    drawPath(spade, colors.ink)
}

internal fun DrawScope.drawSpiderThumbnail(state: SpiderState, colors: WitgridColors) {
    val edge = size.minDimension
    val origin = center - Offset(edge / 2, edge / 2)
    val slot = Size(edge * .088f, edge * .19f)
    repeat(SpiderDeal.TOTAL_SUIT_RUNS) { index ->
        val suit = state.completedRuns.getOrNull(index)
        val position = origin + Offset(edge * (.075f + index * .109f), edge * .12f)
        val fill = when {
            suit == null -> colors.paper
            suit.isRed -> colors.accent
            else -> colors.ink
        }
        drawSpiderCard(position, slot, fill, colors)
    }

    val stockRows = state.stock.size / SpiderDeal.TABLEAU_COLUMNS
    repeat(stockRows) { index ->
        val position = origin + Offset(edge * (.075f + index * .045f), edge * .39f)
        drawSpiderCard(position, Size(edge * .16f, edge * .12f), colors.accentSoft, colors)
    }
    state.tableau.forEachIndexed { index, pile ->
        val position = origin + Offset(edge * (.075f + index * .086f), edge * .60f)
        val cardSize = Size(edge * .064f, edge * .13f)
        drawSpiderCard(position, cardSize, colors.paper, colors)
        val visible = pile.takeLast(6)
        visible.forEachIndexed { layer, card ->
            val fill = when {
                !card.faceUp -> colors.cardEdge
                card.isRed -> colors.accentSoft
                else -> colors.card
            }
            drawSpiderCard(position + Offset(0f, edge * .042f * layer), cardSize, fill, colors)
        }
    }
}

private fun DrawScope.drawSpiderCard(origin: Offset, face: Size, fill: Color, colors: WitgridColors) {
    val corners = CornerRadius(face.minDimension * .16f)
    drawRoundRect(fill, origin, face, corners)
    drawRoundRect(colors.ink, origin, face, corners, style = Stroke(face.minDimension * .085f))
}
