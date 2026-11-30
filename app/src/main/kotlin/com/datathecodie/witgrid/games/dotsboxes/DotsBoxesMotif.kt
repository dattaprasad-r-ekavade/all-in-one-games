package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawDotsBoxesMotif(colors: WitgridColors) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val inset = side * 0.16f
    val spacing = (side - 2f * inset) / 3f
    fun dot(column: Int, row: Int) = origin + Offset(inset + column * spacing, inset + row * spacing)

    drawRect(colors.accentSoft, topLeft = dot(1, 1), size = Size(spacing, spacing))
    val lineWidth = side * 0.035f
    drawLine(colors.accent, dot(1, 1), dot(2, 1), lineWidth, StrokeCap.Round)
    drawLine(colors.accent, dot(2, 1), dot(2, 2), lineWidth, StrokeCap.Round)
    drawLine(colors.accent, dot(2, 2), dot(1, 2), lineWidth, StrokeCap.Round)
    drawLine(colors.accent, dot(1, 2), dot(1, 1), lineWidth, StrokeCap.Round)
    drawLine(colors.mutedInk, dot(0, 0), dot(1, 0), lineWidth, StrokeCap.Round)
    drawLine(colors.mutedInk, dot(3, 2), dot(3, 3), lineWidth, StrokeCap.Round)

    for (row in 0..3) {
        for (column in 0..3) {
            drawCircle(colors.ink, side * 0.034f, dot(column, row))
        }
    }
}
