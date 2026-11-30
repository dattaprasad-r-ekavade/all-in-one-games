package com.datathecodie.witgrid.games.memory

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.memory.MemoryRules
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: two matching face-up cards and one face-down card. */
internal fun DrawScope.drawMemoryMotif(colors: WitgridColors) {
    val side = size.minDimension
    drawPaperTile(colors, side)
    val cardWidth = side * 0.34f
    val cardHeight = side * 0.4f
    drawMemoryCard(colors, Offset(side * 0.1f, side * 0.1f), cardWidth, cardHeight, faceUp = true, symbol = 0)
    drawMemoryCard(colors, Offset(side * 0.56f, side * 0.1f), cardWidth, cardHeight, faceUp = true, symbol = 0)
    drawMemoryCard(colors, Offset(side * 0.33f, side * 0.54f), cardWidth, cardHeight * 0.9f, faceUp = false, symbol = 1)
}

/** Result thumbnail. Matched cards show their symbol; the rest stay card backs. */
internal fun DrawScope.drawMemoryThumbnail(state: MemoryState, colors: WitgridColors) {
    val width = state.puzzle.width.coerceAtLeast(1)
    val height = state.puzzle.height.coerceAtLeast(1)
    val side = size.minDimension
    val gap = side * 0.04f
    val cell = (side - gap * (width.coerceAtLeast(height) + 1)) / width.coerceAtLeast(height)
    val symbols = MemoryRules.symbolsFor(state.puzzle)
    drawPaperTile(colors, side)
    repeat(width * height) { index ->
        val column = index % width
        val row = index / width
        val matched = state.matched.getOrNull(index) == true
        val faceUp = matched || state.faceUp.getOrNull(index) == true
        drawMemoryCard(
            colors = colors,
            origin = Offset(gap + column * (cell + gap), gap + row * (cell + gap)),
            cardWidth = cell,
            cardHeight = cell,
            faceUp = faceUp,
            symbol = symbols.getOrNull(index) ?: 0,
        )
    }
}

private fun DrawScope.drawPaperTile(colors: WitgridColors, side: Float) {
    val radius = CornerRadius(side * 0.1f)
    drawRoundRect(colors.paper, cornerRadius = radius)
    drawRoundRect(colors.ink, cornerRadius = radius, style = Stroke(side * 0.025f))
}

private fun DrawScope.drawMemoryCard(
    colors: WitgridColors,
    origin: Offset,
    cardWidth: Float,
    cardHeight: Float,
    faceUp: Boolean,
    symbol: Int,
) {
    val radius = CornerRadius(cardWidth.coerceAtMost(cardHeight) * 0.18f)
    val cardSize = Size(cardWidth, cardHeight)
    if (!faceUp) {
        drawRoundRect(colors.cardEdge, origin, cardSize, radius)
        val inset = cardWidth * 0.22f
        drawRoundRect(
            colors.paper,
            origin + Offset(inset, inset),
            Size(cardWidth - inset * 2f, cardHeight - inset * 2f),
            CornerRadius(cardWidth * 0.1f),
            style = Stroke(cardWidth * 0.06f),
        )
        return
    }
    drawRoundRect(colors.card, origin, cardSize, radius)
    drawRoundRect(colors.ink, origin, cardSize, radius, style = Stroke(cardWidth * 0.06f))
    val palette = colors.regions.map { it.color }.ifEmpty { listOf(colors.accent) }
    val mark = palette[symbol.mod(palette.size)]
    val center = origin + Offset(cardWidth / 2f, cardHeight / 2f)
    val radiusMark = cardWidth.coerceAtMost(cardHeight) * 0.22f
    if (symbol % 2 == 0) {
        drawCircle(mark, radiusMark, center)
    } else {
        drawRect(mark, center - Offset(radiusMark, radiusMark), Size(radiusMark * 2f, radiusMark * 2f))
    }
}
