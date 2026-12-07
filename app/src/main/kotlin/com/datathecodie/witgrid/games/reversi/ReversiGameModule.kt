package com.datathecodie.witgrid.games.reversi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiMatch
import com.datathecodie.witgrid.engine.reversi.ReversiState
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.theme.WitgridTheme

/** Reversi match module and its paper-and-ink 8 by 8 board. */
object ReversiGameModule : MatchGameModule<ReversiMatch, ReversiState, ReversiAction> {
    override val engine = ReversiEngine
    override val nameResourceId = R.string.game_reversi
    override fun scores(state: ReversiState): Pair<Int, Int> =
        state.board.count { it == ReversiDisc.BLACK } to state.board.count { it == ReversiDisc.WHITE }

    @Composable
    override fun Board(
        state: ReversiState,
        enabled: Boolean,
        suggestedAction: ReversiAction?,
        onAction: (ReversiAction) -> Unit,
    ) {
        ReversiBoard(
            state = state,
            enabled = enabled,
            suggestedAction = suggestedAction,
            onAction = onAction,
        )
    }

    @Composable
    override fun BoardWithHighlight(
        state: ReversiState,
        enabled: Boolean,
        suggestedAction: ReversiAction?,
        computerAction: ReversiAction?,
        onAction: (ReversiAction) -> Unit,
    ) = Board(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: ReversiState, action: ReversiAction): String = when (action) {
        is ReversiAction.Place -> stringResource(
            R.string.board_cell_accessibility_label,
            action.cell / BOARD_SIZE + 1,
            action.cell % BOARD_SIZE + 1,
        )
        ReversiAction.Pass -> stringResource(R.string.hint_play_action_body)
    }

    @Composable
    override fun Thumbnail(state: ReversiState, modifier: Modifier) {
        val colors = WitgridTheme.colors
        Canvas(modifier = modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp))) {
            drawRect(if (colors.isDark) reversiSquareColor(true, colors.card) else colors.accent.copy(alpha = 0.2f))
            val cellSize = size.width / BOARD_SIZE
            for (cell in 0 until BOARD_CELL_COUNT) {
                val row = cell / BOARD_SIZE
                val column = cell % BOARD_SIZE
                val left = column * cellSize
                val top = row * cellSize
                drawRect(colors.ink.copy(alpha = 0.45f), Offset(left, top), Size(cellSize, cellSize), style = Stroke(0.7.dp.toPx()))
                val disc = state.board[cell]
                if (disc != ReversiDisc.EMPTY) {
                    drawCircle(
                        color = reversiDiscColor(disc),
                        radius = cellSize * 0.34f,
                        center = Offset(left + cellSize / 2f, top + cellSize / 2f),
                    )
                    // The rim keeps a black disc visible on the dark theme's board.
                    drawCircle(
                        color = colors.ink,
                        radius = cellSize * 0.34f,
                        center = Offset(left + cellSize / 2f, top + cellSize / 2f),
                        style = Stroke(1.dp.toPx()),
                    )
                }
            }
        }
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction

private const val BOARD_SIZE = 8
private const val BOARD_CELL_COUNT = BOARD_SIZE * BOARD_SIZE

