package com.datathecodie.witgrid.games.dominoes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawDominoesMotif(colors: WitgridColors) {
    val unit = size.minDimension
    val tileSize = Size(unit * 0.4f, unit * 0.26f)
    val corner = CornerRadius(unit * 0.037f)
    val firstTile = center - Offset(unit * 0.425f, tileSize.height / 2f)
    val secondTile = firstTile + Offset(unit * 0.45f, 0f)
    val halfTile = tileSize.width / 2f
    for (tileTop in listOf(firstTile, secondTile)) {
        drawRoundRect(colors.card, tileTop, tileSize, corner)
        drawRoundRect(colors.ink, tileTop, tileSize, corner, style = Stroke(unit * 0.025f))
        drawLine(
            colors.ink,
            start = tileTop + Offset(halfTile, unit * 0.028f),
            end = tileTop + Offset(halfTile, tileSize.height - unit * 0.028f),
            strokeWidth = unit * 0.019f,
        )
    }

    val pipRadius = unit * 0.024f
    val leftEnd = center + Offset(-unit * 0.325f, 0f)
    val rightEnd = center + Offset(unit * 0.325f, 0f)
    drawCircle(colors.ink, pipRadius, leftEnd)
    val pipSpread = Offset(unit * 0.043f, unit * 0.055f)
    for (matchingEnd in listOf(center - Offset(unit * 0.125f, 0f), center + Offset(unit * 0.125f, 0f))) {
        drawCircle(colors.accent, pipRadius, matchingEnd - pipSpread)
        drawCircle(colors.accent, pipRadius, matchingEnd + pipSpread)
    }
    val otherDiagonal = Offset(-pipSpread.x, pipSpread.y)
    drawCircle(colors.ink, pipRadius, rightEnd - pipSpread)
    drawCircle(colors.ink, pipRadius, rightEnd + pipSpread)
    drawCircle(colors.ink, pipRadius, rightEnd - otherDiagonal)
    drawCircle(colors.ink, pipRadius, rightEnd + otherDiagonal)
}
