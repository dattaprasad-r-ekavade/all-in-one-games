package com.datathecodie.witgrid.games.chainburst

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chainburst.ChainBurstEngine
import com.datathecodie.witgrid.engine.chainburst.ChainBurstMatch
import com.datathecodie.witgrid.engine.chainburst.ChainBurstRules
import com.datathecodie.witgrid.engine.chainburst.ChainBurstState
import com.datathecodie.witgrid.engine.chainburst.Place
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.theme.WitgridTheme

object ChainBurstGameModule : MatchGameModule<ChainBurstMatch, ChainBurstState, Place> {
    override val engine = ChainBurstEngine
    override val category = GameCategory.BOARD
    override val nameResourceId = R.string.game_chainburst
    override val rulesResourceId = R.string.play_rules_chainburst
    override val introCoachLineResourceId = R.string.intro_coach_chainburst
    override fun scores(state: ChainBurstState): Pair<Int, Int> =
        state.owners.count { it == ChainBurstRules.HUMAN_PLAYER_ID } to
            state.owners.count { it == ChainBurstRules.COMPUTER_PLAYER_ID }

    @Composable
    override fun Board(state: ChainBurstState, enabled: Boolean, suggestedAction: Place?, onAction: (Place) -> Unit) {
        ChainBurstBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: ChainBurstState,
        enabled: Boolean,
        suggestedAction: Place?,
        computerAction: Place?,
        onAction: (Place) -> Unit,
    ) = ChainBurstBoard(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: ChainBurstState, action: Place): String =
        stringResource(
            R.string.board_cell_accessibility_label,
            action.cell / ChainBurstRules.COLUMNS + 1,
            action.cell % ChainBurstRules.COLUMNS + 1,
        )

    @Composable
    override fun Thumbnail(state: ChainBurstState, modifier: Modifier) {
        val colors = WitgridTheme.colors
        Canvas(modifier) {
            val cellWidth = size.width / ChainBurstRules.COLUMNS
            val cellHeight = size.height / ChainBurstRules.ROWS
            for (cell in state.owners.indices) {
                val owner = state.owners[cell]
                if (owner != 0) {
                    val x = (cell % ChainBurstRules.COLUMNS + 0.5f) * cellWidth
                    val y = (cell / ChainBurstRules.COLUMNS + 0.5f) * cellHeight
                    drawCircle(if (owner == ChainBurstRules.HUMAN_PLAYER_ID) colors.accent else colors.mutedInk, cellWidth * 0.16f, Offset(x, y))
                }
            }
        }
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
