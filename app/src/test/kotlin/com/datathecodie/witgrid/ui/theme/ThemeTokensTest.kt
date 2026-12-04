package com.datathecodie.witgrid.ui.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class ThemeTokensTest {
    private data class Setup(val regions: List<RegionHue>, val paper: Int, val ink: Int)

    private val setups = mapOf(
        "light" to Setup(RegionPalette.light, PaperInk.LIGHT_PAPER, PaperInk.LIGHT_INK),
        "dark" to Setup(RegionPalette.dark, PaperInk.DARK_PAPER, PaperInk.DARK_INK),
    )

    @Test
    fun contrastRatioMatchesKnownValues() {
        assertEquals(21.0, ColorMath.contrastRatio(0x000000, 0xFFFFFF), 0.001)
        assertEquals(1.0, ColorMath.contrastRatio(0x777777, 0x777777), 0.001)
    }

    @Test
    fun oklabLightnessOfBlackAndWhite() {
        assertEquals(0.0, ColorMath.oklabLightness(0x000000), 0.001)
        assertEquals(1.0, ColorMath.oklabLightness(0xFFFFFF), 0.001)
    }

    @Test
    fun oklchRoundTripKeepsLightness() {
        val rgb = ColorMath.oklchToRgb(0.6, 0.1, 140.0)
        assertNotNull(rgb)
        assertEquals(0.6, ColorMath.oklabLightness(rgb!!), 0.005)
    }

    @Test
    fun outOfGamutColourIsRejected() {
        assertNull(ColorMath.oklchToRgb(0.5, 0.4, 140.0))
    }

    @Test
    fun eightRegionsWithUniqueLettersHatchesAndColours() {
        setups.forEach { (name, setup) ->
            val regions = setup.regions
            assertEquals(8, regions.size, name)
            assertEquals("ABCDEFGH", regions.map { it.letter }.joinToString(""), name)
            assertEquals(8, regions.map { it.hatch }.toSet().size, name)
            assertEquals(8, regions.map { it.rgb }.toSet().size, name)
        }
    }

    @Test
    fun everyPairOfRegionColoursIsFarApartInOklab() {
        setups.forEach { (name, setup) ->
            var minimum = Double.MAX_VALUE
            for (i in setup.regions.indices) for (j in i + 1 until setup.regions.size) {
                minimum = minOf(minimum, ColorMath.oklabDistance(setup.regions[i].rgb, setup.regions[j].rgb))
            }
            assertTrue(minimum >= 0.08, "$name minimum pair distance $minimum")
        }
    }

    @Test
    fun headingsUseTheDisplayFaceAndTextUsesInter() {
        val roles = with(WitgridTypography) {
            listOf(
                displayLarge, displayMedium, displaySmall,
                headlineLarge, headlineMedium, headlineSmall,
                titleLarge, titleMedium, titleSmall,
                bodyLarge, bodyMedium, bodySmall,
                labelLarge, labelMedium, labelSmall,
            )
        }
        assertEquals(15, roles.size)
        roles.take(7).forEach { assertEquals(DisplayFamily, it.fontFamily) }
        roles.drop(7).forEach { assertEquals(InterFamily, it.fontFamily) }
        assertEquals(DisplayFamily, NumberStyles.display.fontFamily)
        assertTrue(roles.all { it.fontSize.value >= 14f })
    }

    @Test
    fun japaneseAndKoreanHeadingsUseTheBoldSystemFaceAndOthersKeepTheDisplayFace() {
        listOf("en", "de", "fr", "es", "pt").forEach { language ->
            assertTrue(witgridTypographyFor(language) === WitgridTypography, language)
        }
        listOf("ja", "ko").forEach { language ->
            val typography = witgridTypographyFor(language)
            val headings = with(typography) {
                listOf(displayLarge, displayMedium, displaySmall, headlineLarge, headlineMedium, headlineSmall, titleLarge)
            }
            headings.forEach {
                assertEquals(FontFamily.Default, it.fontFamily, language)
                assertEquals(FontWeight.Bold, it.fontWeight, language)
            }
            assertEquals(WitgridTypography.bodyMedium, typography.bodyMedium, language)
            assertEquals(WitgridTypography.titleLarge.fontSize, typography.titleLarge.fontSize, language)
        }
    }

    @Test
    fun boardGlyphsFitTheirCellsAtSupportedFontScales() {
        listOf(1f, 1.3f, 2f).forEach { fontScale ->
            val density = Density(density = 1f, fontScale = fontScale)
            with(density) {
                val glyphStyle = boardGlyphStyle(
                    cellSize = 36.dp,
                    baseStyle = NumberStyles.clue,
                    maximumCellFraction = 0.62f,
                )
                assertTrue(glyphStyle.fontSize.toPx() <= 36.dp.toPx() * 0.62f + 0.01f, "scale $fontScale")
                assertTrue(glyphStyle.fontSize.toPx() >= minOf(12.sp.toPx(), 36.dp.toPx() * 0.62f) - 0.01f, "scale $fontScale")

                val wideGlyphStyle = boardGlyphStyle(
                    cellSize = 56.dp,
                    baseStyle = NumberStyles.cell,
                    characterCount = 5,
                )
                assertTrue(wideGlyphStyle.fontSize.toPx() * 5 * 0.58f <= 56.dp.toPx() * 0.85f + 0.01f, "scale $fontScale")
            }
        }
    }

    @Test
    fun oklabDistanceKnownValues() {
        assertEquals(0.0, ColorMath.oklabDistance(0x336699, 0x336699), 1e-12)
        assertEquals(1.0, ColorMath.oklabDistance(0x000000, 0xFFFFFF), 0.001)
    }

    @Test
    fun regionLightnessIsNearlyEqual() {
        setups.forEach { (name, setup) ->
            val lightness = setup.regions.map { ColorMath.oklabLightness(it.rgb) }
            assertTrue(lightness.max() - lightness.min() < 0.01, "$name spread")
        }
    }

    @Test
    fun cellTextIsReadableOnEveryRegion() {
        setups.forEach { (name, setup) ->
            setup.regions.forEach {
                val ratio = ColorMath.contrastRatio(it.rgb, setup.ink)
                assertTrue(ratio >= 7.0, "$name ${it.letter} text contrast $ratio")
            }
        }
    }

    @Test
    fun regionsStandOutFromPaper() {
        setups.forEach { (name, setup) ->
            setup.regions.forEach {
                val ratio = ColorMath.contrastRatio(it.rgb, setup.paper)
                assertTrue(ratio >= 1.3, "$name ${it.letter} paper contrast $ratio")
            }
        }
    }

    @Test
    fun accentIsReadableInEveryColourway() {
        Colourway.entries.forEach {
            assertTrue(ColorMath.contrastRatio(it.lightAccent, PaperInk.ON_LIGHT_ACCENT) >= 4.5, "${it.id} light")
            assertTrue(ColorMath.contrastRatio(it.darkAccent, PaperInk.ON_DARK_ACCENT) >= 4.5, "${it.id} dark")
            assertTrue(ColorMath.contrastRatio(it.lightAccent, PaperInk.LIGHT_PAPER) >= 4.5, "${it.id} on paper")
            assertTrue(ColorMath.contrastRatio(it.darkAccent, PaperInk.DARK_PAPER) >= 4.5, "${it.id} on black")
        }
    }

    @Test
    fun fiveColourwaysAndInkOnPaperContrast() {
        assertEquals(5, Colourway.entries.map { it.id }.toSet().size)
        assertTrue(ColorMath.contrastRatio(PaperInk.LIGHT_INK, PaperInk.LIGHT_PAPER) >= 7.0)
        assertTrue(ColorMath.contrastRatio(PaperInk.DARK_INK, PaperInk.DARK_PAPER) >= 7.0)
        assertEquals(0x000000, PaperInk.DARK_PAPER)
    }
}
