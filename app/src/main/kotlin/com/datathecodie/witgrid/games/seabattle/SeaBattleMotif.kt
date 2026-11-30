package com.datathecodie.witgrid.games.seabattle

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Two ship hulls and a shot ring on a sea grid, for the Home tile. */
internal fun DrawScope.drawSeaBattleMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.1f
    val cells = 5
    val cell = (side - pad * 2f) / cells
    drawRoundRect(colors.paper, cornerRadius = CornerRadius(side * 0.12f))
    for (row in 0 until cells) {
        for (column in 0 until cells) {
            drawRect(
                color = colors.cardEdge,
                topLeft = Offset(pad + column * cell, pad + row * cell),
                size = Size(cell, cell),
                style = Stroke(width = side * 0.012f),
            )
        }
    }
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(pad + cell * 0.35f, pad + cell * 1.25f),
        size = Size(cell * 3.3f, cell * 0.5f),
        cornerRadius = CornerRadius(cell * 0.25f),
    )
    drawRoundRect(
        color = colors.accent,
        topLeft = Offset(pad + cell * 3.25f, pad + cell * 2.35f),
        size = Size(cell * 0.5f, cell * 2.2f),
        cornerRadius = CornerRadius(cell * 0.25f),
    )
    val splash = Offset(pad + cell * 1.5f, pad + cell * 3.5f)
    drawCircle(color = colors.paper, radius = cell * 0.28f, center = splash)
    drawCircle(color = colors.accent, radius = cell * 0.28f, center = splash, style = Stroke(width = side * 0.02f))
}
