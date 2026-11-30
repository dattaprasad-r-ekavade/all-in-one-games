package com.datathecodie.witgrid.games.checkers

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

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
    drawCircle(color = colors.accent, radius = cell * 0.32f, center = kingCenter)
    drawCircle(
        color = colors.paper,
        radius = cell * 0.16f,
        center = kingCenter,
        style = Stroke(width = side * 0.018f),
    )
}

private fun DrawScope.drawDisc(color: Color, pad: Float, cell: Float, column: Int, row: Int) {
    drawCircle(
        color = color,
        radius = cell * 0.32f,
        center = Offset(pad + (column + 0.5f) * cell, pad + (row + 0.5f) * cell),
    )
}
