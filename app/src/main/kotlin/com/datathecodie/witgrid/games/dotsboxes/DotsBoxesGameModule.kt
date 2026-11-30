package com.datathecodie.witgrid.games.dotsboxes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    override val nameResourceId = R.string.game_unknown
    override val rulesResourceId = R.string.play_rules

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
    override fun HintDescription(state: DotsBoxesState, action: DrawLine): String =
        "Draw the ${edgeName(action)}"

    @Composable
    override fun Thumbnail(state: DotsBoxesState, modifier: Modifier) {
        DotsBoxesThumbnail(state, modifier)
    }
}

internal fun edgeName(action: DrawLine): String {
    val edge = action.edge
    val row = edge.row + 1
    val column = edge.column + 1
    return when (edge.orientation) {
        DotsBoxesEdgeOrientation.HORIZONTAL ->
            "horizontal line at row $row, column $column"
        DotsBoxesEdgeOrientation.VERTICAL ->
            "vertical line at row $row, column $column"
    }
}
