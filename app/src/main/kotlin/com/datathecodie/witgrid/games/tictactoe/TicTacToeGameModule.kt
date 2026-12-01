package com.datathecodie.witgrid.games.tictactoe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeEngine
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMark
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeMatch
import com.datathecodie.witgrid.engine.tictactoe.TicTacToePosition
import com.datathecodie.witgrid.engine.tictactoe.TicTacToeState
import com.datathecodie.witgrid.games.MatchGameModule
import com.datathecodie.witgrid.ui.theme.WitgridTheme

object TicTacToeGameModule : MatchGameModule<TicTacToeMatch, TicTacToeState, TicTacToePosition> {
    override val engine = TicTacToeEngine
    override val nameResourceId = R.string.game_tictactoe
    override val rulesResourceId = R.string.play_rules_tictactoe
    override val introCoachLineResourceId = R.string.intro_coach_tictactoe

    @Composable
    override fun Board(
        state: TicTacToeState,
        enabled: Boolean,
        suggestedAction: TicTacToePosition?,
        onAction: (TicTacToePosition) -> Unit,
    ) {
        TicTacToeBoard(state, enabled, suggestedAction, onAction)
    }

    @Composable
    override fun BoardWithHighlight(
        state: TicTacToeState,
        enabled: Boolean,
        suggestedAction: TicTacToePosition?,
        computerAction: TicTacToePosition?,
        onAction: (TicTacToePosition) -> Unit,
    ) = TicTacToeBoard(state, enabled, resolveComputerHighlight(suggestedAction, computerAction), onAction)

    @Composable
    override fun HintDescription(state: TicTacToeState, action: TicTacToePosition): String =
        stringResource(
            R.string.board_cell_accessibility_label,
            action.row + 1,
            action.column + 1,
        )

    @Composable
    override fun Thumbnail(state: TicTacToeState, modifier: Modifier) {
        val colors = WitgridTheme.colors
        val size = state.match.boardSize
        Canvas(modifier.fillMaxWidth()) {
            val cellWidth = this.size.width / size
            val cellHeight = this.size.height / size
            for (line in 1 until size) {
                drawLine(colors.ink.copy(alpha = 0.45f), Offset(line * cellWidth, 0f), Offset(line * cellWidth, this.size.height), 1.dp.toPx())
                drawLine(colors.ink.copy(alpha = 0.45f), Offset(0f, line * cellHeight), Offset(this.size.width, line * cellHeight), 1.dp.toPx())
            }
            state.board.forEachIndexed { index, mark ->
                val center = Offset((index % size + 0.5f) * cellWidth, (index / size + 0.5f) * cellHeight)
                val radius = minOf(cellWidth, cellHeight) * 0.27f
                when (mark) {
                    TicTacToeMark.X -> {
                        drawLine(colors.ink, center - Offset(radius, radius), center + Offset(radius, radius), 2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(colors.ink, center + Offset(radius, -radius), center + Offset(-radius, radius), 2.dp.toPx(), cap = StrokeCap.Round)
                    }
                    TicTacToeMark.O -> drawCircle(colors.accent, radius, center, style = Stroke(width = 2.dp.toPx()))
                    null -> Unit
                }
            }
        }
    }
}

internal fun <A : Any> resolveComputerHighlight(suggestedAction: A?, computerAction: A?): A? =
    computerAction ?: suggestedAction
