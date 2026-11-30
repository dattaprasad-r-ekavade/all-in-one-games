package com.datathecodie.witgrid.games.mazepaint

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: a short painted corridor ending in the ball. */
internal fun DrawScope.drawMazePaintMotif(colors: WitgridColors) {
    val side = size.minDimension
    drawRoundRect(colors.paper, size = Size(side, side), cornerRadius = CornerRadius(side * 0.08f))
    val count = 4
    val walls = setOf(1, 6, 8, 11, 13)
    val painted = setOf(0, 4, 5, 9, 10)
    val ball = 10
    val origin = side * 0.12f
    val cell = (side - origin * 2f) / count
    for (index in 0 until count * count) {
        val row = index / count
        val column = index % count
        val topLeft = Offset(origin + column * cell, origin + row * cell)
        val cellSize = Size(cell, cell)
        when (index) {
            in walls -> drawRect(colors.ink, topLeft, cellSize)
            in painted -> drawRect(colors.accentSoft, topLeft, cellSize)
            else -> drawRect(colors.card, topLeft, cellSize)
        }
    }
    val gridLeft = origin
    val gridSpan = cell * count
    for (line in 0..count) {
        val offset = gridLeft + line * cell
        drawLine(colors.ink, Offset(offset, gridLeft), Offset(offset, gridLeft + gridSpan), side * 0.012f)
        drawLine(colors.ink, Offset(gridLeft, offset), Offset(gridLeft + gridSpan, offset), side * 0.012f)
    }
    val ballRow = ball / count
    val ballColumn = ball % count
    drawCircle(
        colors.accent,
        cell * 0.28f,
        Offset(origin + (ballColumn + 0.5f) * cell, origin + (ballRow + 0.5f) * cell),
    )
    drawRoundRect(
        colors.ink,
        size = Size(side, side),
        cornerRadius = CornerRadius(side * 0.08f),
        style = Stroke(side * 0.028f),
    )
}

/** Result thumbnail of walls, paint, and the ball on the finished board. */
internal fun DrawScope.drawMazePaintThumbnail(state: MazePaintState, colors: WitgridColors) {
    val puzzle = state.puzzle
    val cellWidth = size.width / puzzle.width
    val cellHeight = size.height / puzzle.height
    for (cell in 0 until puzzle.width * puzzle.height) {
        val row = cell / puzzle.width
        val column = cell % puzzle.width
        val topLeft = Offset(column * cellWidth, row * cellHeight)
        val cellSize = Size(cellWidth, cellHeight)
        when {
            cell in puzzle.wallCells -> drawRect(colors.ink, topLeft, cellSize)
            cell in state.paintedCells -> drawRect(colors.accentSoft, topLeft, cellSize)
            else -> drawRect(colors.card, topLeft, cellSize)
        }
    }
    for (column in 0..puzzle.width) {
        val x = column * cellWidth
        drawLine(colors.ink, Offset(x, 0f), Offset(x, size.height), strokeWidth = size.minDimension * 0.012f)
    }
    for (row in 0..puzzle.height) {
        val y = row * cellHeight
        drawLine(colors.ink, Offset(0f, y), Offset(size.width, y), strokeWidth = size.minDimension * 0.012f)
    }
    val ballRow = state.ballCell / puzzle.width
    val ballColumn = state.ballCell % puzzle.width
    val radius = minOf(cellWidth, cellHeight) * 0.27f
    val center = Offset((ballColumn + 0.5f) * cellWidth, (ballRow + 0.5f) * cellHeight)
    drawCircle(colors.accent, radius, center)
    drawCircle(colors.ink, radius, center, style = Stroke(radius * 0.18f))
}
