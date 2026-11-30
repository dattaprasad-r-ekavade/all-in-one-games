package com.datathecodie.witgrid.games.mancala

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.ui.theme.WitgridColors

internal fun DrawScope.drawMancalaMotif(colors: WitgridColors) {
    drawMancalaTray(colors, showSeeds = true)
}

internal fun DrawScope.drawMancalaTray(colors: WitgridColors, showSeeds: Boolean) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val panel = Size(side * 0.92f, side * 0.39f)
    val panelTop = origin + Offset(side * 0.04f, (side - panel.height) / 2f)
    val corner = CornerRadius(side * 0.12f)
    val stroke = Stroke(side * 0.018f)
    drawRoundRect(colors.accentSoft, topLeft = panelTop, size = panel, cornerRadius = corner)
    drawRoundRect(colors.ink, topLeft = panelTop, size = panel, cornerRadius = corner, style = stroke)

    val store = Size(side * 0.095f, side * 0.26f)
    for (left in listOf(0.09f, 0.815f)) {
        val topLeft = origin + Offset(side * left, (side - store.height) / 2f)
        drawOval(colors.card, topLeft, store)
        drawOval(colors.mutedInk, topLeft, store, style = stroke)
    }

    val spacing = side * 0.098f
    for (row in 0..1) {
        val pitHeight = if (row == 0) 0.418f else 0.582f
        for (column in 0 until MancalaRules.PIT_COUNT) {
            val center = origin + Offset(
                side / 2f + (column - 2.5f) * spacing,
                side * pitHeight,
            )
            drawCircle(colors.card, spacing * 0.44f, center)
            drawCircle(colors.mutedInk, spacing * 0.44f, center, style = Stroke(side * 0.011f))
            if (showSeeds) {
                val seedShift = side * 0.014f
                val seedRadius = side * 0.009f
                val seedColor = if (row == 0) colors.ink else colors.accent
                for (horizontal in listOf(-seedShift, seedShift)) {
                    drawCircle(seedColor, seedRadius, center + Offset(horizontal, -seedShift))
                    drawCircle(seedColor, seedRadius, center + Offset(horizontal, seedShift))
                }
            }
        }
    }
}
