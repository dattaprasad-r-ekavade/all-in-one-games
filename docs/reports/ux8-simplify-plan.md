# UX8: fewer taps, less reading (plan, 2 Dec 2026)

Owner request (2 Dec): the UI feels bloated. A player should start a game with the fewest taps and swipes, without reading text or scrolling past text walls. Learn from the offline games app on the phone, then plan fixes.

Reference: `com.JindoBlu.OfflineGames` on the phone (CPH2767, dark). We copy **principles only**: no names, art, colours or layouts from it. Several of its game names break AGENTS.md rule 4 and must never appear in Witgrid.

---

## 1. What the reference app does

| Screen | What is on it | Text to read |
|---|---|---|
| Home | Top bar: menu, coin count, "Remove ads". Below: a 2-column grid of large picture tiles, each with the game name and a picture of the game. A "NEW!" badge on new games. Nothing else. | Game names only |
| Game page | Game name; **one** rule line ("Swipe to paint all squares to complete each level!"); a picture; one difficulty slider (shows "MEDIUM"); **one big "PLAY · Level 3" button**; "?" for the full rules. | One sentence |
| Play | Back button, "MEDIUM / Level 3" at the top centre, the board filling the screen, one round hint button with a count badge in the corner. No timer, no toolbar labels, no status lines. | Two words |

**Taps from app open to playing: 2** (game tile, then PLAY). The board takes up nearly the whole screen. The difficulty is remembered, so a returning player taps tile → PLAY.

## 2. What Witgrid does today (main at d54c7dd, phone 363 dp, font 1.15)

| Screen | What is on it | Problem |
|---|---|---|
| First start | Welcome pages and first popups (UX7B). | Too much to read before the first game. |
| Home | Date line ("Wednesday, 2 December 2026"), "Today's puzzles", a "0 days" chip, then **28 daily chips that fill the whole first screen**. The game list starts only after scrolling; each row has "Easy guided intro" under it. | The first screen has no "play this game" target. Two lists of the same games (daily chips and game rows). |
| Game page | Four identical rows "Easy / Next: level 1", "Medium / Next: level 1", ... and a wide "Watch an ad to earn one hint credit" button. | Four choices that look the same; the ad button is the most coloured thing on the page. |
| Play (Dots and Boxes) | Title, "Medium · Level 1" subtitle, a large timer pill (clipped at the right edge), board, then status text, score, a legend sentence, then a toolbar with labelled Restart and Hint (two rows at font 1.15). | The board uses about half the height; the rest is text and labels. Overlap fixed in UX7A. |

**Taps from app open to playing: 3 + one scroll** (scroll Home, tap the game, tap a difficulty). On first start, add the Welcome pages.

## 3. Principles for Witgrid

1. **One target per screen.** Every screen has one obvious next action (tile, Play, Next).
2. **Two taps to play.** Home → game → Play. A game with a level in progress can resume directly.
3. **Pictures before words.** Game tiles use the existing `Thumbnail` composables (no new art assets, no new libraries).
4. **One line of rules at most** on any screen. Full rules stay behind the "i"/"?" button.
5. **The board gets the screen.** Header and controls stay minimal; no text that changes height while you play.
6. **Show no number the player did not ask for** (UX5 rule, continued): no date line, no "Next: level 1" ×4, no zero counts.
7. Hard rules still hold: no ad during a puzzle; "Watch an ad" stays available but is not the main colour on the page; offline first.

## 4. Proposed cards

| Card | Scope | Tier | Depends on | Owner decision needed? |
|---|---|---|---|---|
| **UX8A** Home grid | Replace the game rows with a 2-column grid of tiles: thumbnail + name + "New" badge. Remove the date line. Daily puzzles become one compact row at the top ("Today's puzzles · 3 of 28 done ›" opening the Calendar/daily list) instead of 28 chips. Streak chip stays (hidden at 0, UX5A). | H | UX7B | Decided: daily row |
| **UX8B** Game page → one Play button | Replace the four pack rows with a difficulty selector (four segmented chips; remembers the last choice per game) and one large "Play · Level N" button. One rule line from the existing coach/rules text. Rewarded-ad button becomes a small text button below. | H | — | Decided: keep the game page |
| **UX8C** Play screen calm header | Centre "Medium · Level 1" under the title; timer hidden by default (per-game flag, default off; small text, not a pill, where a game turns it on); toolbar icon-only with content descriptions and a hint count badge (one row at every font scale); legend and coach lines move into the rules sheet after the first level. | H | UX7A | Decided: timer hidden |
| **UX7B** (existing) First start | No Welcome pages: open on Home. The first level of each game shows a one-line gesture hint on the board (owner decision of 1 Dec). | M | — | No (decided) |
| **UX8D** Result screen | One big "Next" button; one result line; other stats behind "Details". Check on the phone first (not yet captured for this plan). | M | — | No |

Suggested order: UX7B → UX8A → UX8B → UX8C → UX8D. UX8A and UX8B each touch only their own page; UX8C touches `PlayScreenLayout` (shared by every game), so it goes alone with a full app test run after merge.

Each card: capture before and after on the phone (363 dp, font 1.15, dark) and check font scale 2.0, 320 dp, light theme. Count taps from app open to playing in the handoff note.

## 5. Owner answers (2 Dec 2026)

All three recommendations accepted:

1. **Daily puzzles on Home:** one compact row that opens the daily list. The 28 chips leave Home.
2. **Tile tap:** opens the game page with one Play button (2 taps to play).
3. **Timer:** hidden by default. Many games do not need a timer, so it is off everywhere; a game shows it only when we decide that game needs one (a per-game flag, default off). No Settings switch is needed for now.

UX8A, UX8B and UX8C need no further owner decision.

### Original questions

1. **Daily puzzles on Home:** one compact row that opens the daily list (recommended), or keep the chips but below the game grid?
2. **Tile tap:** open the game page with one Play button (recommended; 2 taps), or start the last-played difficulty directly (1 tap, difficulty changed from the play screen)?
3. **Timer:** hidden by default (recommended; the reference app shows none), or visible as small text?
