package com.datathecodie.witgrid.games.fourinrow

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawFourInRowMotif(colors: WitgridColors) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val spacing = side * 0.115f
    val panelTop = origin + Offset(side * 0.08f, side * 0.14f)
    val panel = Size(side * 0.84f, side * 0.72f)
    val corner = CornerRadius(side * 0.075f)
    drawRoundRect(colors.accentSoft, topLeft = panelTop, size = panel, cornerRadius = corner)
    drawRoundRect(colors.ink, topLeft = panelTop, size = panel, cornerRadius = corner, style = Stroke(side * 0.02f))

    for (row in 0 until FourInRowEngine.ROWS) {
        for (column in 0 until FourInRowEngine.COLUMNS) {
            val center = panelTop + Offset(
                panel.width / 2f + (column - 3) * spacing,
                panel.height / 2f + (row - 2.5f) * spacing,
            )
            val fill = when {
                row == 5 && column in 1..4 -> colors.accent
                row == 5 && column in 5..6 || row == 4 && column == 4 -> colors.ink
                else -> colors.paper
            }
            drawCircle(fill, spacing * 0.37f, center)
        }
    }
}
