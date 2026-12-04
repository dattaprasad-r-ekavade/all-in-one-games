package com.datathecodie.witgrid.games.mancala

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.ui.theme.WitgridColors
import com.datathecodie.witgrid.ui.style.drawSticker
import com.datathecodie.witgrid.ui.style.stickerColorsFor

internal fun DrawScope.drawMancalaMotif(colors: WitgridColors) {
    drawMancalaTray(colors, showSeeds = true)
}

internal fun DrawScope.drawMancalaTray(colors: WitgridColors, showSeeds: Boolean) {
    val side = size.minDimension
    val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
    val panel = Size(side * 0.92f, side * 0.39f)
    val panelTop = origin + Offset(side * 0.04f, (side - panel.height) / 2f)
    val corner = CornerRadius(side * 0.12f)
    drawSticker(panelTop, panel, corner.x, stickerColorsFor(colors.card), outlineWidth = side * 0.018f, lipHeight = side * 0.018f)

    val store = Size(side * 0.095f, side * 0.26f)
    for ((left, ownerColor) in listOf(0.09f to colors.ink, 0.815f to colors.accent)) {
        val topLeft = origin + Offset(side * left, (side - store.height) / 2f)
        drawSticker(topLeft, store, store.width * 0.48f, stickerColorsFor(ownerColor), outlineWidth = side * 0.014f, lipHeight = side * 0.012f)
    }

    val spacing = side * 0.098f
    val northPalette = stickerColorsFor(colors.ink)
    val southPalette = stickerColorsFor(colors.accent)
    for (row in 0..1) {
        val pitHeight = if (row == 0) 0.418f else 0.582f
        for (column in 0 until MancalaRules.PIT_COUNT) {
            val center = origin + Offset(
                side / 2f + (column - 2.5f) * spacing,
                side * pitHeight,
            )
            val ownerColor = if (row == 0) colors.ink else colors.accent
            val ownerPalette = if (row == 0) northPalette else southPalette
            drawCircle(ownerColor.copy(alpha = 0.16f), spacing * 0.46f, center + Offset(0f, side * 0.006f))
            drawCircle(ownerPalette.lip, spacing * 0.42f, center + Offset(0f, side * 0.004f))
            drawCircle(ownerPalette.fill.copy(alpha = 0.22f), spacing * 0.42f, center)
            drawCircle(ownerColor, spacing * 0.42f, center, style = Stroke(side * 0.011f))
            if (showSeeds) {
                val seedShift = side * 0.014f
                val seedRadius = side * 0.009f
                val seedColor = ownerColor
                for (horizontal in listOf(-seedShift, seedShift)) {
                    val seedCenter = center + Offset(horizontal, -seedShift)
                    drawCircle(colors.ink.copy(alpha = 0.25f), seedRadius, seedCenter + Offset(0f, seedRadius * 0.3f))
                    drawCircle(ownerPalette.lip, seedRadius, seedCenter + Offset(0f, seedRadius * 0.2f))
                    drawCircle(seedColor, seedRadius, seedCenter)
                    val secondCenter = center + Offset(horizontal, seedShift)
                    drawCircle(colors.ink.copy(alpha = 0.25f), seedRadius, secondCenter + Offset(0f, seedRadius * 0.3f))
                    drawCircle(ownerPalette.lip, seedRadius, secondCenter + Offset(0f, seedRadius * 0.2f))
                    drawCircle(seedColor, seedRadius, secondCenter)
                }
            }
        }
    }
}
