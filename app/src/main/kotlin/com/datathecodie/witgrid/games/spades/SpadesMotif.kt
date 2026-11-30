package com.datathecodie.witgrid.games.spades

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawSpadesMotif(colors: WitgridColors) {
    val unit = size.minDimension
    val cardSize = Size(unit * 0.62f, unit * 0.78f)
    val cardTop = center - Offset(cardSize.width / 2f, cardSize.height / 2f)
    val corner = CornerRadius(unit * 0.08f)
    drawRoundRect(colors.ink, cardTop, cardSize, corner)
    val inset = unit * 0.055f
    drawRoundRect(
        color = colors.paper,
        topLeft = cardTop + Offset(inset, inset),
        size = Size(cardSize.width - inset * 2f, cardSize.height - inset * 2f),
        cornerRadius = CornerRadius(unit * 0.045f),
        style = Stroke(unit * 0.015f),
    )

    val markCenter = center
    val spade = Path().apply {
        moveTo(markCenter.x, markCenter.y - unit * 0.22f)
        cubicTo(
            markCenter.x - unit * 0.055f, markCenter.y - unit * 0.13f,
            markCenter.x - unit * 0.19f, markCenter.y - unit * 0.08f,
            markCenter.x - unit * 0.19f, markCenter.y + unit * 0.025f,
        )
        cubicTo(
            markCenter.x - unit * 0.19f, markCenter.y + unit * 0.12f,
            markCenter.x - unit * 0.075f, markCenter.y + unit * 0.15f,
            markCenter.x - unit * 0.03f, markCenter.y + unit * 0.07f,
        )
        lineTo(markCenter.x - unit * 0.075f, markCenter.y + unit * 0.2f)
        lineTo(markCenter.x + unit * 0.075f, markCenter.y + unit * 0.2f)
        lineTo(markCenter.x + unit * 0.03f, markCenter.y + unit * 0.07f)
        cubicTo(
            markCenter.x + unit * 0.075f, markCenter.y + unit * 0.15f,
            markCenter.x + unit * 0.19f, markCenter.y + unit * 0.12f,
            markCenter.x + unit * 0.19f, markCenter.y + unit * 0.025f,
        )
        cubicTo(
            markCenter.x + unit * 0.19f, markCenter.y - unit * 0.08f,
            markCenter.x + unit * 0.055f, markCenter.y - unit * 0.13f,
            markCenter.x, markCenter.y - unit * 0.22f,
        )
        close()
    }
    drawPath(spade, colors.paper)
}
