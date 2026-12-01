package com.datathecodie.witgrid.games.dominoes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
internal fun DominoesTileFace(
    tile: DominoTile,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    description: String = "${tile.low} ${tile.high}",
    firstPip: Int = tile.low,
    secondPip: Int = tile.high,
    onClick: (() -> Unit)? = null,
) {
    val colors = WitgridTheme.colors
    val semanticsModifier = if (onClick == null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
            .semantics {
                contentDescription = description
                this.selected = selected
                role = Role.Button
            }
            .clickable(onClick = onClick)
    }

    Canvas(
        modifier = semanticsModifier
            .width(TILE_WIDTH.dp)
            .height(TILE_HEIGHT.dp)
            .clip(RoundedCornerShape(TILE_CORNER_DP.dp)),
    ) {
        val edge = if (selected) colors.accent else colors.ink
        drawRoundRect(
            color = colors.card,
            cornerRadius = CornerRadius(TILE_CORNER_DP.dp.toPx()),
        )
        drawRoundRect(
            color = edge,
            cornerRadius = CornerRadius(TILE_CORNER_DP.dp.toPx()),
            style = Stroke(width = if (selected) SELECTED_EDGE_DP.dp.toPx() else EDGE_DP.dp.toPx()),
        )
        val middle = size.width / 2f
        drawLine(edge.copy(alpha = DIVIDER_ALPHA), Offset(middle, 3.dp.toPx()), Offset(middle, size.height - 3.dp.toPx()), EDGE_DP.dp.toPx())
        drawPips(firstPip, 0f, middle, colors.ink)
        drawPips(secondPip, middle, size.width, colors.ink)
    }
}

private fun DrawScope.drawPips(
    value: Int,
    left: Float,
    right: Float,
    color: Color,
) {
    val centerX = (left + right) / 2f
    val centerY = size.height / 2f
    val xOffset = (right - left) * PIP_OFFSET_X
    val yOffset = size.height * PIP_OFFSET_Y
    val positions = when (value) {
        0 -> emptyList()
        1 -> listOf(Offset(centerX, centerY))
        2 -> listOf(Offset(centerX - xOffset, centerY - yOffset), Offset(centerX + xOffset, centerY + yOffset))
        3 -> listOf(Offset(centerX - xOffset, centerY - yOffset), Offset(centerX, centerY), Offset(centerX + xOffset, centerY + yOffset))
        4 -> listOf(
            Offset(centerX - xOffset, centerY - yOffset), Offset(centerX + xOffset, centerY - yOffset),
            Offset(centerX - xOffset, centerY + yOffset), Offset(centerX + xOffset, centerY + yOffset),
        )
        5 -> listOf(
            Offset(centerX - xOffset, centerY - yOffset), Offset(centerX + xOffset, centerY - yOffset),
            Offset(centerX, centerY), Offset(centerX - xOffset, centerY + yOffset), Offset(centerX + xOffset, centerY + yOffset),
        )
        else -> listOf(
            Offset(centerX - xOffset, centerY - yOffset), Offset(centerX + xOffset, centerY - yOffset),
            Offset(centerX - xOffset, centerY), Offset(centerX + xOffset, centerY),
            Offset(centerX - xOffset, centerY + yOffset), Offset(centerX + xOffset, centerY + yOffset),
        )
    }
    val radius = minOf((right - left) * PIP_RADIUS_X, size.height * PIP_RADIUS_Y)
    positions.forEach { drawCircle(color, radius, it) }
}

private const val TILE_WIDTH = 56
internal const val TILE_HEIGHT = 48
private const val TILE_CORNER_DP = 5f
private const val EDGE_DP = 1.25f
private const val SELECTED_EDGE_DP = 2.5f
private const val DIVIDER_ALPHA = 0.45f
private const val PIP_OFFSET_X = 0.27f
private const val PIP_OFFSET_Y = 0.26f
private const val PIP_RADIUS_X = 0.055f
internal const val PIP_RADIUS_Y = 0.09f
