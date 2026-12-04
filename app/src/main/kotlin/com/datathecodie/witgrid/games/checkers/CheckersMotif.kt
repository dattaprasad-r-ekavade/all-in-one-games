package com.datathecodie.witgrid.games.checkers

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor

/** Dark squares with round men and one crowned piece, for the Home tile. */
internal fun DrawScope.drawCheckersMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.1f
    val cells = 6
    val cell = (side - pad * 2f) / cells
    drawRoundRect(colors.paper, cornerRadius = CornerRadius(side * 0.12f))
    for (row in 0 until cells) {
        for (column in 0 until cells) {
            if ((row + column) % 2 == 0) {
                drawRect(
                    color = colors.ink.copy(alpha = 0.18f),
                    topLeft = Offset(pad + column * cell, pad + row * cell),
                    size = Size(cell, cell),
                )
            }
        }
    }
    drawDisc(colors.accent, pad, cell, 1, 0)
    drawDisc(colors.accent, pad, cell, 3, 0)
    drawDisc(colors.ink, pad, cell, 0, 5)
    drawDisc(colors.ink, pad, cell, 2, 5)
    drawDisc(colors.ink, pad, cell, 4, 4)
    val kingCenter = Offset(pad + 2.5f * cell, pad + 2.5f * cell)
    drawDisc(colors.accent, pad, cell, 2, 2)
    val crownColor = colors.ink
    val left = kingCenter.x - cell * 0.18f
    val right = kingCenter.x + cell * 0.18f
    val top = kingCenter.y - cell * 0.12f
    val base = kingCenter.y + cell * 0.11f
    drawLine(crownColor, Offset(left, base), Offset(right, base), side * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(crownColor, Offset(left, base), Offset(left + cell * 0.04f, top), side * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(crownColor, Offset(left + cell * 0.04f, top), kingCenter, side * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(crownColor, kingCenter, Offset(right - cell * 0.04f, top), side * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(crownColor, Offset(right - cell * 0.04f, top), Offset(right, base), side * 0.018f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
}

private fun DrawScope.drawDisc(color: Color, pad: Float, cell: Float, column: Int, row: Int) {
    val center = Offset(pad + (column + 0.5f) * cell, pad + (row + 0.5f) * cell)
    val radius = cell * 0.32f
    drawCircle(colorsForInk(color).outline.copy(alpha = 0.18f), radius, center + Offset(0f, cell * 0.035f))
    drawCircle(colorsForInk(color).lip, radius, center + Offset(0f, cell * 0.03f))
    drawSticker(
        topLeft = center - Offset(radius, radius),
        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
        cornerRadius = radius,
        colors = stickerColorsFor(color),
        outlineWidth = cell * 0.045f,
        lipHeight = cell * 0.035f,
    )
}

private fun colorsForInk(color: Color) = stickerColorsFor(color)
