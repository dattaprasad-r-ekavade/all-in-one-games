package com.datathecodie.witgrid.games.reversi

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawReversiMotif(colors: WitgridColors) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val inset = side * 0.1f
    val boardTop = origin + Offset(inset, inset)
    val board = Size(side * 0.8f, side * 0.8f)
    val cell = board.width / 4f
    val gridWidth = side * 0.016f
    drawRect(colors.accentSoft, boardTop, board)
    drawRect(colors.mutedInk, boardTop, board, style = Stroke(gridWidth))
    for (line in 1..3) {
        val guide = line * cell
        drawLine(colors.mutedInk, boardTop + Offset(guide, 0f), boardTop + Offset(guide, board.height), gridWidth)
        drawLine(colors.mutedInk, boardTop + Offset(0f, guide), boardTop + Offset(board.width, guide), gridWidth)
    }

    for (row in 1..2) {
        for (column in 1..2) {
            val center = boardTop + Offset((column + 0.5f) * cell, (row + 0.5f) * cell)
            val radius = cell * 0.38f
            drawCircle(if (row == column) colors.paper else colors.ink, radius, center)
            drawCircle(colors.ink, radius, center, style = Stroke(gridWidth))
        }
    }
}
