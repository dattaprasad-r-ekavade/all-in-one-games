package com.datathecodie.witgrid.ui.style

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Colours for one sticker: bright fill, darker bottom lip, dark outline, light top highlight. */
data class StickerColors(val fill: Color, val lip: Color, val outline: Color, val highlight: Color)

/** Derives a full sticker palette from one base colour. */
fun stickerColorsFor(base: Color): StickerColors {
    fun shade(amount: Float) = base.copy(
        red = base.red * amount,
        green = base.green * amount,
        blue = base.blue * amount,
    )

    fun tint(amount: Float) = base.copy(
        red = base.red + (1f - base.red) * amount,
        green = base.green + (1f - base.green) * amount,
        blue = base.blue + (1f - base.blue) * amount,
    )

    return StickerColors(
        fill = base,
        lip = shade(0.72f),
        outline = shade(0.2f),
        highlight = tint(0.3f),
    )
}

/** Draws a flat 2D sticker with a soft shadow, bottom lip, highlight, and thick outline. */
fun DrawScope.drawSticker(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
    colors: StickerColors,
    outlineWidth: Float = size.minDimension * 0.06f,
    lipHeight: Float = size.height * 0.08f,
    shadow: Boolean = true,
    pressed: Boolean = false,
) {
    if (size.width <= 0f || size.height <= 0f) return
    val radius = cornerRadius.coerceAtMost(size.minDimension / 2f)
    val lip = lipHeight.coerceIn(0f, size.height / 2f)
    val shift = if (pressed) lip else 0f
    val bodySize = Size(size.width, size.height - shift - if (pressed) 0f else lip)
    val bodyTop = topLeft.copy(y = topLeft.y + shift)

    if (shadow && !pressed) {
        val shadowColor = colors.outline.copy(alpha = colors.outline.alpha * 0.18f)
        drawRoundRect(
            color = shadowColor,
            topLeft = topLeft + Offset(0f, lip + outlineWidth * 0.6f),
            size = Size(size.width, bodySize.height),
            cornerRadius = CornerRadius(radius),
        )
        drawRoundRect(
            color = shadowColor.copy(alpha = shadowColor.alpha * 0.45f),
            topLeft = topLeft + Offset(0f, lip + outlineWidth * 1.2f),
            size = Size(size.width, bodySize.height),
            cornerRadius = CornerRadius(radius),
        )
    }

    if (!pressed && lip > 0f) {
        drawRoundRect(
            color = colors.lip,
            topLeft = topLeft + Offset(0f, lip),
            size = Size(size.width, size.height - lip),
            cornerRadius = CornerRadius(radius),
        )
    }

    drawRoundRect(
        color = colors.fill,
        topLeft = bodyTop,
        size = bodySize,
        cornerRadius = CornerRadius(radius),
    )

    val inset = outlineWidth.coerceAtLeast(0f) / 2f
    val highlightHeight = bodySize.height * 0.28f
    if (highlightHeight > 0f) {
        drawRoundRect(
            color = colors.highlight.copy(alpha = colors.highlight.alpha * 0.72f),
            topLeft = bodyTop + Offset(inset, inset),
            size = Size((bodySize.width - inset * 2f).coerceAtLeast(0f), highlightHeight),
            cornerRadius = CornerRadius((radius - inset).coerceAtLeast(0f)),
        )
    }

    if (outlineWidth > 0f) {
        drawRoundRect(
            color = colors.outline,
            topLeft = bodyTop + Offset(inset, inset),
            size = Size((bodySize.width - outlineWidth).coerceAtLeast(0f), (bodySize.height - outlineWidth).coerceAtLeast(0f)),
            cornerRadius = CornerRadius((radius - inset).coerceAtLeast(0f)),
            style = Stroke(width = outlineWidth, join = StrokeJoin.Round),
        )
    }
}

/** Same look as a background for any composable (buttons, chips, tiles). */
fun Modifier.sticker(
    colors: StickerColors,
    cornerRadius: Dp = 16.dp,
    outlineWidth: Dp = 3.dp,
    lipHeight: Dp = 4.dp,
    pressed: Boolean = false,
): Modifier = drawBehind {
    drawSticker(
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = cornerRadius.toPx(),
        colors = colors,
        outlineWidth = outlineWidth.toPx(),
        lipHeight = lipHeight.toPx(),
        pressed = pressed,
    )
}
