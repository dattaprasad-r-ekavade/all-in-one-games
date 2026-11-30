package com.datathecodie.witgrid.games.sliding

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: a 3 by 3 grid with the empty cell at the bottom right. */
internal fun DrawScope.drawSlidingMotif(colors: WitgridColors) {
    val side = size.minDimension
    drawPaperTile(colors, side)
    val pad = side * 0.14f
    val gap = side * 0.04f
    val cell = (side - pad * 2f - gap * 2f) / 3f
    repeat(9) { index ->
        if (index == 8) return@repeat
        val origin = Offset(pad + (index % 3) * (cell + gap), pad + (index / 3) * (cell + gap))
        val fill = if (index % 2 == 0) colors.ink else colors.cardEdge
        drawRoundRect(fill, origin, Size(cell, cell), CornerRadius(cell * 0.16f))
    }
}

/** Result thumbnail. Numbered tiles are filled squares and zero is the gap. */
internal fun DrawScope.drawSlidingThumbnail(state: SlidingState, colors: WitgridColors) {
    val count = state.puzzle.size.coerceAtLeast(1)
    val side = size.minDimension
    val gap = side / (count * 12f)
    val cell = (side - gap * (count + 1)) / count
    drawPaperTile(colors, side)
    repeat(count * count) { index ->
        val value = state.tiles.getOrNull(index) ?: 0
        if (value == 0) return@repeat
        val origin = Offset(gap + (index % count) * (cell + gap), gap + (index / count) * (cell + gap))
        val fill = if (value % 2 == 0) colors.cardEdge else colors.ink
        drawRoundRect(fill, origin, Size(cell, cell), CornerRadius(cell * 0.16f))
    }
}

private fun DrawScope.drawPaperTile(colors: WitgridColors, side: Float) {
    val radius = CornerRadius(side * 0.1f)
    drawRoundRect(colors.paper, cornerRadius = radius)
    drawRoundRect(colors.ink, cornerRadius = radius, style = Stroke(side * 0.025f))
}
