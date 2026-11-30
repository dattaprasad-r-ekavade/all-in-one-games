package com.datathecodie.witgrid.games.yatzy

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.yatzy.YatzyRules
import com.datathecodie.witgrid.engine.yatzy.YatzyState
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawYatzyMotif(colors: WitgridColors) {
    val edge = size.minDimension
    val origin = center - Offset(edge / 2, edge / 2)
    drawMiniDie(5, origin + Offset(edge * .10f, edge * .16f), edge * .43f, colors.card, colors)
    drawMiniDie(3, origin + Offset(edge * .46f, edge * .42f), edge * .43f, colors.accentSoft, colors)
}

internal fun DrawScope.drawYatzyThumbnail(state: YatzyState, colors: WitgridColors) {
    val edge = size.minDimension
    val origin = center - Offset(edge / 2, edge / 2)
    state.dice.forEachIndexed { index, value ->
        val x = if (index < 3) .08f + index * .29f else .225f + (index - 3) * .29f
        val y = if (index < 3) .10f else .42f
        drawMiniDie(value, origin + Offset(edge * x, edge * y), edge * .26f, colors.card, colors)
    }
    val targetProgress = (YatzyRules.totalScore(state.scores).toFloat() / state.puzzle.targetScore)
        .coerceIn(0f, 1f)
    val track = origin + Offset(edge * .10f, edge * .80f)
    val width = edge * .80f
    val height = edge * .08f
    drawRoundRect(colors.cardEdge, track, Size(width, height), CornerRadius(height / 2))
    if (targetProgress > 0f) {
        drawRoundRect(colors.accent, track, Size(width * targetProgress, height), CornerRadius(height / 2))
    }
}

private fun DrawScope.drawMiniDie(
    value: Int,
    origin: Offset,
    edge: Float,
    fill: Color,
    colors: WitgridColors,
) {
    val face = Size(edge, edge)
    val corners = CornerRadius(edge * .20f)
    drawRoundRect(fill, origin, face, corners)
    drawRoundRect(colors.ink, origin, face, corners, style = Stroke(edge * .06f))
    val pips = when (value) {
        1 -> listOf(4)
        2 -> listOf(0, 8)
        3 -> listOf(0, 4, 8)
        4 -> listOf(0, 2, 6, 8)
        5 -> listOf(0, 2, 4, 6, 8)
        else -> listOf(0, 2, 3, 5, 6, 8)
    }
    pips.forEach { pip ->
        val x = edge * (.27f + pip % 3 * .23f)
        val y = edge * (.27f + pip / 3 * .23f)
        drawCircle(colors.ink, edge * .069f, origin + Offset(x, y))
    }
}
