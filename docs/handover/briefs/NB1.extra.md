# NB1: Nuts and Bolts pseudo-3D look and movement

Owner: "nuts and bolts needs 3D animations and movement". No 3D engine: draw it so it reads as 3D, and animate the nut flight.

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/nutsbolts/**` and tests under `app/src/test/kotlin/com/datathecodie/witgrid/games/nutsbolts/`.

Do:
1. Bolts: a vertical metal rod with a horizontal linear gradient across its width (dark edge, bright centre highlight, dark edge), thread lines (thin diagonal darker stripes), a rounded head at the top and a base plate in sticker style (`drawSticker`).
2. Nuts: a hexagon nut seen from the front as a wide rounded prism: lighter top face, front face in the nut colour with a lighter centre band, darker bottom edge, outline. Keep each colour's pattern or mark for colour-blind play.
3. Movement (durations in `NutsBoltsMotion`, all through `motionDuration`; reduce motion = jump):
   - selecting a bolt lifts its top nut above the bolt (Overshoot, `WitgridMotion.QUICK`);
   - a legal move flies the nut along an arc (up, across, down) to the target bolt over `WitgridMotion.EMPHASIS`, with a slight wobble (rotation between -8 and 8 degrees) and a small bounce on landing;
   - an illegal tap shakes the lifted nut sideways (3 short shakes, about 200 ms);
   - a completed bolt (all one colour) gets a short shine sweep across its nuts.
4. Put the arc maths in a plain-Kotlin function (position at progress t from start to end with a lift height) and unit-test it: t=0 is the start, t=1 the end, the peak is above both, x is monotonic.
5. Keep input, haptics, accessibility, intro, result thumbnail and Home motif working; restyle the motif with the new nut look.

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
