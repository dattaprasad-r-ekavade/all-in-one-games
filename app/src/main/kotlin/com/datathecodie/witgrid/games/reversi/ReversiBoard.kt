package com.datathecodie.witgrid.games.reversi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.reversi.ReversiAction
import com.datathecodie.witgrid.engine.reversi.ReversiDisc
import com.datathecodie.witgrid.engine.reversi.ReversiEngine
import com.datathecodie.witgrid.engine.reversi.ReversiState
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun ReversiBoard(
    state: ReversiState,
    enabled: Boolean,
    suggestedAction: ReversiAction?,
    onAction: (ReversiAction) -> Unit,
    options: ReversiBoardOptions = LocalReversiBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val legalCells = remember(state) {
        ReversiEngine.legalActions(state).filterIsInstance<ReversiAction.Place>().map { it.cell }.toSet()
    }
    val forcedPass = remember(state) { ReversiEngine.legalActions(state) == listOf(ReversiAction.Pass) }
    val suggestedCell = (suggestedAction as? ReversiAction.Place)?.cell

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp)),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        repeat(BOARD_SIZE) { row ->
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(BOARD_SIZE) { column ->
                    val cell = row * BOARD_SIZE + column
                    val disc = state.board[cell]
                    val legal = cell in legalCells
                    val passCell = forcedPass && cell == 0
                    val hinted = cell == suggestedCell
                    val label = stringResource(R.string.board_cell_accessibility_label, row + 1, column + 1)
                    val accessibleLabel = if (hinted) {
                        stringResource(R.string.board_highlighted_cell_accessibility, label)
                    } else {
                        label
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = accessibleLabel
                                selected = hinted
                            }
                            .clickable(
                                enabled = enabled && (legal || passCell),
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                haptics.placement()
                                onAction(if (passCell) ReversiAction.Pass else ReversiAction.Place(cell))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            drawRect(colors.card)
                            drawRect(colors.ink.copy(alpha = 0.58f), style = Stroke(1.dp.toPx()))
                            if (disc != ReversiDisc.EMPTY) {
                                drawCircle(
                                    color = discColor(disc, colors),
                                    radius = size.minDimension * 0.37f,
                                    style = if (disc == ReversiDisc.WHITE) Stroke(1.5.dp.toPx()) else Stroke(0.5.dp.toPx()),
                                )
                                if (disc == ReversiDisc.BLACK) {
                                    drawCircle(discColor(disc, colors), radius = size.minDimension * 0.34f)
                                } else {
                                    drawCircle(colors.paper, radius = size.minDimension * 0.34f)
                                }
                            } else if (legal && enabled) {
                                drawCircle(colors.accent.copy(alpha = 0.82f), radius = size.minDimension * 0.1f)
                            }
                            if (hinted) {
                                drawCircle(colors.accent, radius = size.minDimension * 0.44f, style = Stroke(2.dp.toPx()))
                            }
                            if (disc == ReversiDisc.WHITE) {
                                drawCircle(colors.ink, radius = size.minDimension * 0.34f, style = Stroke(1.dp.toPx()))
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val BOARD_SIZE = 8

private fun discColor(disc: ReversiDisc, colors: WitgridColors): Color =
    if (disc == ReversiDisc.BLACK) colors.ink else colors.paper
