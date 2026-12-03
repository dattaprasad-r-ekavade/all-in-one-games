package com.datathecodie.witgrid.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.theme.fitSingleLine

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    WitgridCard(modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val valueStyle = if (value.length > LONG_STAT_VALUE_LENGTH) NumberStyles.displayLong else NumberStyles.display
            Text(
                value,
                style = valueStyle,
                color = WitgridTheme.colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                autoSize = valueStyle.fitSingleLine(),
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = WitgridTheme.colors.mutedInk, textAlign = TextAlign.Center)
        }
    }
}

private const val LONG_STAT_VALUE_LENGTH = 8
