package com.datathecodie.witgrid.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DigitTarget = 48.dp
private val DigitGap = 6.dp

@Composable
internal fun SudokuKeypadRows(
    size: Int,
    modifier: Modifier = Modifier,
    gap: Dp = DigitGap,
    preferredColumns: Int = if (size <= 6) size else 3,
    key: @Composable RowScope.(Int) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = playDigitColumns(size, maxWidth, gap, preferredColumns)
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

internal fun playDigitColumns(
    size: Int,
    width: Dp,
    gap: Dp = DigitGap,
    preferredColumns: Int = if (size <= 6) size else 3,
): Int {
    val targetColumns = ((width + gap) / (DigitTarget + gap)).toInt().coerceAtLeast(1)
    val columns = minOf(preferredColumns, targetColumns)
    val rows = (size + columns - 1) / columns
    return (size + rows - 1) / rows
}
