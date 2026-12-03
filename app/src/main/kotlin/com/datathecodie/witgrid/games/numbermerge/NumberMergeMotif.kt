package com.datathecodie.witgrid.games.numbermerge

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: four sticker tiles growing as if they had merged, with no digits. */
internal fun DrawScope.drawNumberMergeMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.14f
    val gap = side * 0.06f
    val cell = (side - pad * 2f - gap) / 2f
    drawPaperTile(colors, side)
    val values = listOf(2, 4, 8, 16)
    val scales = listOf(0.52f, 0.68f, 0.84f, 1f)
    values.forEachIndexed { index, value ->
        val tile = cell * scales[index]
        val origin = Offset(
            pad + (index % 2) * (cell + gap) + (cell - tile) / 2f,
            pad + (index / 2) * (cell + gap) + (cell - tile) / 2f,
        )
        drawSticker(origin, Size(tile, tile), tile * 0.24f, stickerColorsFor(numberMergeTileColor(value)))
    }
}

/** Result thumbnail of the current board, using the same value palette as play. */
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
    drawSticker(Offset.Zero, Size(side, side), side * 0.1f, stickerColorsFor(colors.card))
}

private fun DrawScope.drawMergeTile(value: Int, origin: Offset, cell: Float, colors: WitgridColors) {
    if (value <= 0) {
        val inset = cell * 0.12f
        drawRoundRect(
            color = if (colors.isDark) colors.paper.copy(alpha = 0.45f) else colors.cardEdge.copy(alpha = 0.7f),
            topLeft = origin + Offset(inset, inset),
            size = Size(cell - inset * 2f, cell - inset * 2f),
            cornerRadius = CornerRadius(cell * 0.18f),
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
    val tileSize = cell - inset * 2f
    drawSticker(
        origin + Offset(inset, inset),
        Size(tileSize, tileSize),
        tileSize * 0.22f,
        stickerColorsFor(numberMergeTileColor(value)),
        outlineWidth = tileSize * 0.06f,
        lipHeight = tileSize * 0.08f,
        shadow = false,
    )
}
