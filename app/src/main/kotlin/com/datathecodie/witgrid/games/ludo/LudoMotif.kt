package com.datathecodie.witgrid.games.ludo

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Four home yards and a cross of track squares, for the Home tile. */
internal fun DrawScope.drawLudoMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.1f
    val yard = side * 0.28f
    drawRoundRect(colors.paper, cornerRadius = CornerRadius(side * 0.12f))
    val yards = listOf(
        Offset(pad, pad) to colors.regions[0].color,
        Offset(side - pad - yard, pad) to colors.regions[1].color,
        Offset(pad, side - pad - yard) to colors.regions[2].color,
        Offset(side - pad - yard, side - pad - yard) to colors.regions[3].color,
    )
    yards.forEach { (origin, color) ->
        drawRoundRect(color, origin, Size(yard, yard), CornerRadius(side * 0.06f))
        drawCircle(colors.paper, yard * 0.16f, origin + Offset(yard * 0.35f, yard * 0.35f))
        drawCircle(colors.paper, yard * 0.16f, origin + Offset(yard * 0.65f, yard * 0.65f))
    }
    val track = side * 0.12f
    val trackLeft = (side - track) / 2f
    drawRect(colors.ink.copy(alpha = 0.16f), Offset(trackLeft, pad + yard * 0.35f), Size(track, side - pad * 2f - yard * 0.7f))
    drawRect(colors.ink.copy(alpha = 0.16f), Offset(pad + yard * 0.35f, trackLeft), Size(side - pad * 2f - yard * 0.7f, track))
    drawCircle(colors.accent, track * 0.35f, Offset(side * 0.5f, side * 0.5f))
}
