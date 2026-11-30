package com.datathecodie.witgrid.games.hearts

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawHeartsMotif(colors: WitgridColors) {
    val unit = size.minDimension
    val cardSize = Size(unit * 0.46f, unit * 0.64f)
    val corner = CornerRadius(unit * 0.06f)
    val edge = Stroke(unit * 0.024f)
    val side = unit * 0.14f
    val cardTop = center - Offset(cardSize.width / 2f, cardSize.height / 2f)
    for (direction in listOf(-1, 1)) {
        val shift = Offset(side * direction, unit * 0.035f)
        rotate(degrees = 16f * direction, pivot = center + shift) {
            drawRoundRect(colors.accentSoft, cardTop + shift, cardSize, corner)
            drawRoundRect(colors.ink, cardTop + shift, cardSize, corner, style = edge)
        }
    }
    drawRoundRect(colors.card, cardTop, cardSize, corner)
    drawRoundRect(colors.ink, cardTop, cardSize, corner, style = edge)

    val heart = Path().apply {
        moveTo(center.x, center.y + unit * 0.15f)
        cubicTo(
            center.x - unit * 0.29f, center.y - unit * 0.04f,
            center.x - unit * 0.15f, center.y - unit * 0.23f,
            center.x, center.y - unit * 0.09f,
        )
        cubicTo(
            center.x + unit * 0.15f, center.y - unit * 0.23f,
            center.x + unit * 0.29f, center.y - unit * 0.04f,
            center.x, center.y + unit * 0.15f,
        )
        close()
    }
    drawPath(heart, colors.accent)
}
