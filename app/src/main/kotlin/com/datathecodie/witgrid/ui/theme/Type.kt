package com.datathecodie.witgrid.ui.theme

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.datathecodie.witgrid.R

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

/** Heavy rounded display face (Lilita One, SIL OFL 1.1) for titles and big numbers; Inter stays for body text. */
val DisplayFamily = FontFamily(Font(R.font.lilita_one_regular, FontWeight.Normal))

private const val TABULAR_NUMERALS = "tnum"

private fun displayStyle(size: Int, line: Int, tabular: Boolean = false) = TextStyle(
    fontFamily = DisplayFamily,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontFeatureSettings = if (tabular) TABULAR_NUMERALS else null,
)

private fun style(weight: FontWeight, size: Int, line: Int, tabular: Boolean = false) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontFeatureSettings = if (tabular) TABULAR_NUMERALS else null,
)

/** Number and clue styles. All use tabular numerals so digits do not shift. */
object NumberStyles {
    val clue = style(FontWeight.Medium, 14, 18, tabular = true)
    val cell = style(FontWeight.SemiBold, 20, 24, tabular = true)
    val timer = style(FontWeight.Medium, 16, 20, tabular = true)
    val display = displayStyle(40, 48, tabular = true)
    val displayLong = displayStyle(22, 28, tabular = true)
    val score = style(FontWeight.Medium, 14, 18, tabular = true)
    val compactClue = style(FontWeight.Medium, 11, 14, tabular = true)
    val coordinate = style(FontWeight.Medium, 10, 12, tabular = true)
    val boardMark = style(FontWeight.SemiBold, 14, 16, tabular = true)
    val cardFace = style(FontWeight.SemiBold, 22, 26, tabular = true)
    val regionLabel = style(FontWeight.SemiBold, 12, 14, tabular = true)
    val keypadDigit = style(FontWeight.SemiBold, 18, 22, tabular = true)
}

internal fun TextStyle.fitSingleLine(): TextAutoSize = TextAutoSize.StepBased(
    minFontSize = NumberStyles.coordinate.fontSize,
    maxFontSize = fontSize,
)

/** Fits a scalable board glyph inside its fixed physical cell while retaining a readable floor. */
fun Density.boardGlyphStyle(
    cellSize: Dp,
    baseStyle: TextStyle = NumberStyles.cell,
    maximumCellFraction: Float = 0.72f,
    minimumSize: TextUnit = 12.sp,
    characterCount: Int = 1,
): TextStyle {
    require(maximumCellFraction > 0f && maximumCellFraction <= 1f)
    require(characterCount > 0)
    val textWidthFraction = 0.85f / (characterCount * AVERAGE_GLYPH_WIDTH_FRACTION)
    val maximumPx = cellSize.toPx() * minOf(maximumCellFraction, textWidthFraction)
    val minimumPx = minOf(minimumSize.toPx(), maximumPx)
    val fittedPx = baseStyle.fontSize.toPx().coerceIn(minimumPx, maximumPx)
    return baseStyle.copy(fontSize = fittedPx.toSp(), lineHeight = fittedPx.toSp())
}

private const val AVERAGE_GLYPH_WIDTH_FRACTION = 0.58f

val WitgridTypography = Typography(
    displayLarge = displayStyle(40, 48),
    displayMedium = displayStyle(34, 42),
    displaySmall = displayStyle(30, 38),
    headlineLarge = displayStyle(32, 40),
    headlineMedium = displayStyle(28, 36),
    headlineSmall = displayStyle(24, 32),
    titleLarge = displayStyle(22, 28),
    titleMedium = style(FontWeight.Medium, 16, 24),
    titleSmall = style(FontWeight.Medium, 14, 20),
    bodyLarge = style(FontWeight.Normal, 16, 24),
    bodyMedium = style(FontWeight.Normal, 14, 20),
    bodySmall = style(FontWeight.Normal, 14, 18),
    labelLarge = style(FontWeight.Medium, 14, 20),
    labelMedium = style(FontWeight.Medium, 14, 18),
    labelSmall = style(FontWeight.Medium, 14, 16),
)

/**
 * Lilita One has no Japanese or Korean glyphs. Android would draw those headings in the system face at
 * normal weight, which looks thin next to the heavy display style, so these languages get the system face
 * in bold for the display roles instead. Numbers keep Lilita One (it has every digit).
 */
internal fun usesSystemDisplayFace(languageCode: String): Boolean = languageCode in SYSTEM_DISPLAY_LANGUAGES

private val SYSTEM_DISPLAY_LANGUAGES = setOf("ja", "ko", "zh")

/** The typography for an app language; see [usesSystemDisplayFace]. */
fun witgridTypographyFor(languageCode: String): Typography {
    if (!usesSystemDisplayFace(languageCode)) return WitgridTypography
    return with(WitgridTypography) {
        copy(
            displayLarge = displayLarge.withSystemDisplayFace(),
            displayMedium = displayMedium.withSystemDisplayFace(),
            displaySmall = displaySmall.withSystemDisplayFace(),
            headlineLarge = headlineLarge.withSystemDisplayFace(),
            headlineMedium = headlineMedium.withSystemDisplayFace(),
            headlineSmall = headlineSmall.withSystemDisplayFace(),
            titleLarge = titleLarge.withSystemDisplayFace(),
        )
    }
}

private fun TextStyle.withSystemDisplayFace(): TextStyle =
    copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold)
