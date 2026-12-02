package com.datathecodie.witgrid.games.seabattle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleEngine
import com.datathecodie.witgrid.engine.seabattle.SeaBattleMatch
import com.datathecodie.witgrid.engine.seabattle.SeaBattleState
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.theme.WitgridTheme

/** Connects the Sea Battle board to the Family C match host. */
object SeaBattleGameModule : MatchGameModule<SeaBattleMatch, SeaBattleState, SeaBattleAction> {
    override val engine = SeaBattleEngine
    override val category = GameCategory.BOARD
    override val nameResourceId = R.string.game_seabattle
    override val rulesResourceId = R.string.play_rules_seabattle
    override val introCoachLineResourceId = R.string.intro_coach_seabattle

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
    override fun BoardWithHighlight(
        state: SeaBattleState,
        enabled: Boolean,
        suggestedAction: SeaBattleAction?,
        computerAction: SeaBattleAction?,
        onAction: (SeaBattleAction) -> Unit,
    ) = Board(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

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
        val colors = WitgridTheme.colors
        val side = if (state.humanShots.isNotEmpty() || state.humanFleet == null) {
            SeaBattleBoardSide.COMPUTER
        } else {
            SeaBattleBoardSide.HUMAN
        }
        Canvas(modifier = modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp))) {
            drawRect(colors.paper)
            val boardSize = SeaBattleState.BOARD_SIZE
            val cellSize = size.width / boardSize
            for (cell in 0 until SeaBattleState.BOARD_CELLS) {
                val row = cell / boardSize
                val column = cell % boardSize
                val bounds = Rect(
                    left = column * cellSize,
                    top = row * cellSize,
                    right = (column + 1) * cellSize,
                    bottom = (row + 1) * cellSize,
                )
                drawSeaBattleCell(
                    bounds = bounds,
                    mark = SeaBattleBoardInput.mark(state, side, cell),
                    hinted = false,
                    colors = colors,
                )
            }
        }
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
