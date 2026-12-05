package com.datathecodie.witgrid.games

import androidx.compose.ui.text.TextLayoutResult

/**
 * True when a text layout hides part of its text.
 *
 * `hasVisualOverflow` also reports a width overflow when the paragraph is laid out wider than
 * the final text box, even when every line ends inside the box. Check the drawn lines instead.
 */
internal fun TextLayoutResult.clipsText(): Boolean {
    if (didOverflowHeight) return true
    val width = size.width.toFloat()
    return (0 until lineCount).any { line ->
        isLineEllipsized(line) || getLineLeft(line) < -0.5f || getLineRight(line) > width + 0.5f
    }
}
