package com.datathecodie.witgrid.games.mancala

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.mancala.MancalaAction
import com.datathecodie.witgrid.engine.mancala.MancalaEngine
import com.datathecodie.witgrid.engine.mancala.MancalaMatch
import com.datathecodie.witgrid.engine.mancala.MancalaState
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.games.MatchGameModule

object MancalaGameModule : MatchGameModule<MancalaMatch, MancalaState, MancalaAction> {
    override val engine = MancalaEngine
    override val nameResourceId = R.string.game_mancala
    override val rulesResourceId = R.string.play_rules_mancala
    override val introCoachLineResourceId = R.string.intro_coach_mancala
    override fun scores(state: MancalaState): Pair<Int, Int> =
        state.seeds[MancalaRules.SOUTH_STORE] to state.seeds[MancalaRules.NORTH_STORE]

    @Composable
    override fun Board(
        state: MancalaState,
        enabled: Boolean,
        suggestedAction: MancalaAction?,
        onAction: (MancalaAction) -> Unit,
    ) {
        MancalaBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: MancalaState,
        enabled: Boolean,
        suggestedAction: MancalaAction?,
        computerAction: MancalaAction?,
        onAction: (MancalaAction) -> Unit,
    ) = MancalaBoard(
        state = state,
        enabled = enabled,
        suggestedAction = suggestedAction,
        onAction = onAction,
        computerAction = computerAction,
    )

    @Composable
    override fun HintDescription(state: MancalaState, action: MancalaAction): String =
        stringResource(R.string.mancala_hint_sow, action.pit + 1)

    @Composable
    override fun Thumbnail(state: MancalaState, modifier: Modifier) {
        MancalaThumbnail(state, modifier)
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
