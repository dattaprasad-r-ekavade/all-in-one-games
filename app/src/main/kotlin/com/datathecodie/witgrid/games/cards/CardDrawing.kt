package com.datathecodie.witgrid.games.cards

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.ui.board.boardTextScale
import com.datathecodie.witgrid.ui.board.drawFittedBoardText
import com.datathecodie.witgrid.ui.theme.Colourway
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.WitgridColors

private const val TABULAR_NUMERALS = "tnum"
private const val DESTINATION_OUTLINE_ALPHA = 0.72f
private const val FACE_DOWN_HATCH_ALPHA = 0.45f

internal fun DrawScope.drawCardFace(
    card: Card,
    selected: Boolean,
    legalDest: Boolean,
    colors: WitgridColors,
    textMeasurer: TextMeasurer,
) {
    if (!card.faceUp) {
        drawFaceDown(colors, selected, legalDest)
        return
    }
    val radius = 4.dp.toPx()
    val bounds = Path().apply {
        addRoundRect(
            RoundRect(
                0f,
                0f,
                size.width,
                size.height,
                CornerRadius(radius),
            ),
        )
    }
    drawPath(bounds, colors.card)
    val ink = suitInk(card, colors)
    val rank = card.rankEnum.symbol
    val fontPx = size.width * if (rank.length == 1) 0.42f else 0.32f
    val style = NumberStyles.cell.copy(
        color = ink,
        fontSize = fontPx.toSp(),
        lineHeight = fontPx.toSp(),
        fontFeatureSettings = TABULAR_NUMERALS,
    )
    val text = textMeasurer.measure(AnnotatedString(rank), style = style, maxLines = 1)
    val pad = minOf(3.dp.toPx(), size.minDimension * 0.1f)
    val cornerMark = minOf(size.width, size.height) * 0.09f
    val rankBounds = Rect(pad, pad, size.width - pad, size.height - pad - cornerMark * 2f)
    val rankScale = boardTextScale(rankBounds.width, rankBounds.height, text.size.width, text.size.height)
    drawFittedBoardText(text, rankBounds, horizontalBias = 0f, verticalBias = 0f)
    val rankBottom = pad + text.size.height * rankScale
    drawSuitMark(
        suit = card.suit,
        center = Offset(pad + maxOf(cornerMark, text.size.width * rankScale / 2f), rankBottom + cornerMark),
        radius = cornerMark,
        color = ink,
    )
    val centerRadius = minOf(size.width, size.height) * 0.16f
    val center = Offset(size.width * 0.62f, size.height * 0.62f)
    if (center.y - centerRadius > rankBottom + cornerMark * 2f) {
        drawSuitMark(card.suit, center, centerRadius, ink)
    }
    drawCardOutline(bounds, selected, legalDest, colors)
}

private fun DrawScope.drawFaceDown(colors: WitgridColors, selected: Boolean, legalDest: Boolean) {
    val radius = 4.dp.toPx()
    val bounds = Path().apply {
        addRoundRect(
            RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)),
        )
    }
    drawPath(bounds, colors.card)
    val inset = minOf(size.width, size.height) * 0.12f
    val inner = Path().apply {
        addRoundRect(
            RoundRect(
                inset,
                inset,
                size.width - inset,
                size.height - inset,
                CornerRadius(radius * 0.6f),
            ),
        )
    }
    val hatch = colors.mutedInk.copy(alpha = FACE_DOWN_HATCH_ALPHA)
    val stroke = 1.dp.toPx()
    clipPath(inner) {
        var start = -size.height
        val step = minOf(size.width, size.height) * 0.28f
        while (start < size.width) {
            drawLine(hatch, Offset(start, size.height), Offset(start + size.height, 0f), stroke)
            start += step
        }
    }
    drawPath(inner, colors.mutedInk, style = Stroke(width = stroke))
    drawCardOutline(bounds, selected, legalDest, colors)
}

internal fun DrawScope.drawEmptySlot(colors: WitgridColors, suit: Suit?, legalDest: Boolean, recycle: Boolean = false) {
    val radius = 4.dp.toPx()
    val color = if (legalDest) colors.accent else colors.cardEdge
    drawRoundRect(
        color = color,
        style = Stroke(width = if (legalDest) 2.dp.toPx() else 1.25.dp.toPx()),
        cornerRadius = CornerRadius(radius),
    )
    if (suit != null) {
        drawSuitMark(
            suit = suit,
            center = Offset(size.width / 2f, size.height / 2f),
            radius = minOf(size.width, size.height) * 0.14f,
            color = colors.mutedInk,
        )
    }
    if (recycle) {
        val radius = minOf(size.width, size.height) * 0.18f
        drawArc(
            colors.accent,
            startAngle = 35f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(size.width / 2f - radius, size.height / 2f - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawCardOutline(bounds: Path, selected: Boolean, legalDest: Boolean, colors: WitgridColors) {
    val color = when {
        selected -> colors.accent
        legalDest -> colors.accent.copy(alpha = DESTINATION_OUTLINE_ALPHA)
        else -> colors.cardEdge
    }
    val width = when {
        selected -> 2.5.dp.toPx()
        legalDest -> 2.dp.toPx()
        else -> 1.dp.toPx()
    }
    drawPath(bounds, color, style = Stroke(width = width))
}

private fun suitInk(card: Card, colors: WitgridColors): Color {
    if (!card.isRed) return colors.ink
    val rgb = redSuitRgb(colors.isDark)
    return Color(0xFF000000.toInt() or rgb)
}

private fun DrawScope.drawSuitMark(suit: Suit, center: Offset, radius: Float, color: Color) {
    when (suit) {
        Suit.HEARTS -> drawHeart(center, radius, color)
        Suit.DIAMONDS -> drawDiamond(center, radius, color)
        Suit.CLUBS -> drawClub(center, radius, color)
        Suit.SPADES -> drawSpade(center, radius, color)
    }
}

private fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.72f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.72f, center.y)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawHeart(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + radius * 0.9f)
        cubicTo(
            center.x - radius * 1.5f,
            center.y + radius * 0.15f,
            center.x - radius * 0.95f,
            center.y - radius,
            center.x,
            center.y - radius * 0.28f,
        )
        cubicTo(
            center.x + radius * 0.95f,
            center.y - radius,
            center.x + radius * 1.5f,
            center.y + radius * 0.15f,
            center.x,
            center.y + radius * 0.9f,
        )
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawClub(center: Offset, radius: Float, color: Color) {
    val lobe = radius * 0.48f
    drawCircle(color, lobe, Offset(center.x, center.y - lobe * 0.85f))
    drawCircle(color, lobe, Offset(center.x - lobe * 0.9f, center.y + lobe * 0.35f))
    drawCircle(color, lobe, Offset(center.x + lobe * 0.9f, center.y + lobe * 0.35f))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - radius * 0.12f, center.y + radius * 0.35f),
        size = Size(radius * 0.24f, radius * 0.55f),
        cornerRadius = CornerRadius(radius * 0.08f),
    )
}

private fun DrawScope.drawSpade(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        cubicTo(
            center.x - radius * 1.4f,
            center.y - radius * 0.1f,
            center.x - radius * 1.15f,
            center.y + radius * 0.85f,
            center.x,
            center.y + radius * 0.2f,
        )
        cubicTo(
            center.x + radius * 1.15f,
            center.y + radius * 0.85f,
            center.x + radius * 1.4f,
            center.y - radius * 0.1f,
            center.x,
            center.y - radius,
        )
        close()
    }
    drawPath(path, color)
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - radius * 0.12f, center.y + radius * 0.15f),
        size = Size(radius * 0.24f, radius * 0.6f),
        cornerRadius = CornerRadius(radius * 0.08f),
    )
}

/**
 * Hearts and diamonds stay on the rust colourway.
 * The player can pick another accent, and the suits must stay red.
 * Clubs and spades use the theme ink at draw time.
 */
internal fun redSuitRgb(darkTheme: Boolean): Int =
    if (darkTheme) Colourway.RUST.darkAccent else Colourway.RUST.lightAccent
