package com.datathecodie.witgrid.games.seabattle

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleEngine
import com.datathecodie.witgrid.engine.seabattle.SeaBattleMatch
import com.datathecodie.witgrid.engine.seabattle.SeaBattleState
import com.datathecodie.witgrid.games.MatchGameModule

/** Connects the Sea Battle board to the Family C match host. */
object SeaBattleGameModule : MatchGameModule<SeaBattleMatch, SeaBattleState, SeaBattleAction> {
    override val engine = SeaBattleEngine
    override val nameResourceId = R.string.game_seabattle
    override val rulesResourceId = R.string.play_rules_seabattle

    @Composable
    override fun Board(
        state: SeaBattleState,
        enabled: Boolean,
        suggestedAction: SeaBattleAction?,
        onAction: (SeaBattleAction) -> Unit,
    ) {
        SeaBattleBoard(
            state = state,
            enabled = enabled,
            suggestedAction = suggestedAction,
            onAction = onAction,
            placeFleetLabel = stringResource(R.string.seabattle_place_fleet),
            humanFleetLabel = stringResource(R.string.seabattle_human_fleet),
            targetGridLabel = stringResource(R.string.seabattle_target_grid),
        )
    }

    @Composable
    @Suppress("UNUSED_PARAMETER")
    override fun HintDescription(state: SeaBattleState, action: SeaBattleAction): String = when (action) {
        is SeaBattleAction.PlaceFleet -> stringResource(R.string.seabattle_hint_place_fleet)
        is SeaBattleAction.Fire -> stringResource(
            R.string.seabattle_hint_fire,
            action.cell / SeaBattleState.BOARD_SIZE + 1,
            action.cell % SeaBattleState.BOARD_SIZE + 1,
        )
    }

    @Composable
    override fun Thumbnail(state: SeaBattleState, modifier: Modifier) {
        SeaBattleBoard(
            state = state,
            enabled = false,
            suggestedAction = null,
            onAction = {},
            placeFleetLabel = stringResource(R.string.seabattle_place_fleet),
            humanFleetLabel = stringResource(R.string.seabattle_human_fleet),
            targetGridLabel = stringResource(R.string.seabattle_target_grid),
            modifier = modifier,
        )
    }
}
