package com.datathecodie.witgrid.games.chainburst

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** A cluster of orbs with a burst ring, for the Home tile. */
internal fun DrawScope.drawChainBurstMotif(colors: WitgridColors) {
    val side = size.minDimension
    val center = Offset(side * 0.5f, side * 0.52f)
    drawRoundRect(colors.paper, cornerRadius = CornerRadius(side * 0.12f))
    drawCircle(color = colors.cardEdge, radius = side * 0.34f, center = center, style = Stroke(width = side * 0.015f))
    val offsets = listOf(
        Offset(-0.16f, -0.12f),
        Offset(0.14f, -0.1f),
        Offset(-0.02f, 0.14f),
        Offset(0.18f, 0.12f),
    )
    val fills = listOf(colors.accent, colors.ink, colors.accent, colors.mutedInk)
    offsets.forEachIndexed { index, offset ->
        drawCircle(
            color = fills[index],
            radius = side * (0.09f + (index % 2) * 0.02f),
            center = Offset(center.x + offset.x * side, center.y + offset.y * side),
        )
    }
    drawCircle(color = colors.ink, radius = side * 0.045f, center = center)
}
