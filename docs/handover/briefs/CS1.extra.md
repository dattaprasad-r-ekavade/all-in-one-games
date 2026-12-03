# CS1: Colour Sort pour, drop and fill (the showcase game)

Owner: "color sort needs proper drop/fill animations". This is the showcase for the new look; make it feel like a top liquid-sort game.

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/coloursort/**` and tests under `app/src/test/kotlin/com/datathecodie/witgrid/games/coloursort/`.

Do:
1. Look: glass tubes: rounded bottom, thick dark outline, faint glass fill, a white vertical highlight streak on the left; liquid layers in bright fills with a slightly lighter top surface line. Keep the colour-blind hatch patterns (existing `drawHatchPattern`) on the liquid. The selected tube lifts (already) and gets a soft shadow below.
2. Pour sequence on a legal move (all through `motionDuration`; reduce motion = jump to the end state):
   a. the source tube lifts and moves above and beside the target, tilting 50 to 65 degrees towards it (`WitgridMotion.STANDARD`, Settle);
   b. a liquid stream (rounded rect from the source mouth to the target mouth, in the moving colour) appears; the source top layer drains while the target fills upward, level rising smoothly (`WitgridMotion.EMPHASIS`);
   c. a small damped wobble on the target surface when the stream stops (2 to 3 oscillations, about 250 ms);
   d. the source tube returns to its slot and untilts (`WitgridMotion.STANDARD`, Overshoot).
   Ignore taps while a pour animates.
3. A tube that becomes complete (full of one colour) does the existing pop plus a cap that drops onto it and a small sparkle.
4. Fix: `ColourSortMotion` durations are called with `reduceMotion = false` hard-coded in `ColourSortBoard.kt`; use the board options' reduceMotion.
5. Put the pour geometry (tilt pivot, source position beside the target, stream start and end points, fill levels at progress t) in a plain-Kotlin helper and unit-test it: t=0 nothing moved, t=1 levels equal the new state, levels never exceed capacity.
6. Keep input, the two-finger undo gesture, haptics, accessibility, intro, previews, result thumbnail and Home motif working.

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
