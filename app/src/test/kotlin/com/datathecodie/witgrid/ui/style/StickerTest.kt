package com.datathecodie.witgrid.ui.style

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StickerTest {
    @Test
    fun stickerPaletteHasClearShadingAndPreservesAlpha() {
        val base = Color(0.3f, 0.5f, 0.7f, 0.42f)

        val colors = stickerColorsFor(base)

        assertTrue(brightness(colors.lip) < brightness(colors.fill))
        assertTrue(brightness(colors.highlight) > brightness(colors.fill))
        assertTrue(brightness(colors.outline) < brightness(colors.lip))
        assertEquals(base.alpha, colors.fill.alpha)
        assertEquals(base.alpha, colors.lip.alpha)
        assertEquals(base.alpha, colors.highlight.alpha)
        assertEquals(base.alpha, colors.outline.alpha)
    }

    private fun brightness(color: Color): Float = color.red + color.green + color.blue
}
