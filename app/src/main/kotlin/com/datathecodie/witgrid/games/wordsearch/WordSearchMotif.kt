package com.datathecodie.witgrid.games.wordsearch

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: a letter grid with one horizontal find and one vertical find. */
internal fun DrawScope.drawWordSearchMotif(colors: WitgridColors) {
    val side = size.minDimension
    val radius = CornerRadius(side * 0.1f)
    drawRoundRect(colors.paper, cornerRadius = radius)
    drawRoundRect(colors.ink, cornerRadius = radius, style = Stroke(side * 0.025f))
    val grid = 4
    val origin = side * 0.16f
    val cell = (side - origin * 2f) / grid
    val gap = cell * 0.16f
    val block = cell - gap
    repeat(grid * grid) { index ->
        val column = index % grid
        val row = index / grid
        drawRoundRect(
            color = colors.card,
            topLeft = Offset(origin + column * cell, origin + row * cell),
            size = Size(block, block),
            cornerRadius = CornerRadius(block * 0.18f),
        )
    }
    val stroke = side * 0.045f
    val rowY = origin + cell + block * 0.55f
    drawLine(
        color = colors.ink,
        start = Offset(origin + block * 0.15f, rowY),
        end = Offset(origin + 3f * cell + block * 0.7f, rowY),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    val columnX = origin + 2f * cell + block * 0.45f
    drawLine(
        color = colors.ink,
        start = Offset(columnX, origin + block * 0.15f),
        end = Offset(columnX, origin + 3f * cell + block * 0.7f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawCircle(colors.accent, stroke * 0.7f, Offset(origin + block * 0.15f, rowY))
    drawCircle(colors.accent, stroke * 0.7f, Offset(origin + 3f * cell + block * 0.7f, rowY))
}

/** Result thumbnail: solid marks on found letters, a line through each found word. */
internal fun DrawScope.drawWordSearchThumbnail(state: WordSearchState, colors: WitgridColors) {
    val width = state.puzzle.width.coerceAtLeast(1)
    val height = state.puzzle.height.coerceAtLeast(1)
    val side = size.minDimension
    val cellWidth = side / width
    val cellHeight = side / height
    val found = WordSearchBoardInput.foundCellIndices(state)
    drawRect(colors.paper)
    for (index in 0 until width * height) {
        val column = index % width
        val row = index / width
        val inset = minOf(cellWidth, cellHeight) * 0.28f
        val origin = Offset(column * cellWidth + inset, row * cellHeight + inset)
        val mark = Size((cellWidth - inset * 2f).coerceAtLeast(1f), (cellHeight - inset * 2f).coerceAtLeast(1f))
        if (index in found) {
            drawRect(colors.ink, origin, mark)
        } else {
            drawRect(colors.cardEdge, origin, mark, style = Stroke(minOf(cellWidth, cellHeight) * 0.08f))
        }
    }
    WordSearchBoardInput.foundLines(state).forEach { line ->
        if (line.size < 2) return@forEach
        fun center(index: Int): Offset {
            val column = index % width
            val row = index / width
            return Offset((column + 0.5f) * cellWidth, (row + 0.5f) * cellHeight)
        }
        drawLine(
            color = colors.paper,
            start = center(line.first()),
            end = center(line.last()),
            strokeWidth = minOf(cellWidth, cellHeight) * 0.16f,
            cap = StrokeCap.Round,
        )
    }
    drawRect(colors.ink, style = Stroke(side * 0.02f))
}
