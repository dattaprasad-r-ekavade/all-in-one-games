package com.datathecodie.witgrid.games.minesweeper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperRules
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.ui.board.LocalBoardHighlightCells
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.board.FittedBoardText
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.theme.WitgridTheme
import com.datathecodie.witgrid.ui.theme.boardGlyphStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinesweeperBoard(
    state: MinesweeperState,
    onAction: (MinesweeperAction) -> Unit,
    onUndo: () -> Unit,
    options: MinesweeperBoardOptions = LocalMinesweeperBoardOptions.current,
    modifier: Modifier = Modifier,
    playLayout: (@Composable (@Composable () -> Unit, @Composable () -> Unit) -> Unit)? = null,
) {
    val colors = WitgridTheme.colors
    val flagPainter = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_flag))
    val minePainter = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_mine))
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val hintedCells = LocalBoardHighlightCells.current
    val board = state.puzzle.board
    var inputMode by remember(state.puzzle) { mutableStateOf(MinesweeperInputMode.DIG) }
    val showCounterInToolbar = LocalConfiguration.current.screenWidthDp >= MINESWEEPER_TOOLBAR_COUNTER_MIN_WIDTH_DP

    val boardContent: @Composable () -> Unit = {
        Column(modifier = modifier) {
            if (!showCounterInToolbar) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    MinesLeftPill(MinesweeperBoardInput.minesLeft(state))
                }
            }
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
                                            enabled = MinesweeperBoardInput.actionForTap(state, index, inputMode) != null ||
                                                MinesweeperBoardInput.actionForCell(state, index, flag = true) != null,
                                            onClick = {
                                                MinesweeperBoardInput.actionForTap(state, index, inputMode)?.let { action ->
                                                    if (action is MinesweeperAction.Flag) haptics.placement() else haptics.mark()
                                                    onAction(action)
                                                }
                                            },
                                            onLongClick = {
                                                MinesweeperBoardInput.actionForCell(state, index, flag = true)?.let { action ->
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
                                        flagged -> Canvas(Modifier.size(24.dp)) {
                                            val side = size.minDimension * 0.78f
                                            translate((size.width - side) / 2f, (size.height - side) / 2f) {
                                                with(flagPainter) {
                                                    draw(
                                                        androidx.compose.ui.geometry.Size(side, side),
                                                        colorFilter = ColorFilter.tint(colors.ink),
                                                    )
                                                }
                                            }
                                        }
                                        clue != null && clue > 0 -> Text(
                                            text = clue.toString(),
                                            style = with(LocalDensity.current) {
                                                boardGlyphStyle(MINESWEEPER_CELL_TARGET_SIZE_DP.dp, NumberStyles.clue, 0.62f)
                                            },
                                            color = colors.ink,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        wasHit -> Canvas(Modifier.size(24.dp)) {
                                            val side = size.minDimension * 0.78f
                                            translate((size.width - side) / 2f, (size.height - side) / 2f) {
                                                with(minePainter) {
                                                    draw(
                                                        androidx.compose.ui.geometry.Size(side, side),
                                                        colorFilter = ColorFilter.tint(colors.paper),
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
            }
        }
    }
    val modeTools: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showCounterInToolbar) {
                MinesLeftPill(MinesweeperBoardInput.minesLeft(state), Modifier.weight(1f, fill = false))
            }
            MinesweeperModeToggle(inputMode, onModeChange = { inputMode = it })
        }
    }
    if (playLayout == null) {
        boardContent()
    } else {
        playLayout(boardContent, modeTools)
    }
}

@Composable
private fun MinesweeperModeToggle(mode: MinesweeperInputMode, onModeChange: (MinesweeperInputMode) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MinesweeperModeButton(
            mode = MinesweeperInputMode.DIG,
            selected = mode == MinesweeperInputMode.DIG,
            onClick = onModeChange,
            label = R.string.minesweeper_mode_dig,
            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
        )
        MinesweeperModeButton(
            mode = MinesweeperInputMode.FLAG,
            selected = mode == MinesweeperInputMode.FLAG,
            onClick = onModeChange,
            label = R.string.minesweeper_mode_flag,
            shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
        )
    }
}

@Composable
private fun MinesweeperModeButton(
    mode: MinesweeperInputMode,
    selected: Boolean,
    onClick: (MinesweeperInputMode) -> Unit,
    label: Int,
    shape: RoundedCornerShape,
) {
    val colors = WitgridTheme.colors
    val description = stringResource(label)
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 48.dp)
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.cardEdge)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                this.selected = selected
            }
            .clickable(role = Role.RadioButton) { onClick(mode) },
        contentAlignment = Alignment.Center,
    ) {
        if (mode == MinesweeperInputMode.DIG) DigIcon(colors.ink) else FlagIcon(colors.ink)
    }
}

@Composable
private fun MinesLeftPill(minesLeft: Int, modifier: Modifier = Modifier) {
    val colors = WitgridTheme.colors
    val description = stringResource(R.string.minesweeper_remaining_mines, minesLeft)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.cardEdge)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MineIcon(colors.mutedInk)
        FittedBoardText(
            text = minesLeft.toString(),
            modifier = Modifier.padding(start = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = colors.mutedInk,
        )
    }
}

@Composable
private fun DigIcon(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val scale = size.width / 24f
        val path = Path().apply {
            moveTo(5f * scale, 19f * scale)
            lineTo(10f * scale, 14f * scale)
            lineTo(15f * scale, 19f * scale)
            close()
            moveTo(10f * scale, 14f * scale)
            lineTo(17f * scale, 7f * scale)
            moveTo(14f * scale, 6f * scale)
            lineTo(18f * scale, 10f * scale)
            moveTo(3f * scale, 21f * scale)
            lineTo(21f * scale, 21f * scale)
        }
        drawPath(path, color, style = Stroke(2f * scale, cap = StrokeCap.Round))
    }
}

@Composable
private fun FlagIcon(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val scale = size.width / 24f
        val path = Path().apply {
            moveTo(6f * scale, 21f * scale)
            lineTo(6f * scale, 3f * scale)
            moveTo(7f * scale, 4f * scale)
            lineTo(19f * scale, 7f * scale)
            lineTo(14f * scale, 12f * scale)
            lineTo(7f * scale, 10f * scale)
        }
        drawPath(path, color, style = Stroke(2f * scale, cap = StrokeCap.Round))
    }
}

@Composable
private fun MineIcon(color: Color) {
    Canvas(Modifier.size(18.dp)) {
        val scale = size.width / 18f
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        drawCircle(color, radius = 4f * scale, center = center)
        val path = Path().apply {
            moveTo(center.x, 0f); lineTo(center.x, 3f * scale)
            moveTo(center.x, 15f * scale); lineTo(center.x, size.height)
            moveTo(0f, center.y); lineTo(3f * scale, center.y)
            moveTo(15f * scale, center.y); lineTo(size.width, center.y)
            moveTo(2f * scale, 2f * scale); lineTo(4.5f * scale, 4.5f * scale)
            moveTo(13.5f * scale, 13.5f * scale); lineTo(16f * scale, 16f * scale)
            moveTo(16f * scale, 2f * scale); lineTo(13.5f * scale, 4.5f * scale)
            moveTo(4.5f * scale, 13.5f * scale); lineTo(2f * scale, 16f * scale)
        }
        drawPath(path, color, style = Stroke(1.5f * scale, cap = StrokeCap.Round))
    }
}

private val CELL_GAP = 1.dp
private const val GRID_INK_ALPHA = 0.42f
internal const val MINESWEEPER_CELL_TARGET_SIZE_DP = 48
internal const val MINESWEEPER_TOOLBAR_COUNTER_MIN_WIDTH_DP = 440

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
