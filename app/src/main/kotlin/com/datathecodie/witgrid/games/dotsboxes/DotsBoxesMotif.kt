package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor

internal fun DrawScope.drawDotsBoxesMotif(colors: WitgridColors) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val inset = side * 0.16f
    val spacing = (side - 2f * inset) / 3f
    fun dot(column: Int, row: Int) = origin + Offset(inset + column * spacing, inset + row * spacing)

    drawSticker(dot(1, 1), Size(spacing, spacing), spacing * 0.08f, stickerColorsFor(colors.accentSoft), outlineWidth = side * 0.012f, lipHeight = side * 0.015f)
    val lineWidth = side * 0.035f
    drawLine(colors.accent, dot(1, 1), dot(2, 1), lineWidth, StrokeCap.Round)
    drawLine(colors.accent, dot(2, 1), dot(2, 2), lineWidth, StrokeCap.Round)
    drawLine(colors.accent, dot(2, 2), dot(1, 2), lineWidth, StrokeCap.Round)
    drawLine(colors.accent, dot(1, 2), dot(1, 1), lineWidth, StrokeCap.Round)
    drawLine(colors.mutedInk, dot(0, 0), dot(1, 0), lineWidth, StrokeCap.Round)
    drawLine(colors.mutedInk, dot(3, 2), dot(3, 3), lineWidth, StrokeCap.Round)

    for (row in 0..3) {
        for (column in 0..3) {
        val center = dot(column, row)
        val radius = side * 0.034f
        drawCircle(colors.ink.copy(alpha = 0.2f), radius, center + Offset(0f, radius * 0.25f))
        drawSticker(center - Offset(radius, radius), Size(radius * 2f, radius * 2f), radius, stickerColorsFor(colors.ink), outlineWidth = radius * 0.28f, lipHeight = radius * 0.25f)
        }
    }
}
