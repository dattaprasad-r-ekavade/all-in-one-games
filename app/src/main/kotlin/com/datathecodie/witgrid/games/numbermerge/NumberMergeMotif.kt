package com.datathecodie.witgrid.games.numbermerge

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: four tiles growing as if they had merged, with no digits. */
internal fun DrawScope.drawNumberMergeMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.14f
    val gap = side * 0.06f
    val cell = (side - pad * 2f - gap) / 2f
    drawPaperTile(colors, side)
    val fills = listOf(colors.cardEdge, colors.mutedInk, colors.ink, colors.accent)
    val scales = listOf(0.52f, 0.68f, 0.84f, 1f)
    fills.forEachIndexed { index, fill ->
        val scale = scales[index]
        val tile = cell * scale
        val origin = Offset(
            pad + (index % 2) * (cell + gap) + (cell - tile) / 2f,
            pad + (index / 2) * (cell + gap) + (cell - tile) / 2f,
        )
        drawRoundRect(fill, origin, Size(tile, tile), CornerRadius(tile * 0.28f))
    }
}

/** Result thumbnail of the current board. A target tile is the accent square. */
internal fun DrawScope.drawNumberMergeThumbnail(state: NumberMergeState, colors: WitgridColors) {
    val board = state.tiles
    val count = board.size.coerceAtLeast(1)
    val side = size.minDimension
    val gap = side / (count * 10f)
    val cell = (side - gap * (count + 1)) / count
    drawPaperTile(colors, side)
    for (row in 0 until count) {
        for (column in 0 until count) {
            val value = board.getOrNull(row)?.getOrNull(column) ?: 0
            drawMergeTile(value, Offset(gap + column * (cell + gap), gap + row * (cell + gap)), cell, colors)
        }
    }
}

private fun DrawScope.drawPaperTile(colors: WitgridColors, side: Float) {
    val radius = CornerRadius(side * 0.1f)
    drawRoundRect(colors.paper, cornerRadius = radius)
    drawRoundRect(colors.ink, cornerRadius = radius, style = Stroke(side * 0.025f))
}

private fun DrawScope.drawMergeTile(value: Int, origin: Offset, cell: Float, colors: WitgridColors) {
    if (value <= 0) {
        drawRoundRect(
            colors.cardEdge,
            origin,
            Size(cell, cell),
            CornerRadius(cell * 0.18f),
            style = Stroke(cell * 0.06f),
        )
        return
    }
    var rank = 0
    var remaining = value
    while (remaining > 2) {
        remaining /= 2
        rank++
    }
    val inset = cell * (0.22f - rank.coerceAtMost(8) * 0.02f).coerceAtLeast(0.04f)
    val fill = if (rank >= 7) colors.accent else colors.ink
    drawRoundRect(
        fill,
        origin + Offset(inset, inset),
        Size(cell - inset * 2f, cell - inset * 2f),
        CornerRadius(cell * 0.22f),
    )
}
