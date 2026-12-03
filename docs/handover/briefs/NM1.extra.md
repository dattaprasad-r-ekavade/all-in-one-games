# NM1: Number Merge restyle and motion

Owner: "number merge feels like a 1996 Game Boy game". Make it look and feel like a modern sticker-style merge game.

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/numbermerge/**` and tests under `app/src/test/kotlin/com/datathecodie/witgrid/games/numbermerge/`.

Do:
1. Tiles: each value gets its own bright fill from a fixed palette of at least 11 steps (cycle hues after that), drawn with `drawSticker` and `stickerColorsFor(fill)`. Numbers in `DisplayFamily` (Lilita One), large, dark or white chosen by fill luminance for at least 3:1 contrast, fitted to the tile (shrink for 3 to 5 digits). Empty cells: a soft inset slot (slightly darker than the board, no outline). Board: a rounded sticker panel behind the grid. Works in light and dark theme.
2. Motion (all through `motionDuration`; reduce motion = jump):
   - slide: tiles move from old to new cell, `WitgridMotion.STANDARD` with `WitgridMotion.Settle`;
   - merge: the merged tile pops (scale 1 -> 1.18 -> 1) with `WitgridMotion.Overshoot` over `WitgridMotion.EMPHASIS`, after the slide;
   - spawn: a new tile scales in 0 -> 1 with overshoot, `WitgridMotion.QUICK`, after the slide.
   Derive per-tile movement from the old and new engine states in a plain-Kotlin helper (for example `NumberMergeMotionPlan`: moves cell -> cell, merges, spawn cell) and unit-test it: a single slide, a merge of two, a row with two merges, and no move.
3. Keep swipe input, haptics, accessibility (`NumberMergeAccessibility.kt`), result thumbnail and Home motif working; restyle the motif and thumbnail tiles with the same palette.
4. Update tests that check the old colours.

## Shared sticker kit API (card ST1, written in parallel; use exactly these signatures)

Package `com.datathecodie.witgrid.ui.style`. ST1 creates these files; other cards only call them.

`ui/style/Sticker.kt`
```kotlin
/** Colours for one sticker: bright fill, darker bottom lip, dark outline, light top highlight. */
data class StickerColors(val fill: Color, val lip: Color, val outline: Color, val highlight: Color)

/** Derives a full sticker palette from one base colour (lip about 25% darker, outline near-black tinted, highlight about 30% lighter). */
fun stickerColorsFor(base: Color): StickerColors

/**
 * Draws a flat 2D "sticker": soft drop shadow, darker lip under the body, rounded body in the fill colour,
 * a light highlight band on the top third, and a thick outline round the whole shape.
 * pressed = true draws the body lowered onto the lip (lip hidden), for a pushed-in look.
 */
fun DrawScope.drawSticker(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
    colors: StickerColors,
    outlineWidth: Float = size.minDimension * 0.06f,
    lipHeight: Float = size.height * 0.08f,
    shadow: Boolean = true,
    pressed: Boolean = false,
)

/** Same look as a background for any composable (buttons, chips, tiles). */
fun Modifier.sticker(
    colors: StickerColors,
    cornerRadius: Dp = 16.dp,
    outlineWidth: Dp = 3.dp,
    lipHeight: Dp = 4.dp,
    pressed: Boolean = false,
): Modifier
```

`ui/style/Motion.kt`
```kotlin
/** Shared motion timings so every game moves the same way. Milliseconds. */
object WitgridMotion {
    const val QUICK = 120      // taps, selection
    const val STANDARD = 220   // slides, moves
    const val EMPHASIS = 360   // merges, pours, wins
    val Overshoot: Easing      // slight overshoot for arrivals, e.g. CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val Settle: Easing         // FastOutSlowInEasing
}

/** 0 when reduce motion is on, else the duration. */
fun motionDuration(durationMillis: Int, reduceMotion: Boolean): Int
```

## Rules for this card
- Owner feedback (2 Dec phone pass): the app looks flat and dated next to top offline puzzle apps; tapping feels like "touching a rock"; it needs tactile and visual feedback and real motion. Target look: flat 2D "sticker" art (thick dark outline, darker bottom lip, soft shadow, bright fills, heavy rounded display font `DisplayFamily` from `ui/theme/Type.kt`). Static at rest; motion on interaction.
- Respect reduce motion: every animation must use 0 ms (jump to the end state) when the board options say `reduceMotion` is true. Use `motionDuration(...)` from the kit.
- Keep accessibility: content descriptions, colour-blind aids (hatch patterns, numbers, marks) and existing tests keep working. Do not remove existing semantics.
- Dark theme must still look right: take base colours from `WitgridTheme.colors` or the existing game palette; check text contrast on every fill.
- Do not change engine/ (rules, levels) or other games.
- No new libraries. Compose BOM is 2026.09.00.
- Sound cues already exist (`SoundCue` in `audio/GameAudio.kt`, played from the play screen); do not add a second playback.
