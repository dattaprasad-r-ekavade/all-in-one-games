package com.datathecodie.witgrid.games.dominoes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dominoes.DominoEnd
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing

@Composable
fun DominoesBoard(
    state: DominoesState,
    enabled: Boolean,
    suggestedAction: DominoesAction?,
    onAction: (DominoesAction) -> Unit,
    options: DominoesBoardOptions = LocalDominoesBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var selectedTile by remember(state.hands[0], state.chain, state.actionCount) {
        mutableStateOf<DominoTile?>(null)
    }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val actions = DominoesEngine.legalActions(state)
    val placeActions = actions.filterIsInstance<DominoesAction.Place>()
    val canDraw = DominoesAction.Draw in actions
    val isHumanTurn = state.turn == HUMAN_SEAT && enabled
    val hintedPlace = suggestedAction as? DominoesAction.Place
    val drawDescription = stringResource(R.string.game_klondike_deal)

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.chain.forEach { placement ->
                DominoesTileFace(
                    tile = placement.tile,
                    description = "${placement.leftPip} ${placement.rightPip}",
                    firstPip = placement.leftPip,
                    secondPip = placement.rightPip,
                )
            }
            if (state.chain.isEmpty()) {
                Spacer(Modifier.height(4.dp))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.hands[HUMAN_SEAT].forEach { tile ->
                val tileActions = placeActions.filter { action -> action.tile == tile }
                val highlighted = tileActions.any { it == hintedPlace }
                DominoesTileFace(
                    tile = tile,
                    selected = selectedTile == tile || highlighted,
                    description = "${tile.low} ${tile.high}",
                    onClick = if (isHumanTurn && tileActions.isNotEmpty()) {
                        {
                            selectedTile = if (selectedTile == tile) null else tile
                            haptics.mark()
                        }
                    } else {
                        null
                    },
                )
            }
        }
        if (selectedTile != null) {
            val choices = placeActions.filter { it.tile == selectedTile }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                choices.distinctBy(DominoesAction.Place::end).forEach { action ->
                    val side = if (action.end == DominoEnd.LEFT) {
                        stringResource(R.string.futoshiki_side_left)
                    } else {
                        stringResource(R.string.futoshiki_side_right)
                    }
                    Button(
                        enabled = isHumanTurn,
                        onClick = {
                            haptics.placement()
                            onAction(action)
                            selectedTile = null
                        },
                    ) {
                        Text("${action.tile.low} ${action.tile.high} - $side")
                    }
                }
            }
        }
        if (canDraw) {
            Button(
                enabled = isHumanTurn,
                onClick = {
                    haptics.placement()
                    onAction(DominoesAction.Draw)
                    selectedTile = null
                },
                modifier = Modifier.semantics { contentDescription = drawDescription },
            ) {
                Text(stringResource(R.string.game_klondike_deal))
            }
        }
    }
}

private const val HUMAN_SEAT = 0
