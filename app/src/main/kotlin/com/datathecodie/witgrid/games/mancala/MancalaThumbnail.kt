package com.datathecodie.witgrid.games.mancala

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.engine.mancala.MancalaState
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
internal fun MancalaThumbnail(state: MancalaState, modifier: Modifier) {
    val colors = WitgridTheme.colors
    val northScore = state.seeds[MancalaRules.NORTH_STORE]
    val southScore = state.seeds[MancalaRules.SOUTH_STORE]
    val northDescription = stringResource(R.string.mancala_north_store_accessibility, northScore)
    val southDescription = stringResource(R.string.mancala_south_store_accessibility, southScore)
    Column(modifier = modifier.padding(bottom = Spacing.sm)) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            drawMancalaTray(colors, showSeeds = false)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            FittedBoardText(
                text = northScore.toString(),
                modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = northDescription },
                color = colors.ink,
                style = MaterialTheme.typography.titleMedium,
            )
            FittedBoardText(
                text = southScore.toString(),
                modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = southDescription },
                color = colors.ink,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
