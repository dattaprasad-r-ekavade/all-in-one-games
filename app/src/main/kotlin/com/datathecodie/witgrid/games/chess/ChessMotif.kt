package com.datathecodie.witgrid.games.chess

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** A chequered board with a rook, a knight and pawns, for the Home tile. */
internal fun DrawScope.drawChessMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.12f
    val cells = 4
    val cell = (side - pad * 2f) / cells
    drawRoundRect(colors.paper, cornerRadius = CornerRadius(side * 0.12f))
    for (row in 0 until cells) {
        for (column in 0 until cells) {
            drawRect(
                color = if ((row + column) % 2 == 0) colors.cardEdge else colors.paper,
                topLeft = Offset(pad + column * cell, pad + row * cell),
                size = Size(cell, cell),
            )
        }
    }
    drawRook(colors, Offset(pad + 0.15f * cell, pad + 0.2f * cell), cell * 0.7f)
    drawKnight(colors, Offset(pad + 2.15f * cell, pad + 0.22f * cell), cell * 0.62f)
    drawPawn(colors, Offset(pad + 1.5f * cell, pad + 2.55f * cell), cell * 0.28f)
    drawPawn(colors, Offset(pad + 2.5f * cell, pad + 2.55f * cell), cell * 0.28f)
    drawPawn(colors, Offset(pad + 0.5f * cell, pad + 2.55f * cell), cell * 0.28f)
}

private fun DrawScope.drawRook(colors: WitgridColors, topLeft: Offset, height: Float) {
    val width = height * 0.72f
    drawRect(colors.ink, topLeft + Offset(0f, height * 0.22f), Size(width, height * 0.78f))
    val tooth = width / 3f
    repeat(3) { index ->
        if (index != 1) {
            drawRect(colors.ink, topLeft + Offset(index * tooth, 0f), Size(tooth * 0.85f, height * 0.28f))
        }
    }
}

private fun DrawScope.drawKnight(colors: WitgridColors, topLeft: Offset, height: Float) {
    drawCircle(colors.accent, height * 0.38f, topLeft + Offset(height * 0.42f, height * 0.48f))
    drawCircle(colors.accent, height * 0.22f, topLeft + Offset(height * 0.72f, height * 0.22f))
    drawRect(colors.accent, topLeft + Offset(height * 0.12f, height * 0.72f), Size(height * 0.7f, height * 0.18f))
}

private fun DrawScope.drawPawn(colors: WitgridColors, center: Offset, radius: Float) {
    drawCircle(colors.ink, radius, center)
}
