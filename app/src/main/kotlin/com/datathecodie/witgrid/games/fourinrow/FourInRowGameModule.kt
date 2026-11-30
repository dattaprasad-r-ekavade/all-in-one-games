package com.datathecodie.witgrid.games.fourinrow

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.engine.fourinrow.FourInRowMatch
import com.datathecodie.witgrid.engine.fourinrow.FourInRowState
import com.datathecodie.witgrid.games.MatchGameModule

object FourInRowGameModule : MatchGameModule<FourInRowMatch, FourInRowState, FourInRowAction> {
    override val engine = FourInRowEngine
    override val nameResourceId = R.string.game_fourinrow
    override val rulesResourceId = R.string.play_rules_fourinrow
    override val introCoachLineResourceId = R.string.intro_coach_fourinrow

    @Composable
    override fun Board(
        state: FourInRowState,
        enabled: Boolean,
        suggestedAction: FourInRowAction?,
        onAction: (FourInRowAction) -> Unit,
    ) {
        FourInRowBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun HintDescription(state: FourInRowState, action: FourInRowAction): String =
        stringResource(R.string.fourinrow_hint_drop, action.column + 1)

    @Composable
    override fun Thumbnail(state: FourInRowState, modifier: Modifier) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            FourInRowBoard(state = state, enabled = false, suggestedAction = null, onAction = {})
        }
    }
}
