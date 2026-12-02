package com.datathecodie.witgrid.games.crazyeights

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsAction
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsEngine
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsMatch
import com.datathecodie.witgrid.engine.crazyeights.CrazyEightsState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule

/** Crazy Eights match metadata and its card-table board. */
object CrazyEightsGameModule : MatchGameModule<CrazyEightsMatch, CrazyEightsState, CrazyEightsAction> {
    override val engine = CrazyEightsEngine
    override val category = GameCategory.CARDS
    override val nameResourceId = R.string.game_crazyeights
    override val rulesResourceId = R.string.play_rules_crazyeights_match
    override val introCoachLineResourceId = R.string.intro_coach_crazyeights

    @Composable
    override fun Board(
        state: CrazyEightsState,
        enabled: Boolean,
        suggestedAction: CrazyEightsAction?,
        onAction: (CrazyEightsAction) -> Unit,
    ) {
        CrazyEightsBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: CrazyEightsState,
        enabled: Boolean,
        suggestedAction: CrazyEightsAction?,
        computerAction: CrazyEightsAction?,
        onAction: (CrazyEightsAction) -> Unit,
    ) = CrazyEightsBoard(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: CrazyEightsState, action: CrazyEightsAction): String =
        crazyEightsHintText(state, action).resolve()

    @Composable
    override fun Thumbnail(state: CrazyEightsState, modifier: Modifier) {
        Text(stringResource(nameResourceId), modifier = modifier)
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
