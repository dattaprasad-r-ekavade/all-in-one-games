package com.datathecodie.witgrid.games.crazyeights

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawCrazyEightsMotif(colors: WitgridColors) {
    val unit = size.minDimension
    val cardSize = Size(unit * 0.46f, unit * 0.62f)
    val corner = CornerRadius(unit * 0.06f)
    val edge = Stroke(unit * 0.024f)
    val stockTop = center - Offset(unit * 0.37f, unit * 0.39f)
    val discardTop = center + Offset(-unit * 0.09f, -unit * 0.23f)
    drawRoundRect(colors.card, stockTop, cardSize, corner)
    drawRoundRect(colors.ink, stockTop, cardSize, corner, style = edge)
    drawLine(
        colors.accent,
        start = stockTop + Offset(unit * 0.09f, unit * 0.16f),
        end = stockTop + Offset(unit * 0.25f, unit * 0.07f),
        strokeWidth = unit * 0.03f,
    )
    drawRoundRect(colors.accent, discardTop, cardSize, corner)
    drawRoundRect(colors.ink, discardTop, cardSize, corner, style = edge)

    val markCenter = discardTop + Offset(cardSize.width / 2f, cardSize.height / 2f)
    val prism = Path().apply {
        moveTo(markCenter.x, markCenter.y - unit * 0.19f)
        lineTo(markCenter.x + unit * 0.15f, markCenter.y)
        lineTo(markCenter.x, markCenter.y + unit * 0.19f)
        lineTo(markCenter.x - unit * 0.15f, markCenter.y)
        close()
    }
    val lineWidth = unit * 0.027f
    drawPath(prism, colors.onAccent, style = Stroke(lineWidth))
    drawLine(
        colors.onAccent,
        start = markCenter - Offset(unit * 0.15f, 0f),
        end = markCenter + Offset(unit * 0.15f, 0f),
        strokeWidth = lineWidth,
    )
}
