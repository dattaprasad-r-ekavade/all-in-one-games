package com.datathecodie.witgrid.games.hangman

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: a candle row with two flames left, and blanks with one letter filled. */
internal fun DrawScope.drawHangmanMotif(colors: WitgridColors) {
    val side = size.minDimension
    drawRoundRect(colors.paper, size = Size(side, side), cornerRadius = CornerRadius(side * 0.1f))
    drawRoundRect(
        colors.ink,
        size = Size(side, side),
        cornerRadius = CornerRadius(side * 0.1f),
        style = Stroke(side * 0.025f),
    )
    repeat(4) { index ->
        val candle = side * 0.16f
        drawCandleGlyph(
            colors = colors,
            origin = Offset(side * 0.12f + index * side * 0.2f, side * 0.1f),
            glyph = Size(candle, candle * 1.7f),
            burned = index >= 2,
        )
    }
    repeat(3) { index ->
        val slotWidth = side * 0.2f
        val slotHeight = side * 0.16f
        val origin = Offset(side * 0.14f + index * side * 0.26f, side * 0.62f)
        drawRoundRect(colors.card, origin, Size(slotWidth, slotHeight), CornerRadius(side * 0.03f))
        drawRoundRect(
            colors.ink,
            origin,
            Size(slotWidth, slotHeight),
            CornerRadius(side * 0.03f),
            style = Stroke(side * 0.02f),
        )
        if (index == 1) {
            drawRoundRect(
                colors.ink,
                origin + Offset(slotWidth * 0.28f, slotHeight * 0.22f),
                Size(slotWidth * 0.44f, slotHeight * 0.52f),
                CornerRadius(side * 0.02f),
            )
        } else {
            drawLine(
                colors.ink,
                origin + Offset(slotWidth * 0.18f, slotHeight * 0.76f),
                origin + Offset(slotWidth * 0.82f, slotHeight * 0.76f),
                side * 0.02f,
            )
        }
    }
}

/** Result thumbnail. Filled bars are guessed letters. Unguessed letters stay empty. */
internal fun DrawScope.drawHangmanThumbnail(state: HangmanState, colors: WitgridColors) {
    val candles = HangmanBoardInput.candles(state)
    val letters = HangmanBoardInput.visibleLetters(state)
    drawRoundRect(colors.paper, cornerRadius = CornerRadius(size.minDimension * 0.08f))
    val gap = size.minDimension * 0.03f
    val candleWidth = ((size.width - gap * (candles.size + 1)) / candles.size.coerceAtLeast(1))
        .coerceAtMost(size.minDimension * 0.18f)
        .coerceAtLeast(1f)
    val candleHeight = size.height * 0.34f
    candles.forEachIndexed { index, burned ->
        drawCandleGlyph(
            colors = colors,
            origin = Offset(gap + index * (candleWidth + gap), gap),
            glyph = Size(candleWidth, candleHeight),
            burned = burned,
        )
    }
    val slotWidth = ((size.width - gap * (letters.size + 1)) / letters.size.coerceAtLeast(1)).coerceAtLeast(1f)
    val slotHeight = size.height * 0.28f
    val slotTop = size.height * 0.62f
    letters.forEachIndexed { index, letter ->
        val origin = Offset(gap + index * (slotWidth + gap), slotTop)
        val slot = Size(slotWidth, slotHeight)
        drawRoundRect(colors.card, origin, slot, CornerRadius(slotHeight * 0.16f))
        drawRoundRect(colors.ink, origin, slot, CornerRadius(slotHeight * 0.16f), style = Stroke(size.minDimension * 0.02f))
        if (letter == null) {
            drawLine(
                colors.ink,
                origin + Offset(slotWidth * 0.18f, slotHeight * 0.74f),
                origin + Offset(slotWidth * 0.82f, slotHeight * 0.74f),
                size.minDimension * 0.015f,
            )
        } else {
            drawRoundRect(
                colors.ink,
                origin + Offset(slotWidth * 0.28f, slotHeight * 0.22f),
                Size(slotWidth * 0.44f, slotHeight * 0.5f),
                CornerRadius(slotWidth * 0.08f),
            )
        }
    }
}

private fun DrawScope.drawCandleGlyph(
    colors: WitgridColors,
    origin: Offset,
    glyph: Size,
    burned: Boolean,
) {
    val bodyWidth = glyph.width * 0.46f
    val left = origin.x + (glyph.width - bodyWidth) / 2f
    val stroke = minOf(glyph.width, glyph.height) * 0.08f
    if (burned) {
        drawRoundRect(
            colors.mutedInk,
            Offset(left, origin.y + glyph.height * 0.62f),
            Size(bodyWidth, glyph.height * 0.28f),
            CornerRadius(bodyWidth * 0.2f),
        )
        drawLine(
            colors.ink,
            Offset(origin.x + glyph.width * 0.3f, origin.y + glyph.height * 0.42f),
            Offset(origin.x + glyph.width * 0.7f, origin.y + glyph.height * 0.56f),
            stroke,
        )
        drawLine(
            colors.ink,
            Offset(origin.x + glyph.width * 0.7f, origin.y + glyph.height * 0.42f),
            Offset(origin.x + glyph.width * 0.3f, origin.y + glyph.height * 0.56f),
            stroke,
        )
        return
    }
    drawRoundRect(
        colors.card,
        Offset(left, origin.y + glyph.height * 0.4f),
        Size(bodyWidth, glyph.height * 0.5f),
        CornerRadius(bodyWidth * 0.16f),
    )
    drawRoundRect(
        colors.ink,
        Offset(left, origin.y + glyph.height * 0.4f),
        Size(bodyWidth, glyph.height * 0.5f),
        CornerRadius(bodyWidth * 0.16f),
        style = Stroke(stroke),
    )
    val flame = Path().apply {
        moveTo(origin.x + glyph.width / 2f, origin.y + glyph.height * 0.08f)
        lineTo(origin.x + glyph.width * 0.7f, origin.y + glyph.height * 0.4f)
        lineTo(origin.x + glyph.width * 0.3f, origin.y + glyph.height * 0.4f)
        close()
    }
    drawPath(flame, colors.accent)
    drawPath(flame, colors.ink, style = Stroke(stroke))
}
