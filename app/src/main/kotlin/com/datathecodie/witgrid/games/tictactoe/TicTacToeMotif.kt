package com.datathecodie.witgrid.games.tictactoe

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawTicTacToeMotif(colors: WitgridColors) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val start = side * 0.14f
    val end = side - start
    val cell = (end - start) / 3f
    for (line in 1..2) {
        val guide = start + line * cell
        drawLine(colors.mutedInk, origin + Offset(guide, start), origin + Offset(guide, end), side * 0.024f)
        drawLine(colors.mutedInk, origin + Offset(start, guide), origin + Offset(end, guide), side * 0.024f)
    }

    val center = origin + Offset(side / 2f, side / 2f)
    val arm = cell * 0.28f
    val stroke = side * 0.045f
    drawLine(colors.ink, center - Offset(arm, arm), center + Offset(arm, arm), stroke, StrokeCap.Round)
    drawLine(colors.ink, center + Offset(-arm, arm), center + Offset(arm, -arm), stroke, StrokeCap.Round)
    drawCircle(
        color = colors.accent,
        radius = arm,
        center = center + Offset(cell, -cell),
        style = Stroke(stroke),
    )
}
