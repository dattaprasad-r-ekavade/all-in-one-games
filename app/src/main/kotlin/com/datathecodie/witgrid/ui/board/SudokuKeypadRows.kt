package com.datathecodie.witgrid.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextAlign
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
    val minimumKeyWidth = if (showRemainingCounts) {
        val measurer = rememberTextMeasurer()
        val style = keypadCountStyle()
        val widestCount = (0..size).map { stringResource(R.string.play_digit_left, it) }.maxOf { label ->
            measurer.measure(label, style, softWrap = false, maxLines = 1).size.width
        }
        // Leave one pixel for weighted row rounding after accounting for the key padding.
        with(density) { maxOf(DigitTarget, (widestCount + 2 * LabelPadding.roundToPx() + 1).toDp()) }
    } else {
        DigitTarget
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = playDigitColumns(size, maxWidth, gap, preferredColumns, minimumKeyWidth)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (rowDigits in (1..size).chunked(columns)) {
                Row(
                    Modifier.fillMaxWidth(),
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
        Text(digit.toString(), style = NumberStyles.regionLabel)
        Text(
            stringResource(R.string.play_digit_left, remaining),
            style = keypadCountStyle(),
            color = countColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun keypadCountStyle() = MaterialTheme.typography.labelSmall.copy(fontSize = MinimumBoardTextSize)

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
