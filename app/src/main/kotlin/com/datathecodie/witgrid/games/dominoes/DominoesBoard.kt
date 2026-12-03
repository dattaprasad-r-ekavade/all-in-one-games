package com.datathecodie.witgrid.games.dominoes

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun DominoesBoard(
    state: DominoesState,
    enabled: Boolean,
    suggestedAction: DominoesAction?,
    onAction: (DominoesAction) -> Unit,
    options: DominoesBoardOptions = LocalDominoesBoardOptions.current,
    modifier: Modifier = Modifier,
    computerAction: DominoesAction? = null,
) {
    var selectedTile by remember(state.hands[0], state.chain, state.actionCount) {
        mutableStateOf<DominoTile?>(null)
    }
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val placeActions = DominoesBoardInput.placements(state)
    val canDraw = DominoesBoardInput.canDraw(state)
    val isHumanTurn = DominoesBoardInput.humanCanAct(state, enabled)
    val hintedPlace = suggestedAction as? DominoesAction.Place
    val computerPlacementIndex = dominoComputerHighlightIndex(state.chain, computerAction)
    val highlightColor = WitgridTheme.colors.accent
    val drawDescription = stringResource(R.string.dominoes_hint_draw)
    val opponentLabel = stringResource(
        R.string.dominoes_opponent_tiles,
        DominoesBoardInput.opponentTileCount(state),
    )
    val boneyardLabel = stringResource(
        R.string.dominoes_boneyard_tiles,
        DominoesBoardInput.boneyardCount(state),
    )

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                opponentLabel,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dominoes-opponent-count")
                    .semantics { contentDescription = opponentLabel },
            )
            Text(
                boneyardLabel,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (computerAction == DominoesAction.Draw) {
                            Modifier.border(2.dp, highlightColor, RoundedCornerShape(4.dp))
                        } else {
                            Modifier
                        },
                    )
                    .testTag("dominoes-boneyard-count")
                    .semantics { contentDescription = boneyardLabel },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.chain.forEachIndexed { index, placement ->
                DominoesTileFace(
                    tile = placement.tile,
                    selected = index == computerPlacementIndex,
                    description = stringResource(
                        R.string.dominoes_tile_accessibility,
                        placement.leftPip,
                        placement.rightPip,
                    ),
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
                    description = stringResource(R.string.dominoes_tile_accessibility, tile.low, tile.high),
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                choices.distinctBy(DominoesAction.Place::end).forEach { action ->
                    val side = stringResource(dominoEndLabel(action.end))
                    Button(
                        enabled = isHumanTurn,
                        onClick = {
                            haptics.placement()
                            onAction(action)
                            selectedTile = null
                        },
                    ) {
                        Text(
                            stringResource(
                                R.string.dominoes_place_tile,
                                action.tile.low,
                                action.tile.high,
                                side,
                            ),
                        )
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
                Text(drawDescription)
            }
        }
    }
}

internal fun dominoComputerHighlightIndex(
    chain: List<com.datathecodie.witgrid.engine.dominoes.DominoPlacement>,
    action: DominoesAction?,
): Int? {
    val placementAction = action as? DominoesAction.Place ?: return null
    val index = when (placementAction.end) {
        com.datathecodie.witgrid.engine.dominoes.DominoEnd.LEFT -> 0
        com.datathecodie.witgrid.engine.dominoes.DominoEnd.RIGHT -> chain.lastIndex
    }
    return index.takeIf { chain.getOrNull(it)?.tile == placementAction.tile }
}

private const val HUMAN_SEAT = 0
