# Fidelity parity: research and plan (2 Dec 2026)

Owner feedback after a phone test against the reference app (an offline games hub built with Unity): taps feel "like touching a rock", icons look like "repurposed character set icons", chess pieces are weak and the colours are hard to tell apart, Colour Sort needs pour and fill animations, Nuts and Bolts needs depth and movement, Number Merge feels like a 1996 handheld game, animations flicker, there is no sound, and the bottom bars are too big. Question: how do we reach the reference's fidelity, and do we need a rewrite or a game engine?

Rule carried over from `ux8-simplify-plan.md`: we copy **principles only**. No names, art, colours or layouts from the reference app.

---

## 0. Short answer

- **No rewrite. No engine.** Keep `engine/`, data, storage, ads and billing. Rebuild the *presentation layer* in Compose.
- The evidence supports the lead's view, with one correction: **the reference is not 3D and not technically advanced.** Almost every board in it is flat 2D vector art drawn in one consistent "sticker" style: thick dark outline, a darker bottom lip, a soft offset shadow, bright flat fills, and a heavy rounded display font in capitals. Its board games are completely static at rest (see `ref4/notes.md`: screenshots 3 to 4 s apart are pixel-identical). Compose Canvas can draw all of this.
- So the gap is **art direction, motion, feedback and sound**, not rendering technology. An engine would not fix any of these by itself. It would cost months and duplicate the ad, billing and storage work.
- Keep an engine only as a later option for real-time action games (physics, many sprites at 60 fps). We have none of those in the current scope.

---

## 1. Gap analysis

Screenshots used. Reference: `ref2/00-home`, `ref3/h03`, `ref3/h07`, `ref5/chess-1-page`, `ref4/checkers-2-play`, `ref4/mancala-2-play`, `ref5/mines-2-play`, `ref5/sliding-2-play`, `ref5/hangman-2-play`, `ref5/sudoku-2-play`, `ref5/solitaire-1-page`, `ref2/31-match-play`, plus `ref4/notes.md`. Ours: `audit-ui/home-01`, `audit-ui/klondike-play`, `audit-ui/minesweeper-play`, `audit-ui/dotsboxes-play-01`, `audit-ui.md`.

### 1.1 Per-dimension table

| Dimension | Reference app | Witgrid today | Gap size |
|---|---|---|---|
| **Art style** | Flat vector "sticker" art. Every object has a thick near-black outline (about 4-6% of the object width), a darker band on its lower edge (a "lip", about 6-10% of height) and a soft drop shadow offset down-right (`ref4/mancala-2-play` pits and board, `ref4/checkers-2-play` discs, `ref5/mines-2-play` tiles). Home tiles are full illustrations with a scene, characters with eyes, sparkles and motion trails (`ref2/00-home`, `ref3/h03`). | Thin-line diagram thumbnails: a grid of squares or dots inside a white rounded frame (`audit-ui/home-01`, `minesweeper-play`). Pieces are drawn with simple rectangles and circles (`ChessMotif.kt` draws a rook as rectangles, a pawn as one circle). No outlines, no lip, almost no shadows: only 6 uses of `Brush.`, `shadow(` or `graphicsLayer` in all of `games/` and `ui/`. | **Large** |
| **Depth** | Pseudo-depth only, and cheap: lip + shadow + one highlight. Nothing is lit or rendered in 3D except a few action-game tiles (spiral tower, nuts stack). Even the nut stack on the home tile is flat hexagons with a lighter top face. | Fully flat. Cells and tubes are outline rectangles. | **Large**, but easy to close |
| **Colour** | Saturated, warm, one strong background colour per game (salmon for vs-bot games, slate blue for sliding puzzle, dark grey for puzzles). Two-player games use exactly two team colours and reuse them in score, pieces and pits (`mancala-2-play`). Board pieces have high contrast: white vs dark slate discs, both outlined in black (`checkers-2-play`). | Near-black background everywhere, one lavender accent, grey lines (`dotsboxes-play-01`). Low contrast between "claimed" and "unclaimed". Chess black and white pieces are hard to tell apart (owner). | **Large** |
| **Typography** | One heavy rounded display face in capitals for titles, buttons and numbers (similar in feel to free OFL faces such as Lilita One, Fredoka or Baloo 2). Numbers are huge and chunky (`sliding-2-play`). Body text rare. | Inter Regular/Medium/SemiBold only (`res/font`). Reads like a productivity app, not a game. Sentence-case labels, small numbers. | **Medium** (one font change does a lot) |
| **Buttons** | Big pill or rounded-rect buttons with a darker bottom lip, so they look pressable (`sudoku-2-play` NEW / CONTINUE, `chess-1-page` PLAY VS. BOT). Round icon buttons with a count badge (`mines-2-play` hint, `hangman-2-play`). | Flat Material buttons; flat lavender pill (`klondike-play`). | **Medium** |
| **Icons** | Custom, filled, two-tone, outlined illustrations: shovel, flag, bulb, robot face, two-people icon, bot avatar with horns (`mines-2-play`, `chess-1-page`). | Thin-stroke line icons and Unicode glyphs ("⚑", "✹"). Owner: "repurposed character set icons". | **Large** |
| **Motion** | Not observable in stills. From the art (trails, sparkles on tiles) and standard practice in this genre: short spring moves, squash on landing, particle bursts on merge/win. Idle screens do not move at all. | Some tweens exist (Colour Sort pour 240 ms tween, tube lift, sorted-tube pop 180 ms; Nuts and Bolts transfer). No springs, no arcs, no squash, no particles, no win celebration. Visible flicker (see 1.3). | **Large** |
| **Feedback** | Large press targets, lip-style buttons that visibly sink. Sound and haptics not observable in screenshots; the genre norm is a click on every tap and a reward sound on win. | `BoardHaptics` exists (SegmentTick, Confirm, LongPress, GestureEnd), but buttons have only the default ripple; the board has no press scale. No sound at all. | **Large** |
| **Layout and chrome** | Play screen: back button, one score pill or streak pill, one restart button, board, one round tool button with badge. Board is full width and centred (`checkers-2-play`, `mines-2-play`). Mode toggle for minesweeper is a two-part pill (dig / flag). | After UX8 this is closer. Still: labelled toolbar rows (Undo / Redo / Restart, then Hint on a second row, `dotsboxes-play-01`), a 1px divider, a tall bottom bar. Owner: "bottom bars too big". | **Medium** |
| **Home** | Full-bleed illustrated tiles, game name in coloured caps with an underline bar, "NEW!" sticker. A top bar with currency and "Remove ads" pill. | UX8A moves to a tile grid, but tiles are still diagram thumbnails with small text. | **Large** (art) |

### 1.2 Top 10 gaps (ordered by how much they change the feel)

1. **No sound.** No tap, place, pour, merge, win or lose cues; no music.
2. **No press feedback.** Buttons and board cells do not sink, scale or click. This is the "touching a rock" feeling.
3. **No art style.** No outlines, lips or shadows; pieces built from primitive shapes.
4. **Icons** are thin line glyphs and Unicode symbols, not illustrated game icons.
5. **Chess pieces** are weak and black/white contrast is poor.
6. **Motion** is linear tweens with no arc, overshoot, squash or settle; no win celebration.
7. **Flicker** during Colour Sort pour and similar state changes (cause found, see 1.3).
8. **Typography**: Inter everywhere; no game display face; numbers too small.
9. **Colour**: one dark theme for every game; low-contrast claimed/unclaimed states.
10. **Chrome**: labelled two-row bottom toolbar; board does not dominate.

### 1.3 Flicker: likely causes in our code

`games/coloursort/ColourSortBoard.kt` shows the classic Compose flicker pattern:

- `pourProgress` is `Animatable(1f)`. On a tap, `pour` is set, the board recomposes and draws **one frame at progress 1** (the finished pour). Only then does `LaunchedEffect(pour)` run `snapTo(0f)`. Result: one frame of the end state, then a jump back to the start.
- At the end, the effect calls `onAction(...)` and then sets `pour = null` in the same coroutine. If the new game state arrives a frame later (through a ViewModel or flow), the board shows **the old state with no pour overlay** for one frame, then the new state.
- `popScale` is `remember(tubeIndex, isSortedFull) { Animatable(...) }`. Changing a key throws away the animatable and creates a new one, which can jump.

General causes to check in every board:

| Cause | Fix |
|---|---|
| Animation value initialised to its end value, reset inside `LaunchedEffect` (one stale frame). | Set the start value in the same snapshot as the trigger: `pourProgress.snapTo(0f)` before setting `pour`, from the click handler's coroutine, or initialise from the trigger. |
| Game state applied on a different frame from the overlay removal. | Apply the action and clear the overlay in one `Snapshot.withMutableSnapshot { }`, or keep the overlay until the new state is observed (`snapshotFlow { state }.first { it != old }`). |
| `remember(key) { Animatable() }` with a changing key. | Keep one `Animatable` per item, keyed by a stable id; animate to new targets. |
| Lists or grids without stable keys (`items(key = { it.id })`). | Always give stable keys so items move instead of being recreated. |
| `AnimatedContent` or `Crossfade` around a whole board. | Animate pieces, not the board. |
| Reading fast-changing state in composition (causes recomposition every frame). | Read it in the draw phase: `Modifier.graphicsLayer { }`, `drawWithCache`, lambda `offset { }`. |
| `TextMeasurer.measure` inside the draw loop. | Measure once in `drawWithCache` or `remember`. |
| First-run jank (JIT). | Baseline profile (section 2.10). |

---

## 2. How to reach this fidelity in Jetpack Compose

All of these are in the Compose BOM we already use (`2026.09.00`) unless marked **new library**.

### 2.1 A "sticker" drawing kit (the single biggest win)

One shared helper file in `ui/board/` that every game uses:

- `drawSticker(path, fill, outline, lip, shadow)`: draw the shadow (path offset down-right, black at 20-25% alpha, optionally blurred), then the lip (path offset down by `lipHeight`, darker fill), then the fill, then a thin top highlight (`Brush.verticalGradient` from white 25% to transparent on the top third), then the outline (`Stroke(width = outlineWidth, join = StrokeJoin.Round)`).
- Pressed state = translate the body down by `lipHeight` and hide the lip. This is exactly how a pressable button looks in the reference.
- Use `Modifier.drawWithCache { }` so paths and brushes are built once per size.
- Shadows: Compose 1.9+ has `Modifier.dropShadow()` and `Modifier.innerShadow()` for box shadows with radius, spread and offset ([Android docs: Add shadows in Compose](https://developer.android.com/develop/ui/compose/graphics/draw/shadows); [release notes, Aug 2025](https://android-developers.googleblog.com/2025/08/whats-new-in-jetpack-compose-august-25-release.html)). On Canvas, a hard offset shadow (no blur) is cheaper and fits the sticker style better.
- Gradients: `Brush.radialGradient` for balls, pits and bulbs; `Brush.linearGradient` for metal (bolts) and glass (tubes); `Brush.sweepGradient` for a metallic sheen on nuts.

### 2.2 Press feedback on every tappable thing

- A shared `Modifier.pressable(onClick)` built on `MutableInteractionSource` and `collectIsPressedAsState()`:
  - scale to 0.94 with `animateFloatAsState(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))`, applied in `graphicsLayer { scaleX = s; scaleY = s }` (draw phase, no recomposition);
  - sink the lip (2.1);
  - haptic `HapticFeedbackType.KeyboardTap` or `SegmentTick` on press, `Confirm` on release;
  - sound "tick" on release (2.8).
- Replace the default ripple with a custom `IndicationNodeFactory` (the current custom `Indication` API) so every button and tile gets the same feel without repeating code.
- Board cells: on `awaitFirstDown` in `pointerInput`, scale the touched cell or piece to 0.92 and spring back on up. Feedback must start on **down**, not on up. This alone removes the "rock" feeling.

### 2.3 Motion spec (springs, not tweens)

| Event | Spec | Notes |
|---|---|---|
| Press | spring, damping 0.5-0.6, stiffness Medium (about 1500) | On down. |
| Piece move (chess, checkers, tiles) | spring, damping 0.75, stiffness MediumLow (about 400); about 180-250 ms | `Animatable<Offset, AnimationVector2D>` per piece, keyed by piece id. |
| Lift / select | spring, damping 0.55 | Small overshoot reads as "alive". |
| Land / place | squash 1.0 → (1.12, 0.88) → 1.0 over about 120 ms | `keyframes { }` on scaleX/scaleY with `transformOrigin` at the bottom. |
| Merge (Number Merge) | pop 1.0 → 1.18 → 1.0 spring + 8-12 particles + number count-up | |
| Invalid move | shake: 3 cycles, 6 dp, 220 ms | `keyframes`. Plus a soft "nope" sound and `HapticFeedbackType.Reject`. |
| Win | 600-900 ms: board pieces bounce in a wave (stagger 30 ms by index), confetti burst, rising "win" sound | Then the result screen. |
| Idle | nothing moves | The reference is static at rest. Keep battery and calm. |

- Drag with settle: `Modifier.pointerInput { detectDragGestures }` moves an `Animatable` with `snapTo`; on release `animateTo(target, spring)` or `animateDecay(velocity, exponentialDecay())` with `VelocityTracker`.
- Respect `reduceMotion` (already in options): replace springs with 0-ms snaps but keep sounds and haptics.
- Arcs: move pieces along a quadratic Bézier (lerp start → control above → end) so cards, nuts and balls "fly" rather than slide.

### 2.4 Colour Sort: pour, drop, fill

All Canvas, no library:

1. **Lift and fly**: source tube rises (spring), then moves on an arc to beside the target tube top (`Animatable<Offset>`).
2. **Tilt**: `graphicsLayer { rotationZ = angle; transformOrigin = TransformOrigin(mouthX, mouthY) }`. Angle grows with how much liquid is leaving (about 55-90°).
3. **Liquid stays level in a tilted tube**: draw the liquid in world space, clipped to the rotated tube path (`clipPath(tubePath)` after applying the same rotation to the path with a `Matrix`), so the surface stays horizontal while the glass tilts.
4. **Stream**: a rounded line from the mouth to the target surface, width easing from thin to full to thin.
5. **Fill level**: target liquid height animates with a spring; source height animates down at the same rate.
6. **Surface wave**: the top edge is a path with two cubic Béziers whose amplitude decays (`sin(t) * amplitude * e^(-t/τ)`), driven by `withFrameNanos` only while pouring.
7. **Splash and complete**: a few droplets at impact; when a tube is sorted, a cap drops on with squash and a chime.
8. Glass look: a vertical white highlight strip at 20% alpha and a darker rim.

Pour total 500-700 ms (not 240 ms). The flicker fix in 1.3 is a precondition.

### 2.5 Nuts and Bolts: pseudo-3D without 3D

- Draw each nut as a stack of shapes: a darker hexagon side band (the "thickness"), a lighter top face, a radial highlight and an outline. This is how the reference's own tile draws it (`ref2/00-home`, top-left tile).
- Bolt: a cylinder with a `Brush.horizontalGradient` (dark–light–dark) for metal and diagonal thread lines; a base plate ellipse with a shadow.
- Move: nut rises up the bolt while **rotating** (screw-off). Simulate rotation by sliding the hex vertex positions around the axis (angle offset into the hexagon path), so a flat drawing reads as turning. Then arc across, then spin down onto the new bolt with a small bounce.
- Optional real tilt: `graphicsLayer { rotationX = 20f; cameraDistance = 12f * density }` on the whole board gives a slight top-down perspective. Use sparingly; it can blur text.
- AGSL `RuntimeShader` (API 33+) can add a metallic or glass shader via `ShaderBrush` or `RenderEffect.createRuntimeShaderEffect`. **Our minSdk is 24**, so every shader needs a gradient fallback. Treat shaders as polish, not foundation.

### 2.6 Particles and confetti

- A small particle system on Canvas: a fixed array of particles (position, velocity, rotation, colour, life) updated in `withFrameNanos` while active, drawn in one `Canvas`. 50-150 particles is cheap.
- Use it for merge bursts, sorted tube, line clear, win.
- Use `SplitMix64` only in `engine/`; UI particles may use any random source, but a seeded one keeps screenshots reproducible.

### 2.7 Animation libraries (new libraries: need owner approval)

| Library | What it gives | Licence | Size impact (approx.) | Fit |
|---|---|---|---|---|
| Lottie for Compose (`com.airbnb.android:lottie-compose`) | Plays After Effects animations exported as JSON: celebration bursts, animated icons. | Apache 2.0 | Pure Kotlin/Java; small (hundreds of KB, plus each JSON file). | Good for win screens and animated icons made by a designer. Not needed for board motion. |
| Rive (`app.rive:rive-android`) | Interactive state-machine animations with a native renderer. | Runtime MIT | Adds a native `.so` per ABI ([Rive runtime sizes](https://rive.app/docs/runtimes/runtime-sizes.md)); larger than Lottie. Needs CMake / 16 KB page alignment care. | Strong for animated characters and buttons, but the extra native code is not justified yet. |

Recommendation: start without either. Add Lottie later only if a designer delivers Lottie files.

### 2.8 Sound

- **Effects: `SoundPool`.** Low latency, preloads short clips (OGG, mono, 44.1 or 48 kHz, under 1 s). One `SoundService` interface in `app/` with a fake for tests; a `SoundPool` implementation; `setMaxStreams(6)`; `AudioAttributes.USAGE_GAME`. Load all clips at app start on a background thread.
- Pitch variation: `play(id, vol, vol, 0, 0, rate)` with `rate` 0.95-1.05 avoids the "machine gun" effect; merge sounds can rise in pitch with tile value.
- **Music: `MediaPlayer`** is enough for one looping OGG track (`isLooping = true`). Media3 ExoPlayer is a new library with more features than we need. Handle **audio focus** (`AudioFocusRequest` with `AUDIOFOCUS_GAIN`, duck to 30% on `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK`, pause on loss) and pause in `onStop`.
- Settings: separate Sound and Music switches, music **off by default** (many players listen to their own audio), sound on.
- Size budget: 20-30 effects at 10-40 KB each plus one or two music loops at 0.5-1.5 MB each: about 2-4 MB total.

### 2.9 Haptics

- We already have `BoardHaptics` on `LocalHapticFeedback`. Extend it:
  - press: `HapticFeedbackType.KeyboardTap`;
  - place: `Confirm`; invalid: `Reject`;
  - win: a short pattern via `Vibrator` and `VibrationEffect.Composition` primitives (`PRIMITIVE_CLICK`, `PRIMITIVE_TICK`, `PRIMITIVE_THUD`) on API 30+ when `areAllPrimitivesSupported()`; fall back to `HapticFeedbackConstants` otherwise.
- Keep one switch in Settings (exists: `hapticsEnabled`).

### 2.10 Images and assets

| Option | Use for | Notes |
|---|---|---|
| Canvas code (current) | Boards, pieces, tubes, nuts, tiles | Infinite resolution, zero APK cost, animatable. Keep for anything that moves or changes colour. |
| Vector drawables (`res/drawable/*.xml`, `ImageVector`) | Icons, chess pieces, card pips and suit symbols, small illustrations | Converted from SVG in Android Studio. Tint-able. Keep path count modest. |
| WebP raster (`drawable-nodpi` or density buckets) | Home tile illustrations, game-page banners, face cards | Lossy WebP at quality 80-85. One `xxhdpi` copy (about 512×512 for a tile) is usually enough; Play App Bundles deliver per-density splits automatically if we provide buckets. |
| Fonts | One OFL display face (TTF in `res/font`) | 50-150 KB. Keep Inter for small body text. |

APK budget proposal: +6 to +10 MB total for art, fonts and audio (tile art about 45 × 60 KB ≈ 2.7 MB, banners, audio about 3 MB).

### 2.11 Performance

- **Baseline profile** (`androidx.baselineprofile` Gradle plugin plus `ProfileInstaller`; new dependencies, need approval) removes most first-run jank in Compose screens.
- Do per-frame work in draw lambdas, not composition (`graphicsLayer { }`, `drawWithCache`, `Modifier.offset { }`).
- Check with the Layout Inspector recomposition counts and a macrobenchmark for frame timing.
- Test on a low-end device (2 GB RAM) and at 120 Hz.

---

## 3. Asset sources and licences

All claims checked against the cited pages on 2 Dec 2026. Re-check each file's licence when importing.

| Source | What | Licence | Attribution | Commercial OK | Fit for us |
|---|---|---|---|---|---|
| [Material Symbols](https://fonts.google.com/icons) | Icons (outlined, rounded, filled; variable weight) | Apache 2.0 | Not in app UI (keep licence notice in open-source licences screen) | Yes | Good base for chrome icons (back, restart, settings). Use **Rounded, Filled, weight 600-700** to look less "productivity". |
| [Phosphor Icons](https://phosphoricons.com/) | Icons, 6 weights incl. "fill" and "duotone" | MIT | Licence notice only | Yes | Duotone/fill fit a game look. |
| [Tabler Icons](https://tabler.io/icons) | Line and filled icons | MIT | Licence notice only | Yes | Fine, but line style is what we want to move away from. |
| [game-icons.net](https://game-icons.net/about.html) | 4,000+ game-themed icons (dice, chess, cards, shovel, flag, bomb) | CC BY 3.0 ([Iconify listing](https://icon-sets.iconify.design/game-icons/)) | **Yes**: credit each author (Lorc, Delapouite, etc.) in a credits screen | Yes | Excellent subject coverage. Single-colour silhouettes, so we recolour and add outline/lip in code. Needs a Credits screen. |
| [Kenney](https://kenney.nl/support) | UI packs, board-game pack, playing cards, particles, **audio** (UI, interface, casino, impact, music jingles) | CC0 | Not required | Yes | **Best single source.** Cartoon style close to what we need. Check each pack's file for any tool-specific terms. |
| Wikimedia "Cburnett" chess set ([search summary](https://www.wikipedia.org/wiki/File:Chess_xxd45.svg)) | The classic SVG chess pieces | Multi-licensed: GFDL, BSD, GPL, CC BY-SA 3.0 | Yes (BSD option: keep notice) | Yes, **under the BSD option** | Usable, but it is the most common look on the web and is line-art; it will not look like ours. Lichess lists the same set as GPLv2+ ([lila COPYING.md](https://raw.githubusercontent.com/lichess-org/lila/master/COPYING.md)), so take it from Commons with the BSD notice, not from lichess. |
| Lichess piece sets ([COPYING.md](https://raw.githubusercontent.com/lichess-org/lila/master/COPYING.md)) | ~40 sets | Mixed: many **CC BY-NC-SA** (not allowed: our app has ads), several GPL/AGPL (copyleft, avoid), a few permissive: `chessnut` Apache 2.0, `fantasy`/`spatial`/`celtic` MIT, `rhosgfx` CC0, `kiwen-suwi`/`Firi`/`totoy`/`papercut` CC BY 4.0 | Depends on set | Only the permissive ones | `chessnut` (Apache 2.0) and `rhosgfx` (CC0) are worth a look. Never use `alpha`, `staunty`, `maestro`, `california`, `cburnett` from that repo. |
| Byron Knoll vector playing cards ([summary](https://opengameart.org/content/playing-cards-vector-png)) | Full SVG deck | Stated public domain; **some doubt** about the ace of spades and face-card origins; a later fork is LGPL | No | Unclear | Avoid for the face cards. |
| [Kenney playing cards pack](https://kenney.nl/assets) | Card faces and backs | CC0 | No | Yes | Good for number cards; face cards are simple. |
| Our own drawn faces | Card faces, chess pieces | Ours | No | Yes | **Recommended for chess and cards**: draw a custom set in our sticker style (see 5.2). This is how we avoid looking like every other app and avoid licence risk. |
| [Freesound](https://freesound.org/) | Sound effects | **Per file**: CC0, CC BY, or CC BY-NC | CC BY: yes | Only CC0 and CC BY | Filter by CC0. Never CC BY-NC. Keep a list of file URLs. |
| Kenney audio packs | UI clicks, switches, coins, jingles, casino (card, chip) sounds | CC0 | No | Yes | **First choice for sound effects.** |
| [OpenGameArt](https://opengameart.org/) | Music loops, sfx | Per file (CC0, CC BY, CC BY-SA, GPL) | Varies | Only CC0/CC BY | Background music candidates; check each file. |
| [Google Fonts](https://fonts.google.com/) display faces (Lilita One, Fredoka, Baloo 2, Nunito Black) | Rounded heavy fonts | SIL OFL 1.1 | Notice only | Yes | Pick one display face. |

A **Credits / Open-source licences screen** becomes mandatory as soon as we use game-icons.net or any CC BY item.

---

## 4. Engine options

| Option | What we keep | What we rewrite | App size (added) | Startup | Ads / billing | Team fit | Effort |
|---|---|---|---|---|---|---|---|
| **A. Stay Compose** (recommended) | Everything: `engine/`, `bankgen/`, data, storage, ads, billing, navigation, tests | Board drawing per game (already Canvas), shared components | +6-10 MB assets only | Unchanged | Unchanged | Best: the code base and all agents are Compose/Kotlin | Foundation 2-3 weeks; then about 2-5 days per game |
| **B. Compose + embedded surface for a few games** (`AndroidView` hosting a `SurfaceView`/libGDX view) | Same as A for all other games | The chosen games' renderer and input | +3-8 MB native/Java runtime | Small hit on those games | Unchanged (host app owns them) | Medium | High per game; two render stacks to maintain |
| **C. KorGE** | `engine/` could be reused (pure Kotlin/JVM, KorGE runs Kotlin on Android) ([korge repo](https://github.com/korlibs/korge)) | All UI, navigation, storage glue; ads and billing need custom bridges | Not published; must measure. Self-described "small footprint". | Unmeasured | No official AdMob/Billing integration; write your own | Kotlin yes, but small community, docs partly marked "not reviewed" ([docs](https://docs.korge.org/targets/android)) | Rewrite of 45 game UIs: months |
| **D. libGDX** (Kotlin via KTX) | `engine/` reusable as a JVM library | All UI (Scene2D), menus, settings, storage glue | ~3-6 MB native libs per ABI | Slower than Compose cold start | Via Android backend; doable, manual | Medium; mature, Apache 2.0 | Months |
| **E. Godot** | Nothing directly; `engine/` would need a port (GDScript/C#) or a JNI plugin | Everything | ~25-40 MB template | Noticeably slower | Plugins exist; extra work | Low (new language/editor) | Many months |
| **F. Unity** (what the reference uses) | Nothing; `engine/` must be ported to C# | Everything | ~20-40 MB baseline | Slower; splash | Best ad/IAP tooling | Low; proprietary licence and editor | Many months; full rewrite |

Key points:

- The reference's polish does **not** come from Unity. Its boards are static flat vectors with shadows. Unity helps their action games (snakes, bouncy ball, archery), which are outside our scope.
- An engine would make us redo ads (UMP consent, next-gen GMA), billing, storage, accessibility (TalkBack descriptions we already have) and 45 game screens. None of that improves fidelity.
- **Recommendation: A.** Re-evaluate B only if a future game needs real-time physics or hundreds of moving sprites and the Compose prototype misses 60 fps on a low-end phone.

---

## 5. Phased plan to parity

### Phase 0: owner decisions (see end)

### Phase 1: foundation (about 2-3 weeks, cards for the lead to split)

| Card idea | Scope | Done when |
|---|---|---|
| **FX1 Design tokens** | `ui/theme`: outline width, lip height, shadow offset/alpha, corner radii, per-game background colour, team colours (high-contrast pair), display font. | Tokens used by a sample screen; light and dark checked. |
| **FX2 Sticker kit** | `ui/board/Sticker.kt`: `drawSticker`, `stickerButton`, gradient presets (metal, glass, wood, felt). | Preview sheet with button, tile, disc, card, nut. |
| **FX3 Press feedback** | Shared `IndicationNodeFactory` + `Modifier.pressable` (scale, lip sink, haptic, sound hook); board-cell press on down. | Every button and tile in app uses it; no default ripple left. |
| **FX4 Motion spec** | `ui/motion/Motion.kt`: named springs and keyframes from 2.3; reduce-motion rule; Bézier arc helper. | Unit tests for the pure maths (arc, squash curve). |
| **FX5 Sound service** | `SoundService` interface + `SoundPool` impl + fake; `MusicService` with `MediaPlayer` and audio focus; Settings switches; first 15 CC0 clips. | Tap, place, invalid, win play with no audible delay; music pauses on call/other app. |
| **FX6 Particles** | `ui/fx/Particles.kt` + `Confetti`. | 150 particles at 60 fps on a low-end device. |
| **FX7 Flicker audit** | Apply section 1.3 fixes to Colour Sort and Nuts and Bolts first, then grep all boards for the pattern. | Frame-by-frame screen recording shows no stale frame. |
| **FX8 Asset pipeline** | Folder layout, WebP export rule, SVG → vector drawable rule, credits list file, licence check step in the card template. | Credits screen lists every third-party asset. |
| **FX9 Chrome slim-down** | Icon-only round tool buttons with badges; remove two-row labelled toolbar; one top header (back, score/level pill, restart). | Board height ≥ 60% of screen on 363 dp phone. |

New libraries in this phase: **none required.** Optional: baseline profile plugin (FX10, needs approval).

### Phase 2: showcase game (1-2 weeks)

**Proposal: Colour Sort.** Reasons: the owner named it, it shows every technique at once (press, lift, arc, tilt, liquid, wave, splash, cap, particles, sound), it has the known flicker, and it is a top game in this genre. If it reaches parity, nothing else in our list is harder.

Acceptance criteria the owner can judge on the phone:

1. Tapping a tube: the tube rises within one frame of the finger touching, with a slight overshoot, a soft click and a light tick haptic.
2. Pour: the tube flies on an arc, tilts at the mouth, a stream falls, the target fills smoothly with a small wave, the source empties at the same rate. Total about 0.6 s. Liquid surface stays horizontal while the glass tilts.
3. No flicker: a 240 fps (or slow-motion) phone recording shows no frame where the pour jumps back or the old state reappears.
4. Invalid tap: the tube shakes, a soft "nope" sound and a reject haptic.
5. Sorted tube: a cap drops on with a squash and a chime; small sparkle.
6. Level win: confetti and a rising win sound, then the result screen; no ad before "Next".
7. Look: glass tubes with highlight and rim, liquid colours distinguishable for colour-blind players (pattern or symbol option kept).
8. Bottom chrome is one row of round icon buttons; the board fills the middle of the screen.
9. Sound and music can each be switched off; music off by default.
10. Smooth on the owner's phone and on a low-end test device (no dropped frames visible); reduce-motion setting removes movement but keeps sound.

Owner sign-off on the showcase gates Phase 3.

### Phase 3: per-game parity (priority order)

| # | Game | What "parity" means |
|---|---|---|
| 1 | **Home tiles** | One illustration per game in the sticker style (vector or WebP), game name in display caps with a colour bar, "New" sticker. Tiles press with the shared feedback. Biggest first-impression change. |
| 2 | **Chess / Chess Puzzles** | Our own piece set: filled shapes with thick outline, white pieces cream with dark outline, black pieces charcoal with light rim highlight, shadow under each. Wood or two-tone board with a framed edge. Move: piece lifts, arcs, lands with squash and a "clack". Capture: captured piece pops out with particles. Last-move squares tinted. Check: king pulses red once. Option: licence `chessnut` (Apache 2.0) or `rhosgfx` (CC0) if drawing our own is too slow. |
| 3 | **Nuts and Bolts** | Hex nuts with side band, top face and highlight; metal bolts with gradient and threads; screw-off rotation, arc, screw-on bounce; metal "clink" sounds; completed bolt gets a glow and chime. |
| 4 | **Number Merge** | Chunky rounded tiles with lip and shadow, colour ramp per value, display font numbers; drop with gravity and bounce; merge pop + particles + rising pitch; combo text; score count-up. |
| 5 | **Solitaire family** (Klondike, Spider, FreeCell, etc.) | Clean card faces in one style (own or Kenney CC0), felt background, card shadow; drag with lift and settle; auto-move arcs; flip with `rotationY` and `cameraDistance`; cascade win animation; "snap" and "flip" sounds. |
| 6 | **Vs-computer games** (Checkers, Mancala, Dots and Boxes, others) | Team colour pair used everywhere; outlined discs with shadow; stones that hop pit to pit (Mancala); score pill bump on change; bot "thinking" delay with a small indicator. |
| 7 | **Grid puzzles** (Pet Crowns, Binary, Nonogram, Mini Sudoku, Minesweeper, etc.) | Raised sticker tiles (like `ref5/mines-2-play`), press on down, reveal flips, flood-reveal ripple, correct-line flash, win wave. |
| 8 | Remaining games | Apply kit + sounds; game-specific motion only where the game has movement. |

Effort guide: about 2-5 working days per game once the foundation exists; chess and solitaire (art sets) longer.

### Phase 4: polish

Music tracks, Lottie (if approved) for a richer result screen, AGSL shaders on API 33+ for glass/metal with gradient fallback, baseline profile, low-end device pass.

---

## 6. Decisions the owner must make

1. **Art direction and source.** Draw our own sticker-style art in code and vectors (slower, unique, no licence risk), or start from CC0 packs (Kenney) and recolour (faster, more generic)? And: allow CC BY assets (game-icons.net), which require a Credits screen?
2. **Sound.** Approve adding sound effects (on by default) and background music (off by default), and an APK size budget of about +6-10 MB for art and audio.
3. **Libraries and scope.** Approve "no engine, Compose only", with Colour Sort as the showcase that gates the rest. Separately: approve or refuse optional libraries (Lottie, baseline profile plugin). Rive and game engines not recommended now.
