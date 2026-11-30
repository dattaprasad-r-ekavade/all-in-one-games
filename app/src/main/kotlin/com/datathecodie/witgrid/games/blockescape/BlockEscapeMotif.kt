package com.datathecodie.witgrid.games.blockescape

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home tile: a walled board, an exit gap, and the marked block aimed at it. */
internal fun DrawScope.drawBlockEscapeMotif(colors: WitgridColors) {
    val side = size.minDimension
    val pad = side * 0.14f
    val inner = side - pad * 2f
    drawPaperTile(colors, side)
    val wall = side * 0.045f
    drawRect(colors.ink, Offset(pad, pad), Size(inner, wall))
    drawRect(colors.ink, Offset(pad, pad + inner - wall), Size(inner, wall))
    drawRect(colors.ink, Offset(pad, pad), Size(wall, inner))
    drawRect(colors.ink, Offset(pad + inner - wall, pad), Size(wall, inner * 0.34f))
    drawRect(colors.ink, Offset(pad + inner - wall, pad + inner * 0.66f), Size(wall, inner * 0.34f))
    val keyHeight = inner * 0.2f
    val keyWidth = inner * 0.48f
    val keyOrigin = Offset(pad + wall * 2f, pad + (inner - keyHeight) / 2f)
    drawRoundRect(colors.accent, keyOrigin, Size(keyWidth, keyHeight), CornerRadius(keyHeight * 0.35f))
    drawRoundRect(
        colors.ink,
        Offset(pad + inner * 0.62f, pad + inner * 0.22f),
        Size(inner * 0.14f, inner * 0.56f),
        CornerRadius(side * 0.03f),
    )
}

/** Result thumbnail. An escaped key sits past the opening on the right. */
internal fun DrawScope.drawBlockEscapeThumbnail(state: BlockEscapeState, colors: WitgridColors) {
    val count = state.puzzle.boardSize.coerceAtLeast(2)
    val side = size.minDimension
    val pad = side * 0.1f
    val cell = (side - pad * 2f) / count
    val board = cell * count
    val exit = BlockEscapeRules.exitRow(count)
    drawPaperTile(colors, side)
    drawRoundRect(
        colors.ink,
        Offset(pad, pad),
        Size(board, board),
        CornerRadius(cell * 0.08f),
        style = Stroke(side * 0.02f),
    )
    drawRect(colors.paper, Offset(pad + board - side * 0.03f, pad + exit * cell), Size(side * 0.06f, cell))
    for (block in state.blocks) {
        val spanX = if (block.orientation == BlockOrientation.HORIZONTAL) block.length else 1
        val spanY = if (block.orientation == BlockOrientation.VERTICAL) block.length else 1
        val inset = cell * 0.12f
        drawRoundRect(
            if (block.isKey) colors.accent else colors.ink,
            Offset(pad + block.column * cell + inset, pad + block.row * cell + inset),
            Size(cell * spanX - inset * 2f, cell * spanY - inset * 2f),
            CornerRadius(cell * 0.2f),
        )
    }
}

private fun DrawScope.drawPaperTile(colors: WitgridColors, side: Float) {
    val radius = CornerRadius(side * 0.1f)
    drawRoundRect(colors.paper, cornerRadius = radius)
    drawRoundRect(colors.ink, cornerRadius = radius, style = Stroke(side * 0.025f))
}
