package com.datathecodie.witgrid.ui.board

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration

/** Fits a single label to its slot while keeping it available as Compose text. */
@Composable
internal fun FittedBoardText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    textDecoration: TextDecoration? = null,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val fittedStyle = with(density) {
            var candidate = style
            while (true) {
                val measured = measurer.measure(text, candidate, softWrap = false, maxLines = 1)
                val fraction = boardTextScale(
                    constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
                    measured.size.width, measured.size.height,
                )
                val fontPx = candidate.fontSize.toPx()
                if (fraction >= 1f || fraction <= 0f || fontPx <= 1f) break
                val nextFontPx = (fontPx * fraction * 0.98f).coerceAtLeast(1f)
                candidate = style.copy(
                    fontSize = nextFontPx.toSp(),
                    lineHeight = if (style.lineHeight.isSp) {
                        (style.lineHeight.toPx() * nextFontPx / style.fontSize.toPx()).toSp()
                    } else {
                        style.lineHeight
                    },
                )
            }
            candidate
        }
        Text(text, style = fittedStyle, color = color, textAlign = textAlign,
            textDecoration = textDecoration, maxLines = 1, softWrap = false)
    }
}

internal fun boardTextScale(width: Float, height: Float, textWidth: Int, textHeight: Int): Float =
    minOf(1f, width / textWidth.coerceAtLeast(1), height / textHeight.coerceAtLeast(1)).coerceAtLeast(0f)

/** The biases place the fitted label within its allotted rectangle. */
internal fun DrawScope.drawFittedBoardText(
    text: TextLayoutResult,
    bounds: Rect,
    horizontalBias: Float = 0.5f,
    verticalBias: Float = 0.5f,
) {
    val fraction = boardTextScale(bounds.width, bounds.height, text.size.width, text.size.height)
    if (fraction == 0f) return
    val topLeft = Offset(
        bounds.left + (bounds.width - text.size.width * fraction) * horizontalBias,
        bounds.top + (bounds.height - text.size.height * fraction) * verticalBias,
    )
    scale(fraction, pivot = topLeft) { drawText(text, topLeft = topLeft) }
}
