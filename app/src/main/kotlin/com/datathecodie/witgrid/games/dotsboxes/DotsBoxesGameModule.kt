package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeOrientation
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesMatch
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import com.datathecodie.witgrid.engine.dotsboxes.DrawLine
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.theme.WitgridTheme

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

    override val keepsComputerMoveMark = true

    @Composable
    override fun TurnDetails(state: DotsBoxesState) {
        val colors = WitgridTheme.colors
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LineSwatch(dotsBoxesHumanLineColor(colors))
                Text(stringResource(R.string.match_dots_score_you, state.boxOwners.count { it == 1 }))
                Spacer(Modifier.width(24.dp))
                LineSwatch(dotsBoxesComputerLineColor(colors))
                Text(stringResource(R.string.match_dots_score_computer, state.boxOwners.count { it == 2 }))
            }
            Text(
                stringResource(R.string.match_dots_box_legend),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedInk,
            )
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

/** A short line in the owner's colour, so the score row doubles as the line legend. */
@Composable
private fun LineSwatch(color: Color) {
    Canvas(Modifier.padding(end = 6.dp).size(width = 20.dp, height = 8.dp)) {
        drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
            strokeWidth = size.height / 2, cap = StrokeCap.Round)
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
