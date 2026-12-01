package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeOrientation
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesMatch
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import com.datathecodie.witgrid.engine.dotsboxes.DrawLine
import com.datathecodie.witgrid.games.MatchGameModule

/** Match module for the code-drawn dots-and-boxes board. */
object DotsBoxesGameModule : MatchGameModule<DotsBoxesMatch, DotsBoxesState, DrawLine> {
    override val engine = DotsBoxesEngine
    override val nameResourceId = R.string.game_dotsboxes
    override val rulesResourceId = R.string.play_rules_dotsboxes
    override val introCoachLineResourceId = R.string.intro_coach_dotsboxes

    @Composable
    override fun Board(
        state: DotsBoxesState,
        enabled: Boolean,
        suggestedAction: DrawLine?,
        onAction: (DrawLine) -> Unit,
    ) {
        DotsBoxesBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: DotsBoxesState,
        enabled: Boolean,
        suggestedAction: DrawLine?,
        computerAction: DrawLine?,
        onAction: (DrawLine) -> Unit,
    ) {
        DotsBoxesBoard(
            state,
            enabled,
            suggestedAction,
            onAction,
            computerAction = resolveComputerHighlight(null, computerAction),
        )
    }

    @Composable
    override fun TurnDetails(state: DotsBoxesState) {
        Column {
            Text(
                stringResource(
                    R.string.match_dots_scores,
                    state.boxOwners.count { it == 1 },
                    state.boxOwners.count { it == 2 },
                ),
            )
            Text(stringResource(R.string.match_dots_box_legend))
        }
    }

    @Composable
    override fun HintDescription(state: DotsBoxesState, action: DrawLine): String =
        stringResource(R.string.dotsboxes_hint_action_body, edgeName(action))

    @Composable
    override fun Thumbnail(state: DotsBoxesState, modifier: Modifier) {
        DotsBoxesThumbnail(state, modifier)
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction

@Composable
internal fun edgeName(action: DrawLine): String {
    val edge = action.edge
    val row = edge.row + 1
    val column = edge.column + 1
    return when (edge.orientation) {
        DotsBoxesEdgeOrientation.HORIZONTAL ->
            stringResource(R.string.dotsboxes_horizontal_edge, row, column)
        DotsBoxesEdgeOrientation.VERTICAL ->
            stringResource(R.string.dotsboxes_vertical_edge, row, column)
    }
}
