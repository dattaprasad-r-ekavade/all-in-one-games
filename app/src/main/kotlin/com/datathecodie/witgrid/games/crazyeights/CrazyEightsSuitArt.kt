package com.datathecodie.witgrid.games.crazyeights

import androidx.compose.ui.geometry.Offset

internal data class CubicCurve(val control1: Offset, val control2: Offset, val end: Offset)

/** Two lobes meeting at a notch, then returning to the point. Not a single circle. */
internal fun heartCurves(center: Offset, radius: Float): List<CubicCurve> = listOf(
    CubicCurve(
        control1 = Offset(center.x - radius * 1.5f, center.y + radius * 0.15f),
        control2 = Offset(center.x - radius * 0.95f, center.y - radius),
        end = Offset(center.x, center.y - radius * 0.28f),
    ),
    CubicCurve(
        control1 = Offset(center.x + radius * 0.95f, center.y - radius),
        control2 = Offset(center.x + radius * 1.5f, center.y + radius * 0.15f),
        end = Offset(center.x, center.y + radius * 0.9f),
    ),
)

internal fun heartStart(center: Offset, radius: Float): Offset =
    Offset(center.x, center.y + radius * 0.9f)

/** Three lobe centres. A club is not one circle on the centre. */
internal fun clubLobeCenters(center: Offset, radius: Float): List<Offset> {
    val lobe = radius * 0.48f
    return listOf(
        Offset(center.x, center.y - lobe * 0.85f),
        Offset(center.x - lobe * 0.9f, center.y + lobe * 0.35f),
        Offset(center.x + lobe * 0.9f, center.y + lobe * 0.35f),
    )
}

internal fun clubLobeRadius(radius: Float): Float = radius * 0.48f
