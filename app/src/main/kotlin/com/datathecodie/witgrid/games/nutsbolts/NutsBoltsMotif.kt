package com.datathecodie.witgrid.games.nutsbolts

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: three threaded bolts with stacked hex nuts. */
internal fun DrawScope.drawNutsBoltsMotif(colors: WitgridColors) {
    val side = size.minDimension
    drawRoundRect(colors.paper, size = Size(side, side), cornerRadius = CornerRadius(side * 0.08f))
    drawBolts(
        bolts = listOf(listOf(1, 3, 2), listOf(2, 2), emptyList()),
        capacity = 4,
        colors = colors,
        bounds = Offset(side * 0.1f, side * 0.12f),
        boundsSize = Size(side * 0.8f, side * 0.76f),
    )
    drawRoundRect(
        colors.ink,
        size = Size(side, side),
        cornerRadius = CornerRadius(side * 0.08f),
        style = Stroke(side * 0.028f),
    )
}

/** Result thumbnail of the bolts as they stand, including a Continue bolt. */
internal fun DrawScope.drawNutsBoltsThumbnail(state: NutsBoltsState, colors: WitgridColors) {
    val pad = size.minDimension * 0.06f
    drawBolts(
        bolts = state.bolts,
        capacity = NutsBoltsRules.capacityFor(state.puzzle.pack),
        colors = colors,
        bounds = Offset(pad, pad),
        boundsSize = Size(size.width - pad * 2f, size.height - pad * 2f),
    )
}

private fun DrawScope.drawBolts(
    bolts: List<List<Int>>,
    capacity: Int,
    colors: WitgridColors,
    bounds: Offset,
    boundsSize: Size,
) {
    val count = bolts.size.coerceAtLeast(1)
    val depth = bolts.maxOfOrNull { it.size }?.coerceAtLeast(capacity)?.coerceAtLeast(1) ?: capacity
    val gap = boundsSize.width / (count * 6f)
    val columnWidth = (boundsSize.width - gap * (count + 1)) / count
    bolts.forEachIndexed { index, stack ->
        val left = bounds.x + gap + index * (columnWidth + gap)
        val shaftWidth = columnWidth * 0.16f
        val shaftLeft = left + (columnWidth - shaftWidth) / 2f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(colors.ink.copy(alpha = 0.55f), Color.LightGray, Color.White, Color.LightGray, colors.ink.copy(alpha = 0.55f)), shaftLeft, shaftLeft + shaftWidth),
            topLeft = Offset(shaftLeft, bounds.y),
            size = Size(shaftWidth, boundsSize.height),
            cornerRadius = CornerRadius(shaftWidth / 2f),
        )
        val threads = 4
        repeat(threads) { thread ->
            val y = bounds.y + boundsSize.height * (thread + 1) / (threads + 1)
            drawLine(
                colors.ink.copy(alpha = 0.72f),
                Offset(shaftLeft, y + shaftWidth * 0.24f),
                Offset(shaftLeft + shaftWidth, y - shaftWidth * 0.24f),
                strokeWidth = shaftWidth * 0.28f,
            )
        }
        val nutHeight = boundsSize.height / depth
        stack.forEachIndexed { layer, colour ->
            val center = Offset(
                left + columnWidth / 2f,
                bounds.y + boundsSize.height - (layer + 0.5f) * nutHeight,
            )
            drawHexNut(center, nutHeight * 0.5f, nutColour(colour, colors), colors.ink)
        }
        drawSticker(
            topLeft = Offset(left + columnWidth * 0.08f, bounds.y + boundsSize.height - 2f),
            size = Size(columnWidth * 0.84f, (boundsSize.height * 0.035f).coerceAtLeast(2f)),
            cornerRadius = columnWidth * 0.08f,
            colors = stickerColorsFor(colors.cardEdge),
            outlineWidth = (columnWidth * 0.035f).coerceAtLeast(1f),
            lipHeight = (boundsSize.height * 0.012f).coerceAtLeast(1f),
        )
    }
}

private fun DrawScope.drawHexNut(center: Offset, radius: Float, fill: Color, ink: Color) {
    val path = hexPath(center, radius)
    drawPath(path, fill)
    val bevel = radius * 0.45f
    val top = Path().apply {
        moveTo(center.x - bevel, center.y - radius * 0.38f)
        lineTo(center.x + bevel, center.y - radius * 0.38f)
        lineTo(center.x + bevel * 0.72f, center.y - radius * 0.08f)
        lineTo(center.x - bevel * 0.72f, center.y - radius * 0.08f)
        close()
    }
    drawPath(top, Color.White.copy(alpha = 0.55f))
    drawRoundRect(
        Color.White.copy(alpha = 0.3f),
        Offset(center.x - bevel * 0.8f, center.y - radius * 0.02f),
        Size(bevel * 1.6f, radius * 0.2f),
        CornerRadius(radius * 0.08f),
    )
    drawPath(path, ink, style = Stroke(radius * 0.12f))
    drawCircle(ink.copy(alpha = 0.75f), radius * 0.22f, center, style = Stroke(radius * 0.1f))
}

private fun hexPath(center: Offset, radius: Float): Path {
    val path = Path()
    val flat = 0.866f
    val points = arrayOf(
        Offset(center.x, center.y - radius),
        Offset(center.x + radius * flat, center.y - radius * 0.5f),
        Offset(center.x + radius * flat, center.y + radius * 0.5f),
        Offset(center.x, center.y + radius),
        Offset(center.x - radius * flat, center.y + radius * 0.5f),
        Offset(center.x - radius * flat, center.y - radius * 0.5f),
    )
    path.moveTo(points[0].x, points[0].y)
    for (index in 1 until points.size) {
        path.lineTo(points[index].x, points[index].y)
    }
    path.close()
    return path
}

private fun nutColour(colour: Int, colors: WitgridColors): Color =
    colors.regions.getOrNull(colour - 1)?.color ?: colors.accent
