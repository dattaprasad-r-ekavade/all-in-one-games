# ST1: sticker drawing kit, shared motion timings, win burst

Owns: new `app/src/main/kotlin/com/datathecodie/witgrid/ui/style/**`, new `app/src/main/kotlin/com/datathecodie/witgrid/ui/effects/**`, `ui/screens/result/ResultScreen.kt` (win burst only), tests under `app/src/test/kotlin/com/datathecodie/witgrid/ui/style/`.

Other cards (ICN1, NM1, NB1, CS1) are being written at the same time against the API below. Implement it with EXACTLY these names, parameter names, defaults and packages. You may add more helpers, but do not rename or remove anything listed.

Also:
1. `ui/effects/WinBurst.kt`: `@Composable fun WinBurst(trigger: Any?, reduceMotion: Boolean, modifier: Modifier = Modifier)`. When `trigger` changes to non-null, draw a one-shot burst of about 24 small sticker-style confetti pieces (rounded rects and circles in the theme accent and 3 to 4 bright colours) that fly out from the top centre with gravity and fade over about 1.2 s, then draw nothing. Derive a stable layout from `trigger.hashCode()` with simple integer maths (no `kotlin.random`). Reduce motion: draw nothing.
2. Show `WinBurst` on the result screen behind the "Solved" heading for a solved level or a won match (not for a lost match). It must not block taps (no pointer input) and must not change layout size (overlay in a Box). Pass the app's reduce-motion setting (`LocalPressReduceMotion.current` from `ui/components/PressFeedback.kt` is provided from settings in `MainActivity`).
3. Unit tests (JUnit 5, plain JVM) for `stickerColorsFor` (lip darker than fill, highlight lighter than fill, outline darkest, alpha kept) and `motionDuration`.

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
