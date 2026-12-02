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

---

## 6. Second look at the reference app (2 Dec, afternoon): grids and layouts

Opened three grid games (a rectangle-division game, a picture-grid logic game and a number-pairs game) on the phone. Principles only; nothing copied.

### Game page
- **Same skeleton in every game:** back (left), game name (centre), settings (right); a 2–5 line rule paragraph on a dimmed picture of the game; a large difficulty word under a face icon whose mood changes with difficulty; a slider; one big **PLAY** button with "Level N" in small text inside it; a "?" for full rules.
- **The difficulty colours the page:** the word, the slider and the Play button all take the difficulty's colour (green Easy … purple Extra Hard). The choice is visible without reading.
- **Packs variant:** a game with themed packs shows the pack list (icon, name, stars, "14/20", lock) above, with the difficulty slider and the Play button **pinned at the bottom** in the thumb zone. Play always starts the next unfinished level; the list is optional browsing.
- Their rule text is too long (up to five lines). We keep our one-line rule.

### Play screen
- **Header pattern, every game:** round back button top left, round restart button top right, centre: a small difficulty chip over a large "Level N", and sometimes the board size ("10x10"). Nothing else.
- **The board takes the full width** (16 dp side margin), square cells with small gaps, numbers only where there is a clue. An 11×12 grid still fits on a 360 dp phone with large, readable numbers.
- **Controls sit in the bottom corners:** two large round buttons (Undo bottom left, Hint bottom right with a count badge), short label under each. A mode toggle (fill / cross) sits between them only when the game needs one. **Undo is greyed out until there is a move to undo.**
- **Board grouping:** thicker lines every 5 cells on large grids; the clue of the active row is highlighted.
- **Feedback in place:** while dragging, the selected rectangle shows as a translucent colour block. When the board has a mistake, a dark card slides over the lower board: "There are mistakes on the board. A hint can fix them." with a hint icon. Tips come at the moment they help, not up front.
- **Resume:** tapping Play on a game with a level in progress went straight back into it. One game instead asked "Continue your previous game?" (Restart / Continue), an extra tap.
- **Back from a level goes straight to Home**, not to the game page.

### Things not to copy
- A banner ad under the board during play, and a full-screen ad when leaving a level. One of these opened the Play Store when a tap landed during the transition. Witgrid hard rule 1 stays: no ad during a puzzle.
- Score tiles ("Easy mode 57", "All time 327") at the top of the play screen: numbers the player did not ask for.

### What this changes in the cards
| Card | Add |
|---|---|
| UX8B | Pin the difficulty selector and the Play button to the bottom of the page (thumb zone); "Level N" inside the button; give the selected difficulty its own colour on the chip and the button (from the existing theme, no new palette). Play resumes a level in progress with no "Continue?" dialog. |
| UX8C | Header: back left, restart right, centre "Difficulty" chip over "Level N". Controls: Undo bottom left, Hint bottom right, both large round icon buttons with a short label and a count badge on Hint; Undo disabled when there is nothing to undo; a mode toggle only where a game needs it. Board full width. Thicker group lines on grids of 10+ cells where the game has a natural group. |
| UX7B / UX6M | Tips in context: show a one-line card over the lower board when it helps (first move, first mistake), never as a page before play. |
| Decided (owner, 2 Dec) | After a level, Back goes to Home (not the game page). Goes into UX8C. |

---

## 7. Third look: games against the computer (2 Dec, 12:30–12:42)

Captured Dots and Boxes, Mancala and Checkers before the phone dropped off USB. Not reached (capture later): Chess, Chess Puzzles, Reversi, Sea Battle, Four in a Row, Tic-Tac-Toe, Ludo, Dominoes, Yatzy, all puzzle games, all card games.

- **Game page (vs computer):** rule text on a picture of the game, a difficulty word over a 3-stop slider, then two big buttons: play against the computer, play against a friend on the same phone.
- **Play header = score pill:** "YOU 0" in one colour on the left, "BOT 0" in a second colour on the right, the difficulty over "VS" in the middle. The two colours are the same ones the board uses for each side, so the header is also the legend. No turn sentence, no legend line.
- **Dots and Boxes board:** the board is a light card filling the width. Every empty line is drawn as a pale wide track between large black dots, so the player sees where they can tap. Claimed lines and boxes take the owner's colour (from the Home tile: red lines and box for one side, blue for the other).
- **Calm:** nothing moves or blinks on an idle play screen (two captures 3–4 s apart are identical).
- **Checkers:** one Undo button bottom right with a count badge.

### What this changes
| Card | Add |
|---|---|
| UX8C (match games) | Replace the status/score/legend lines with one score pill in the header: "You n" and "Computer n" in the two side colours, the difficulty in the middle. The side whose turn it is gets a subtle underline (no animation). |
| UX7A follow-up | Draw empty Dots and Boxes lines as a pale wide track (tap target) instead of a faint thin line; fill a claimed box with the owner's colour at low alpha. |
| Later card | "Play against a friend" (two players on one phone) is a common option in this genre; note it for the backlog, no card yet. |

---

## 8. Fourth look: more puzzles and Checkers detail (2 Dec, 12:50–12:56)

Captured: Minesweeper, Sudoku, Hangman, Sliding Puzzle (page + play); Chess, Chess Puzzles, Memory, Solitaire, Hearts (page only). Still to capture: Reversi, Sea Battle, Four in a Row, Tic-Tac-Toe, Ludo, Dominoes, Yatzy, Water Sort, Escape, Pointers, Color Connect, Number Merge, the nuts-sort game, Spider Solitaire, FreeCell, Spades, Color Cards.

**Common game page for single-player puzzles:** back + title; 2–3 line rule on a dimmed picture; a mood face; the difficulty word; a 3-stop slider; one big PLAY with "?" beside it. Identical across Sliding Puzzle, Sudoku, Minesweeper, Hangman: the player learns one page and knows them all.

| Game | Play screen layout | Controls | Ideas for our version |
|---|---|---|---|
| Minesweeper | 8×8 raised white tiles, full width (16 dp margin), board in the middle ~45% of height. | Bottom row: mine counter pill (left), a two-part **Dig / Flag** toggle with icons (centre, selected half in colour), Hint with count badge (right). | Our Minesweeper: replace any long-press/flag text with a two-icon Dig/Flag toggle in the bottom bar; mines-left as a small pill. |
| Sudoku | 9×9 full width; three hearts at the top for mistakes; a row of four icon buttons with labels (Undo, Erase, Notes, Hint); a big **1–9 number row** across the full width at the bottom. | When a puzzle is in progress, Play shows "Continue the previous puzzle?" NEW / CONTINUE. | Number pad as one full-width row of big digits under the board; tool row above it (icon + one-word label). We resume silently instead of asking. |
| Hangman | Word slots in the middle, a full QWERTY keyboard of big plain letters below, used letters struck through, correct letters in green; one Hint button with badge under the keyboard. | — | Secret Word: big plain-letter keyboard, struck-through used letters, no key borders; picture area above. |
| Sliding Puzzle | (page as above) | — | — |
| Checkers | Board full width with a thick frame; score pill shows pieces left (YOU 12 / BOT 12). | One Undo bottom right with a count badge. | Pieces-left in the score pill gives "who is winning" without text. |

**Shared play-screen header for streak games:** back, two small stat tiles ("Current streak", "All time"), restart. We do **not** copy this: numbers the player did not ask for (UX5 rule).

**Not to copy:** a banner ad under the board in Sudoku and Nonograms; "If you don't continue, your streak will be reset!" pressure text.
