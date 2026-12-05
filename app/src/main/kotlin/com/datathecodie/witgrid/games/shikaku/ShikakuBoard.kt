package com.datathecodie.witgrid.games.shikaku

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.shikaku.ShikakuRules
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.ui.board.BoardCanvas
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.NumberStyles
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun ShikakuBoard(
    state: ShikakuState,
    onMoves: (List<Move>) -> Unit,
    onUndo: () -> Unit,
    options: ShikakuBoardOptions = LocalShikakuBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    val puzzle = state.puzzle
    var selectedRectangleId by remember(puzzle.id) { mutableIntStateOf(1) }
    val colors = WitgridTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val clueIdByCell = remember(puzzle) {
        IntArray(puzzle.grid.cellCount).also { ids ->
            puzzle.clueCellIndices.forEachIndexed { index, cell -> ids[cell] = index + 1 }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The clue chips need their natural height before the square board is sized.
        Box(Modifier.weight(1f, fill = false)) {
            BoardCanvas(
                gridSize = puzzle.size,
                cellDescription = { cell -> describeShikakuCell(state, cell) },
                solved = ShikakuRules.isSolved(puzzle, state),
                reduceMotion = options.reduceMotion,
                hapticsEnabled = options.hapticsEnabled,
                dragPaintEnabled = true,
                drawCell = { cell, bounds ->
                    val id = clueIdByCell[cell.index].takeIf { it != 0 }
                        ?: state.rectangleIds[cell.index]
                    val regionColor = id?.let { colors.regions[(it - 1) % colors.regions.size].color }
                    drawRect(
                        color = if (regionColor == null) colors.card else regionColor.copy(alpha = REGION_FILL_ALPHA),
                        topLeft = bounds.topLeft,
                        size = bounds.size,
                    )
                    val clue = shikakuVisibleClue(state, cell)
                    if (clue != null) {
                        val text = textMeasurer.measure(
                            AnnotatedString(clue.toString()),
                            style = NumberStyles.cell.copy(color = colors.ink),
                        )
                        val labelScale = minOf(
                            1f,
                            bounds.width * LABEL_SIZE_FRACTION / text.size.width.coerceAtLeast(1),
                            bounds.height * LABEL_SIZE_FRACTION / text.size.height.coerceAtLeast(1),
                        )
                        scale(labelScale, pivot = bounds.center) {
                            drawText(
                                text,
                                topLeft = Offset(
                                    bounds.center.x - text.size.width / 2f,
                                    bounds.center.y - text.size.height / 2f,
                                ),
                            )
                        }
                    }

                    if (id == selectedRectangleId) {
                        drawRect(
                            color = colors.accent.copy(alpha = SELECTED_FILL_ALPHA),
                            topLeft = bounds.topLeft,
                            size = bounds.size,
                        )
                    }
                    val row = cell.index / puzzle.size
                    val column = cell.index % puzzle.size
                    val borderWidth = REGION_BORDER_DP.dp.toPx()
                    if (column > 0 && id != state.rectangleIds[cell.index - 1]) {
                        drawLine(
                            colors.ink.copy(alpha = REGION_BORDER_ALPHA),
                            bounds.topLeft,
                            Offset(bounds.left, bounds.bottom),
                            borderWidth,
                        )
                    }
                    if (row > 0 && id != state.rectangleIds[cell.index - puzzle.size]) {
                        drawLine(
                            colors.ink.copy(alpha = REGION_BORDER_ALPHA),
                            bounds.topLeft,
                            Offset(bounds.right, bounds.top),
                            borderWidth,
                        )
                    }
                    if (column == puzzle.size - 1) {
                        drawLine(
                            colors.ink.copy(alpha = REGION_BORDER_ALPHA),
                            Offset(bounds.right, bounds.top),
                            bounds.bottomRight,
                            borderWidth,
                        )
                    }
                    if (row == puzzle.size - 1) {
                        drawLine(
                            colors.ink.copy(alpha = REGION_BORDER_ALPHA),
                            Offset(bounds.left, bounds.bottom),
                            bounds.bottomRight,
                            borderWidth,
                        )
                    }
                    if (clueIdByCell[cell.index] == selectedRectangleId) {
                        drawRect(
                            color = colors.accent,
                            topLeft = bounds.topLeft,
                            size = bounds.size,
                            style = Stroke(width = SELECTED_BORDER_DP.dp.toPx()),
                        )
                    }
                },
                onCellTap = { cell ->
                    val clueId = clueIdByCell[cell.index]
                    if (clueId != 0) {
                        selectedRectangleId = clueId
                    } else {
                        ShikakuBoardInput.tapMoves(state, cell, selectedRectangleId)
                            .takeIf { it.isNotEmpty() }?.let {
                                haptics.placement()
                                onMoves(it)
                            }
                    }
                },
                onDragPaint = { path ->
                    val rectangleId = ShikakuBoardInput.dragRectangleId(state, path, selectedRectangleId)
                    if (rectangleId != selectedRectangleId) selectedRectangleId = rectangleId
                    val moves = ShikakuBoardInput.dragMoves(state, path, rectangleId)
                    if (moves.isNotEmpty()) {
                        selectedRectangleId = rectangleId
                        haptics.placement()
                        onMoves(moves)
                    }
                },
                onLongPress = { cell ->
                    ShikakuBoardInput.clearMoves(state, cell).takeIf { it.isNotEmpty() }?.let {
                        haptics.clear()
                        onMoves(it)
                    }
                },
                onUndo = onUndo,
            )
        }

        Spacer(Modifier.height(Spacing.sm))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenMargin)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            puzzle.clueCellIndices.forEachIndexed { index, clueCell ->
                val clueRow = clueCell / puzzle.size + 1
                val clueColumn = clueCell % puzzle.size + 1
                val area = puzzle.clues[clueCell] ?: 0
                FilterChip(
                    selected = selectedRectangleId == index + 1,
                    onClick = { selectedRectangleId = index + 1 },
                    label = {
                        Text(stringResource(R.string.shikaku_clue_chip, area, clueRow, clueColumn))
                    },
                )
            }
        }
    }
}

@Composable
private fun describeShikakuCell(state: ShikakuState, cell: Cell): String {
    val spoken = ShikakuBoardInput.cellSpeech(state, cell)
    return when (spoken.kind) {
        ShikakuCellSpeech.CLUE -> stringResource(
            R.string.shikaku_cell_clue_accessibility,
            spoken.row,
            spoken.column,
            checkNotNull(spoken.value),
        )
        ShikakuCellSpeech.ASSIGNED -> stringResource(
            R.string.shikaku_cell_assigned_accessibility,
            spoken.row,
            spoken.column,
            checkNotNull(spoken.value),
        )
        ShikakuCellSpeech.EMPTY -> stringResource(
            R.string.shikaku_cell_empty_accessibility,
            spoken.row,
            spoken.column,
        )
    }
}

private const val REGION_FILL_ALPHA = 0.18f
private const val REGION_BORDER_ALPHA = 0.58f
private const val REGION_BORDER_DP = 2f
private const val SELECTED_FILL_ALPHA = 0.08f
private const val SELECTED_BORDER_DP = 2f
private const val LABEL_SIZE_FRACTION = 0.76f

internal fun shikakuVisibleClue(state: ShikakuState, cell: Cell): Int? = state.puzzle.clues[cell.index]
