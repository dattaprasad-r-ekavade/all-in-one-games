package com.datathecodie.witgrid.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.ui.theme.NumberStyles

private val DigitTarget = 48.dp
private val DigitGap = 6.dp
private val LabelPadding = 2.dp

@Composable
internal fun SudokuKeypadRows(
    size: Int,
    modifier: Modifier = Modifier,
    gap: Dp = DigitGap,
    preferredColumns: Int = if (size <= 6) size else 3,
    showRemainingCounts: Boolean = false,
    key: @Composable RowScope.(Int) -> Unit,
) {
    val density = LocalDensity.current
    val (minimumKeyWidth, minimumKeyHeight) = if (showRemainingCounts) {
        val measurer = rememberTextMeasurer()
        val countStyle = keypadCountStyle()
        val counts = (0..size).map { remaining ->
            val label = stringResource(R.string.play_digit_left, remaining)
            measurer.measure(label, countStyle, softWrap = false, maxLines = 1).size
        }
        val digits = (1..size).map { digit ->
            measurer.measure(digit.toString(), NumberStyles.keypadDigit, softWrap = false, maxLines = 1).size
        }
        with(density) {
            val padding = 2 * LabelPadding.roundToPx()
            val labelWidth = maxOf(counts.maxOf { it.width }, digits.maxOf { it.width })
            val labelHeight = counts.maxOf { it.height } + digits.maxOf { it.height }
            // Leave one pixel for weighted row rounding.
            maxOf(DigitTarget, (labelWidth + padding + 1).toDp()) to
                maxOf(DigitTarget, (labelHeight + padding).toDp())
        }
    } else {
        DigitTarget to DigitTarget
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = playDigitColumns(size, maxWidth, gap, preferredColumns, minimumKeyWidth)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (rowDigits in (1..size).chunked(columns)) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = minimumKeyHeight),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (digit in rowDigits) key(digit)
                }
            }
        }
    }
}

@Composable
internal fun SudokuKeypadLabels(digit: Int, remaining: Int, countColor: Color) {
    Column(
        modifier = Modifier.padding(LabelPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(digit.toString(), style = NumberStyles.keypadDigit, maxLines = 1)
        Text(
            stringResource(R.string.play_digit_left, remaining),
            style = keypadCountStyle(),
            color = countColor,
            // The key width already fits the widest count; wrapping keeps the paragraph to the key width.
            maxLines = 1,
        )
    }
}

@Composable
private fun keypadCountStyle() = MaterialTheme.typography.labelSmall.copy(
    fontSize = MinimumBoardTextSize,
    lineHeight = NumberStyles.compactClue.lineHeight,
)

internal fun playDigitColumns(
    size: Int,
    width: Dp,
    gap: Dp = DigitGap,
    preferredColumns: Int = if (size <= 6) size else 3,
    minimumKeyWidth: Dp = DigitTarget,
): Int {
    val targetColumns = ((width + gap) / (minimumKeyWidth + gap)).toInt().coerceAtLeast(1)
    val columns = minOf(preferredColumns, targetColumns)
    val rows = (size + columns - 1) / columns
    return (size + rows - 1) / rows
}
