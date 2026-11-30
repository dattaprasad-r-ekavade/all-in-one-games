package com.datathecodie.witgrid.games.shikaku

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawShikakuMotif(colors: WitgridColors) {
    drawRectangleGrid(
        side = 4,
        assignments = listOf(
            1, 1, 1, 2,
            1, 1, 1, 2,
            3, 3, 4, 2,
            3, 3, 4, 2,
        ),
        clues = setOf(0, 7, 12, 14),
        colors = colors,
    )
}

internal fun DrawScope.drawShikakuThumbnail(state: ShikakuState, colors: WitgridColors) {
    drawRectangleGrid(state.puzzle.size, state.rectangleIds, state.puzzle.clueCellIndices.toSet(), colors)
}

private fun DrawScope.drawRectangleGrid(
    side: Int,
    assignments: List<Int?>,
    clues: Set<Int>,
    colors: WitgridColors,
) {
    val edge = size.minDimension * .80f
    val origin = center - Offset(edge / 2, edge / 2)
    val cell = edge / side
    val boundary = edge * .021f
    val cellSize = Size(cell, cell)

    assignments.forEachIndexed { index, id ->
        val position = origin + Offset(index % side * cell, index / side * cell)
        val region = id?.let {
            if (colors.regions.isEmpty()) colors.accentSoft
            else colors.regions[(it - 1) % colors.regions.size].color
        }
        drawRect(region ?: colors.card, position, cellSize)
        if (index in clues) drawCircle(colors.ink, cell * .17f, position + Offset(cell / 2, cell / 2))
    }

    // Draw boundaries on top of the fills so region shape stays visible in every colourway.
    assignments.forEachIndexed { index, id ->
        val column = index % side
        val row = index / side
        val start = origin + Offset(column * cell, row * cell)
        if (column > 0) {
            val sameRegion = id != null && id == assignments[index - 1]
            drawLine(
                if (sameRegion) colors.ink.copy(alpha = .22f) else colors.ink,
                start,
                start + Offset(0f, cell),
                if (sameRegion) boundary / 3 else boundary,
            )
        }
        if (row > 0) {
            val sameRegion = id != null && id == assignments[index - side]
            drawLine(
                if (sameRegion) colors.ink.copy(alpha = .22f) else colors.ink,
                start,
                start + Offset(cell, 0f),
                if (sameRegion) boundary / 3 else boundary,
            )
        }
    }
    drawRect(colors.ink, origin, Size(edge, edge), style = Stroke(boundary))
}
