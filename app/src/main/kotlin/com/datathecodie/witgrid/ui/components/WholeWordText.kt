package com.datathecodie.witgrid.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Physical size floor, so a long word on a narrow screen at a large font scale stays readable. */
private val MinimumWordSize = 11.dp

/**
 * Text that never breaks inside a word. On a narrow screen with large text, a long name such as
 * "Minesweeper" otherwise splits into "Mineswe" and "eper". The font shrinks until the longest
 * word fits on one line; lines still wrap between words.
 */
@Composable
fun WholeWordText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    minLines: Int = 1,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The width comes from a full-width box, so it does not change when the text shrinks.
    // A plain Box keeps intrinsic measurement working for equal-height tile rows.
    var availableWidth by remember { mutableIntStateOf(0) }
    val fittedStyle = remember(text, style, availableWidth, density) {
        if (availableWidth <= 0 || !style.fontSize.isSp) {
            style
        } else {
            val words = text.split(' ', '\n').filter { it.isNotEmpty() }
            val minimumSize = with(density) { MinimumWordSize.toSp() }.value
            fun styleAt(scale: Float) = if (scale >= 1f) style else style.copy(
                fontSize = (style.fontSize.value * scale).sp,
                lineHeight = if (style.lineHeight.isSp) (style.lineHeight.value * scale).sp else style.lineHeight,
            )
            // Large font scales are not linear: a smaller sp size gets a bigger boost, so one
            // proportional step can still leave the word too wide. Measure again after each step.
            var scale = 1f
            repeat(MAX_FIT_STEPS) {
                val candidate = styleAt(scale)
                val longestWord = words.maxOfOrNull { word ->
                    measurer.measure(word, candidate, softWrap = false, maxLines = 1, density = density).size.width
                } ?: 0
                val step = wholeWordFontScale(longestWord, availableWidth, style.fontSize.value * scale, minimumSize)
                if (step >= 1f) return@repeat
                scale *= step
            }
            styleAt(scale)
        }
    }
    Box(modifier.fillMaxWidth().onSizeChanged { availableWidth = it.width }) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth(),
            style = fittedStyle,
            color = color,
            textAlign = textAlign ?: TextAlign.Unspecified,
            minLines = minLines,
        )
    }
}

/**
 * Scale for the font so that a word of [longestWordPx] fits in [maxWidthPx].
 * Never below [minimumFontSize] (in the same unit as [fontSize]) and never above 1.
 */
internal fun wholeWordFontScale(
    longestWordPx: Int,
    maxWidthPx: Int,
    fontSize: Float,
    minimumFontSize: Float,
): Float {
    // The final layout can break a word that measures a few pixels under the width,
    // so a word must fit in 95 % of the width to keep its size.
    val usableWidth = maxWidthPx * USABLE_WIDTH_FRACTION
    if (longestWordPx <= usableWidth || longestWordPx <= 0 || fontSize <= 0f) return 1f
    val fit = usableWidth / longestWordPx
    val floor = (minimumFontSize / fontSize).coerceAtMost(1f)
    return maxOf(fit, floor)
}

private const val USABLE_WIDTH_FRACTION = 0.95f
private const val MAX_FIT_STEPS = 6
