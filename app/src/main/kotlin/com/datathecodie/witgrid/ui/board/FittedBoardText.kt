package com.datathecodie.witgrid.ui.board

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

internal val MinimumBoardTextSize = 11.sp
internal val MinimumBoardGridTextSize = 8.sp

internal fun boardTextFontSize(fontSize: TextUnit, minimumFontSize: TextUnit = MinimumBoardTextSize): TextUnit =
    if (fontSize.isSp && fontSize.value >= minimumFontSize.value) fontSize else minimumFontSize

/** Fits a label on one line when possible and wraps at the readable minimum. */
@Composable
internal fun FittedBoardText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    textDecoration: TextDecoration? = null,
    minimumFontSize: TextUnit = MinimumBoardTextSize,
    singleLine: Boolean = false,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = if (textAlign == TextAlign.Center) Alignment.TopCenter else Alignment.TopStart,
    ) {
        val (fittedStyle, wrap) = with(density) {
            val originalFontSize = style.fontSize
            fun styleAt(fontSize: TextUnit): TextStyle = style.copy(
                textAlign = textAlign,
                fontSize = fontSize,
                lineHeight = if (
                    style.lineHeight.isSp && originalFontSize.isSp && originalFontSize.value > 0f
                ) {
                    (style.lineHeight.toPx() * fontSize.toPx() / originalFontSize.toPx()).toSp()
                } else {
                    style.lineHeight
                },
            )

            var fontSize = boardTextFontSize(originalFontSize, minimumFontSize)
            var candidate = styleAt(fontSize)
            var wrap: Boolean
            while (true) {
                val measured = measurer.measure(text, candidate, softWrap = false, maxLines = 1)
                val fraction = boardTextScale(
                    constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
                    measured.size.width, measured.size.height,
                )
                wrap = fraction < 1f || measured.hasVisualOverflow
                if (fraction >= 1f || fontSize == minimumFontSize) break
                fontSize = boardTextFontSize((fontSize.toPx() * fraction * 0.98f).toSp(), minimumFontSize)
                candidate = styleAt(fontSize)
            }
            candidate to (wrap && !singleLine)
        }
        Text(
            text = text,
            modifier = if (singleLine) Modifier.fillMaxWidth() else Modifier,
            style = fittedStyle,
            color = color,
            textDecoration = textDecoration,
            maxLines = if (wrap) 2 else 1,
            softWrap = wrap,
        )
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
