package com.datathecodie.witgrid.games.freecell

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawFreeCellMotif(colors: WitgridColors) {
    val edge = size.minDimension
    val origin = center - Offset(edge / 2, edge / 2)
    val face = Size(edge * .16f, edge * .22f)
    repeat(4) { column ->
        val x = edge * (.10f + column * .214f)
        drawFreeCellSlot(origin + Offset(x, edge * .11f), face, colors.paper, colors)
        repeat(4 - column) { layer ->
            val y = edge * (.43f + layer * .083f)
            val fill = if ((column + layer) % 2 == 0) colors.accentSoft else colors.card
            drawFreeCellSlot(origin + Offset(x, y), face, fill, colors)
            drawCircle(
                color = if ((column + layer) % 2 == 0) colors.accent else colors.ink,
                radius = edge * .025f,
                center = origin + Offset(x + face.width / 2, y + edge * .045f),
            )
        }
    }
}

internal fun DrawScope.drawFreeCellThumbnail(state: FreeCellState, colors: WitgridColors) {
    val edge = size.minDimension
    val origin = center - Offset(edge / 2, edge / 2)
    val slot = Size(edge * .084f, edge * .19f)
    state.freeCells.forEachIndexed { index, card ->
        val position = origin + Offset(edge * (.06f + index * .10f), edge * .13f)
        drawFreeCellSlot(position, slot, colors.paper, colors)
        if (card != null) {
            val mark = position + Offset(slot.width / 2, slot.height / 2)
            drawCircle(if (card.isRed) colors.accent else colors.ink, slot.width * .28f, mark)
        }
    }
    Suit.entries.forEachIndexed { index, suit ->
        val position = origin + Offset(edge * (.55f + index * .10f), edge * .13f)
        drawFreeCellSlot(position, slot, colors.paper, colors)
        val count = state.foundations[suit].orEmpty().size
        if (count > 0) {
            val height = slot.height * .78f * count / Rank.entries.size
            drawRoundRect(
                color = if (suit.isRed) colors.accent else colors.ink,
                topLeft = position + Offset(slot.width * .15f, slot.height * .89f - height),
                size = Size(slot.width * .70f, height),
                cornerRadius = CornerRadius(slot.width * .10f),
            )
        }
    }

    state.tableau.forEachIndexed { index, pile ->
        val position = origin + Offset(edge * (.06f + index * .115f), edge * .46f)
        val face = Size(edge * .084f, edge * .17f)
        if (pile.isEmpty()) drawFreeCellSlot(position, face, colors.paper, colors)
        pile.takeLast(7).forEachIndexed { layer, card ->
            val offset = position + Offset(0f, edge * .044f * layer)
            drawFreeCellSlot(offset, face, if (card.isRed) colors.accentSoft else colors.card, colors)
            drawCircle(
                color = if (card.isRed) colors.accent else colors.ink,
                radius = edge * .014f,
                center = offset + Offset(face.width / 2, edge * .028f),
            )
        }
    }
}

private fun DrawScope.drawFreeCellSlot(origin: Offset, face: Size, fill: Color, colors: WitgridColors) {
    val corners = CornerRadius(face.minDimension * .18f)
    drawRoundRect(fill, origin, face, corners)
    drawRoundRect(colors.ink, origin, face, corners, style = Stroke(face.width * .09f))
}
