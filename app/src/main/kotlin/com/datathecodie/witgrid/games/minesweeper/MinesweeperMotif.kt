package com.datathecodie.witgrid.games.minesweeper

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperRules
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: a covered grid, a safe opening, and one flag. */
internal fun DrawScope.drawMinesweeperMotif(colors: WitgridColors) {
    val side = size.minDimension
    drawRoundRect(colors.paper, size = Size(side, side), cornerRadius = CornerRadius(side * 0.08f))
    val count = 4
    val gap = side * 0.035f
    val origin = side * 0.12f
    val cell = (side - origin * 2f - gap * (count - 1)) / count
    for (row in 0 until count) {
        for (column in 0 until count) {
            val topLeft = Offset(origin + column * (cell + gap), origin + row * (cell + gap))
            val revealed = row < 2 && column < 2
            drawRoundRect(
                color = if (revealed) colors.paper else colors.cardEdge,
                topLeft = topLeft,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.12f),
            )
            drawRoundRect(
                color = colors.ink,
                topLeft = topLeft,
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.12f),
                style = Stroke(cell * 0.08f),
            )
            when {
                row == 1 && column == 1 -> drawCircle(
                    colors.ink,
                    cell * 0.16f,
                    topLeft + Offset(cell / 2f, cell / 2f),
                )
                row == 2 && column == 3 -> drawFlag(topLeft, cell, colors)
            }
        }
    }
    drawRoundRect(
        colors.ink,
        size = Size(side, side),
        cornerRadius = CornerRadius(side * 0.08f),
        style = Stroke(side * 0.028f),
    )
}

/** Result thumbnail of revealed cells, flags, and a hit mine. */
internal fun DrawScope.drawMinesweeperThumbnail(state: MinesweeperState, colors: WitgridColors) {
    val board = state.puzzle.board
    val rows = board.rows
    val columns = board.columns
    val gap = size.minDimension / (columns.coerceAtLeast(rows) * 18f)
    val cellWidth = (size.width - gap * (columns + 1)) / columns
    val cellHeight = (size.height - gap * (rows + 1)) / rows
    val cell = minOf(cellWidth, cellHeight)
    for (row in 0 until rows) {
        for (column in 0 until columns) {
            val index = row * columns + column
            val topLeft = Offset(gap + column * (cellWidth + gap), gap + row * (cellHeight + gap))
            val cellSize = Size(cellWidth, cellHeight)
            val hit = state.hitMine?.index == index
            when {
                hit -> drawRect(colors.accent, topLeft, cellSize)
                state.revealed[index] -> drawRect(colors.paper, topLeft, cellSize)
                else -> drawRect(colors.card, topLeft, cellSize)
            }
            drawRect(colors.ink, topLeft, cellSize, style = Stroke(cell * 0.06f))
            if (state.flagged[index]) {
                drawFlag(topLeft, minOf(cellWidth, cellHeight), colors)
            } else if (state.revealed[index] && !state.mines[index]) {
                val clue = MinesweeperRules.adjacentMineCount(board, state.mines, board.cell(row, column))
                if (clue > 0) {
                    drawCircle(
                        colors.ink,
                        cell * 0.12f,
                        topLeft + Offset(cellWidth / 2f, cellHeight / 2f),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFlag(topLeft: Offset, cell: Float, colors: WitgridColors) {
    val poleX = topLeft.x + cell * 0.34f
    drawLine(
        colors.ink,
        Offset(poleX, topLeft.y + cell * 0.18f),
        Offset(poleX, topLeft.y + cell * 0.82f),
        strokeWidth = cell * 0.08f,
    )
    val flag = Path().apply {
        moveTo(poleX, topLeft.y + cell * 0.2f)
        lineTo(topLeft.x + cell * 0.78f, topLeft.y + cell * 0.36f)
        lineTo(poleX, topLeft.y + cell * 0.52f)
        close()
    }
    drawPath(flag, colors.accent)
}
