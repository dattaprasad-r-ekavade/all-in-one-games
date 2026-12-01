package com.datathecodie.witgrid.games.ludo

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoEngine
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.LudoState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule

/** Ludo match flow and its code-drawn board. */
object LudoGameModule : MatchGameModule<LudoMatch, LudoState, LudoAction> {
    override val engine = LudoEngine
    override val category = GameCategory.BOARD
    override val nameResourceId = R.string.game_ludo
    override val rulesResourceId = R.string.play_rules_ludo
    override val introCoachLineResourceId = R.string.intro_coach_ludo

    @Composable
    override fun Board(
        state: LudoState,
        enabled: Boolean,
        suggestedAction: LudoAction?,
        onAction: (LudoAction) -> Unit,
    ) {
        LudoBoard(
            state = state,
            enabled = enabled,
            suggestedAction = suggestedAction,
            onAction = onAction,
        )
    }

    @Composable
    override fun BoardWithHighlight(
        state: LudoState,
        enabled: Boolean,
        suggestedAction: LudoAction?,
        computerAction: LudoAction?,
        onAction: (LudoAction) -> Unit,
    ) = LudoBoard(
        state = state,
        enabled = enabled,
        suggestedAction = suggestedAction,
        onAction = onAction,
        computerAction = computerAction,
    )

    @Composable
    override fun HintDescription(state: LudoState, action: LudoAction): String = when (action) {
        LudoAction.Roll -> stringResource(R.string.ludo_hint_roll)
        is LudoAction.MoveToken -> stringResource(R.string.ludo_hint_move_token, action.token + 1)
    }

    @Composable
    override fun Thumbnail(state: LudoState, modifier: Modifier) {
        LudoBoard(
            state = state,
            enabled = false,
            suggestedAction = null,
            onAction = {},
            modifier = modifier,
        )
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
