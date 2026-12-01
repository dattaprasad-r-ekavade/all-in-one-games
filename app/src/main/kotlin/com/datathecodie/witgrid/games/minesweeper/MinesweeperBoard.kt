package com.datathecodie.witgrid.games.minesweeper

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.ui.theme.boardGlyphStyle
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperRules
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinesweeperBoard(
    state: MinesweeperState,
    onAction: (MinesweeperAction) -> Unit,
    onUndo: () -> Unit,
    options: MinesweeperBoardOptions = LocalMinesweeperBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val hintedCells = LocalBoardHighlightCells.current
    val board = state.puzzle.board

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.minesweeper_remaining_mines, MinesweeperRules.remainingMines(state)),
            style = NumberStyles.clue,
            color = colors.ink,
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for (row in 0 until board.rows) {
                    Row {
                        for (column in 0 until board.columns) {
                            val cell = board.cell(row, column)
                            val index = cell.index
                            val revealed = state.revealed[index]
                            val flagged = state.flagged[index]
                            val wasHit = state.hitMine == cell
                            val clue = if (revealed && !state.mines[index]) {
                                MinesweeperRules.adjacentMineCount(board, state.mines, cell)
                            } else {
                                null
                            }
                            val cellState = when {
                                wasHit -> stringResource(R.string.minesweeper_cell_mine)
                                flagged -> stringResource(R.string.minesweeper_cell_flagged)
                                clue != null -> stringResource(R.string.minesweeper_cell_number, clue)
                                else -> stringResource(R.string.minesweeper_cell_hidden)
                            }
                            val accessibleCellLabel = stringResource(
                                R.string.minesweeper_cell_accessibility_label,
                                row + 1,
                                column + 1,
                                cellState,
                            )
                            val cellBackground = minesweeperCellBackground(
                                colors = colors,
                                wasHit = wasHit,
                                revealed = revealed,
                                flagged = flagged,
                            )
                            Box(
                                modifier = Modifier
                                    .size(MINESWEEPER_CELL_TARGET_SIZE_DP.dp)
                                    .combinedClickable(
                                        enabled =
                                            MinesweeperBoardInput.actionForCell(state, index, flag = false) != null ||
                                            MinesweeperBoardInput.actionForCell(state, index, flag = true) != null,
                                        onClick = {
                                            MinesweeperBoardInput.actionForCell(state, index, flag = false)
                                                ?.let { action ->
                                                    haptics.mark()
                                                    onAction(action)
                                                }
                                        },
                                        onLongClick = {
                                            MinesweeperBoardInput.actionForCell(state, index, flag = true)
                                                ?.let { action ->
                                                    haptics.placement()
                                                    onAction(action)
                                                }
                                        },
                                    )
                                    .padding(CELL_GAP)
                                    .background(cellBackground)
                                    .border(
                                        if (cell in hintedCells) 3.dp else 1.dp,
                                        if (cell in hintedCells) colors.accent else colors.ink.copy(alpha = GRID_INK_ALPHA),
                                    )
                                    .semantics { contentDescription = accessibleCellLabel },
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    flagged -> Text(
                                        "⚑",
                                        style = with(LocalDensity.current) {
                                            boardGlyphStyle(MINESWEEPER_CELL_TARGET_SIZE_DP.dp, NumberStyles.boardMark, 0.62f)
                                        },
                                        color = colors.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    clue != null && clue > 0 -> Text(
                                        text = clue.toString(),
                                        style = with(LocalDensity.current) { boardGlyphStyle(MINESWEEPER_CELL_TARGET_SIZE_DP.dp, NumberStyles.clue, 0.62f) },
                                        color = colors.ink,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    wasHit -> Text(
                                        "✹",
                                        style = with(LocalDensity.current) {
                                            boardGlyphStyle(MINESWEEPER_CELL_TARGET_SIZE_DP.dp, NumberStyles.boardMark, 0.62f)
                                        },
                                        color = colors.paper,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val CELL_GAP = 1.dp
private const val GRID_INK_ALPHA = 0.42f

internal const val MINESWEEPER_CELL_TARGET_SIZE_DP = 48

internal fun minesweeperCellBackground(
    colors: WitgridColors,
    wasHit: Boolean,
    revealed: Boolean,
    flagged: Boolean,
) = when {
    wasHit -> colors.accent
    revealed -> colors.paper
    flagged -> colors.accentSoft
    else -> colors.cardEdge
}
