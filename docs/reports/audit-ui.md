# UI and UX audit (UX0, 1 Dec 2026)

Codex (gpt-6-luna, read-only) audited each page from screenshots of the owner's phone and from the code. Phone: CPH2767, 363 dp wide, font scale 1.15, dark theme; build of 1 Dec 2026. Pages without a screenshot (Welcome, Result, Level failed, most match games) were audited from code only. The lead has not yet checked each finding in the code; fix cards must check each one first.

**For the owner (H12):** mark each finding **fix** or **skip**, and tick the items in each "Unnecessary details" list that UX5 should remove. Findings already covered by a card: Home grouping (UX2), ad wording (UX1), computer turn and turn bar (UX3), font sizes (UX4).

| Area | Blocker | Major | Minor |
|---|---:|---:|---:|
| Welcome and Home | 0 | 3 | 7 |
| Calendar, Statistics and Settings | 0 | 2 | 9 |
| Game page, solo Play, Result and Level failed | 0 | 3 | 10 |
| Match packs and Match play | 0 | 5 | 5 |
| **Total** | **0** | **13** | **31** |

The 25 expansion games also have `docs/reports/audit-expansion.md` (37 major, 25 minor), which feeds UX6.

## Welcome and Home

### Welcome

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | major | The last onboarding page promises ads appear only between levels and never interrupt a puzzle, contrary to the owner’s request to remove those claims. | [WelcomeScreen.kt:67–70](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/welcome/WelcomeScreen.kt:67), [strings.xml:328–329](../../app/src/main/res/values/strings.xml:328) | Remove the ad page, or replace it with useful information that makes no promise about ad timing. |
| 2 | minor | The first page uses “unique solution” language and contrasts grid games with named exceptions. This is technical catalog detail that distracts from the welcome message. | [strings.xml:321–322](../../app/src/main/res/values/strings.xml:321) | Use a short player-facing description of the puzzle collection; omit the solution-uniqueness distinction and examples. |
| 3 | minor | At font scale 2.0, the fixed footer button and Skip row leave less room for the page content. The content can scroll, but there is no visible cue that more content may be below. | [WelcomeScreen.kt:82–100](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/welcome/WelcomeScreen.kt:82), [WelcomeScreen.kt:101–131](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/welcome/WelcomeScreen.kt:101), [WelcomeScreen.kt:136–175](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/welcome/WelcomeScreen.kt:136) | Check the page at 2.0 scale; shorten content or make the scrollable area more apparent if it requires scrolling. |

#### Unnecessary details on Welcome

- Grid games having a unique solution, with exceptions named -> a technical distinction that does not help a new player choose what to do -> remove.
- Ad timing assurances -> the owner asked to drop those claims -> remove the page or replace its content.

### Home

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | major | Games are grouped under “Logic”, “Sort and Move”, “Cards”, and “Board”, against the owner’s instruction to use one ungrouped list. The category headings also add scrolling overhead. | Screenshots home-01–home-09; [HomeScreen.kt:137–139](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:137), [HomeScreen.kt:175–186](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:175), [HomeViewModel.kt:31–40](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeViewModel.kt:31) | Show the games in one fixed-order grid without category headings. |
| 2 | major | The Premium offer repeats the disallowed “No ads between levels” claim. | Screenshot home-09/home-10; [strings.xml:103–104](../../app/src/main/res/values/strings.xml:103) | Replace the subtitle with benefits that do not describe ad timing. |
| 3 | minor | The daily game chips form a horizontal scroller with no visible scroll cue. On the 363 dp phone, the third chip is cut off at the right edge, so it can look broken or incomplete. | Screenshot home-01; [HomeScreen.kt:117–127](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:117) | Wrap chips onto another line or add a clear indication that the row scrolls. |
| 4 | minor | The daily chips and the prominent “Play daily …” button offer overlapping ways to start a daily puzzle; the button always chooses the first unfinished game, while the chips let players choose. Their relationship is unclear. | Screenshot home-01; [HomeScreen.kt:121–135](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:121) | Make one path primary: for example, select a game first, then show a matching play button, or use only the chips. |
| 5 | minor | “0 days” is prominent even when there is no streak to preserve, but it does not help the player start a puzzle. | Screenshot home-01; [HomeScreen.kt:114](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:114), [strings.xml:106](../../app/src/main/res/values/strings.xml:106) | Hide the streak chip at zero, or move streak status to a less prominent place. |
| 6 | minor | “Easy guided intro” is repeated on game cards and uses the internal-sounding phrase “guided intro.” At the shown width it wraps across multiple lines; long game names such as “Number Merge” also wrap, making card text uneven. | Screenshots home-01–home-05; [HomeScreen.kt:189–197](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:189), [strings.xml:145–146](../../app/src/main/res/values/strings.xml:145) | Use shorter, player-facing progress wording and check card layout at narrow widths and larger font scales. |
| 7 | minor | At font scale 2.0, the two-column cards and daily card will grow substantially, increasing the amount of scrolling before players reach later games and the Premium offer. The layout is scrollable, so clipping is not established by code alone. | [HomeScreen.kt:101–102](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:101), [HomeScreen.kt:186–200](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt:186) | Review at 2.0 scale; consider a layout that gives game names more width or reduces repeated supporting text. |

#### Unnecessary details on Home

- “0 days” streak -> does not help start a puzzle and draws attention when no streak exists -> hide at zero or move.
- Repeated “guided intro” status on each introductory game -> repeated internal-sounding detail competes with the game names -> simplify or hide.
- Category headings -> add navigation overhead and group games by type against the owner’s direction -> remove.
- “No ads between levels” -> makes an ad-timing claim the owner asked to remove -> remove.

#### Cross-page patterns

- The shared type scale uses relatively close sizes for body and label roles; review hierarchy at 2.0 scale as well as the owner’s 1.15 scale. [Type.kt:35–50](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/theme/Type.kt:35)
- Both pages use theme tokens for content colors, and their main content areas can scroll. The supplied screenshots show Home in dark theme only; light-theme appearance cannot be confirmed from these screenshots.
- The evidence here covers Welcome and Home only, as scoped; it does not establish findings for the other app pages.

## Calendar, Statistics and Settings

### Calendar

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | major | When no repair is available, the page still spends a full line saying so before the calendar. It adds no action or useful next step and pushes the calendar down. | Screenshot calendar-01; `CalendarScreen.kt:211–216` | Hide the unavailable message; show repair information and its action only when repair is available. |
| 2 | minor | The day marks have no visible legend, so a player may not know what ✓ or × means. The screen-reader description supplies status, but the visual grid does not explain it. | `CalendarScreen.kt:351–357, 372–378` | Add a compact legend, or use clearer visual states that explain themselves. |
| 3 | minor | On today’s date, the completed count repeats what the rows already say (“Ready to play” or “Solved”). | Screenshot calendar-01; `CalendarScreen.kt:271–280, 282–291` | Consider replacing the count and row statuses with one concise progress summary. |
| 4 | minor | “Weekly freeze” is unexplained terminology, and the string uses singular “freeze” even when the count may be greater than one. | Screenshot calendar-01; `strings.xml:151` | Use a familiar label and a plural resource, or explain what a freeze does. |

#### Unnecessary details on Calendar

- “No streak repair is available” → gives no actionable information and pushes the calendar down → remove when repair is unavailable.
- The selected-day completion count on today → repeats the per-game status rows → hide or combine with the daily list.

### Statistics

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | major | “Not available” is rendered as a 40sp display number. In the screenshot it wraps into three oversized lines, making the tiles and game cards disproportionately tall. At font scale 2.0, it will take still more space even though the grid switches to one column. | Screenshot statistics-01–03; `StatisticsScreen.kt:106–115`; `StatTile.kt:16–20`; `Type.kt:27–33` | Hide time tiles until a time exists, or render an unavailable value in a compact text style with a short placeholder. |
| 2 | minor | At the phone width, four metrics create a tall stack of large outlined tiles for each game. Scrolling through many games becomes slow, especially at larger font scales. | Screenshot statistics-01–03; `StatisticsScreen.kt:98–124`; `StatTile.kt:16–20` | Use a denser layout for available values and avoid creating tiles for unavailable metrics. Preserve readable labels at font scale 2.0. |
| 3 | minor | “Average best” is terse and may be unclear without context. | Screenshot statistics-01; `strings.xml:418` | Use a more descriptive label, such as “Average best time.” |

#### Unnecessary details on Statistics

- “Not available” best and average times → they report missing data rather than a player result → hide those tiles until there is a time to show.

### Settings

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | minor | Colourway choices are unlabeled circles. Only the selected option’s name is shown, so players cannot see the names of the other choices without tapping them. | Screenshot settings-01; `SettingsScreen.kt:257–267, 327–334` | Add visible names or provide a labeled chooser; retain the selected-state indicator and accessible labels. |
| 2 | minor | The colour-blind aids subtitle refers to “Crowns regions,” while the game’s display name is “Pet Crowns.” That makes the setting less consistent with the game names players see elsewhere. | Screenshot settings-01; `SettingsScreen.kt:272`; `strings.xml:433` | Use the full display name in the subtitle. |
| 3 | minor | At font scale 2.0, the theme control becomes one option per row and the settings subtitles wrap into tall rows. This is supported by the responsive control and row code, but makes appearance settings require substantial scrolling. | `SegmentedControl.kt:41–71`; `SettingsScreen.kt:246–269`; `ListRow.kt:51–59` | Check the large-text layout and consider a more compact theme selector while keeping each option’s tap target at least 48 dp. |
| 4 | minor | The screen can show a billing notice and an action/reminder message together below the settings sections, adding status text far from the related control. | `SettingsScreen.kt:320–321` | Show feedback next to the related action or in a transient message, and avoid displaying unrelated notices together. |

#### Unnecessary details on Settings

- No clear player-irrelevant setting or number stands out in the supplied screenshot. The reminder, purchase, privacy, and licence entries each have a discernible purpose.

#### Cross-page patterns

- All three pages use the shared typography, semantic theme colors, and scrollable content. The code adapts some layouts to font scale, but the statistics display value does not adapt its style for long unavailable text.
- At the owner’s 363 dp width, the screenshots show large text and substantial vertical scrolling. Font-scale-2 behavior is inferred from the Compose sizing and wrapping code; no font-scale-2 screenshot was supplied.
- The reviewed screens contain no claim that ads appear only after a level.

## Game page, solo Play, Result and Level failed

### Game

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | minor | The game name appears twice: once in the top bar and again as the large page heading. This takes space away from the pack list, especially on a small phone. | Minesweeper and Solitaire pack screenshots; [GameScreen.kt:138](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt:138) | Keep one game name as the page heading and use the other space for the pack list. |
| 2 | minor | Pack rows show both a progress subtitle (“Next: level 1”) and a board-size count. The count is terse and less useful than a clear difficulty or board dimension. | [GameScreen.kt:209](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt:209), [GameScreen.kt:212](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt:212); Minesweeper and Solitaire pack screenshots | Hide the count, or show dimensions only if board size is a useful choice for players. |
| 3 | minor | At font scale 2.0 the page can grow substantially. The page scrolls, but the most relevant pack choices may start below the fold. | [GameScreen.kt:133](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt:133), [GameScreen.kt:205](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt:205); [ListRow.kt:51](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/components/ListRow.kt:51) | Recheck the first pack’s visibility at font scale 2.0; trim repeated heading or subtitle content if it pushes choices down. |

#### Unnecessary details on Game

- “64 cells,” “144 cells,” “256 cells” → raw counts do not explain what the player will experience → hide, or replace with board dimensions if those help with pack selection.
- “Next: level 1” → shows progression but repeats similar information across every pack row → consider showing it only for the selected or in-progress pack.

### Play

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | major | Minesweeper cells have 36 dp hit areas, below the 48 dp target. At font scale 2.0, the 14 sp clue style also grows to 28 sp inside those fixed-size cells, leaving little room for the glyph. | [MinesweeperBoard.kt:85](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:85), [MinesweeperBoard.kt:132](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:132); [Type.kt:14](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/theme/Type.kt:14) | Increase cell hit targets or add larger accessible interaction targets; size clue text to fit and check it at font scale 2.0. |
| 2 | major | Larger Minesweeper boards can exceed the phone width and height. They scroll in both directions, with no visible scroll cue, so players may miss off-screen cells. | [MinesweeperBoard.kt:47](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:47), [MinesweeperBoard.kt:48](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:48), [MinesweeperBoard.kt:132](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:132) | Fit the board to the available area where possible, or provide an obvious pan/scroll cue and keep the current cell location clear. |
| 3 | major | Minesweeper’s main gestures are undisclosed: tap reveals, long-press flags. The rules are behind the info button, adding a discovery step before basic play. | [MinesweeperBoard.kt:95](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:95), [MinesweeperBoard.kt:105](../../app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/MinesweeperBoard.kt:105); [PlayScreenLayout.kt:371](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt:371) | Show a brief gesture instruction near the board, or provide an explicit reveal/flag control. |
| 4 | minor | Crowns region identity relies on color unless the optional region aids are enabled. That can make regions harder to distinguish for some players, especially across themes. | [CrownsBoard.kt:73](../../app/src/main/kotlin/com/datathecodie/witgrid/games/crowns/CrownsBoard.kt:73), [CrownsBoard.kt:76](../../app/src/main/kotlin/com/datathecodie/witgrid/games/crowns/CrownsBoard.kt:76); Crowns play screenshot | Make region patterns or labels available by default, or ensure the default display distinguishes regions without color alone. |
| 5 | minor | Crowns and Klondike provide no on-board cue for their basic input gestures. The rules are available, but players must open them to learn the controls. | [CrownsBoard.kt:112](../../app/src/main/kotlin/com/datathecodie/witgrid/games/crowns/CrownsBoard.kt:112), [CrownsBoard.kt:118](../../app/src/main/kotlin/com/datathecodie/witgrid/games/crowns/CrownsBoard.kt:118); [KlondikeBoard.kt:95](../../app/src/main/kotlin/com/datathecodie/witgrid/games/klondike/KlondikeBoard.kt:95), [KlondikeBoard.kt:127](../../app/src/main/kotlin/com/datathecodie/witgrid/games/klondike/KlondikeBoard.kt:127) | Add short contextual instructions on first play; keep them dismissible or omit them after the player has learned the gestures. |
| 6 | minor | The Crowns screenshot leaves a noticeable gap between the header and board. The layout centers the board within the remaining area, which can make the board feel detached from the game status on this portrait screen. | Crowns play screenshot; [PlayScreenLayout.kt:181](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt:181), [PlayScreenLayout.kt:184](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt:184) | Reduce vertical centering on portrait layouts or anchor the board closer to the header while preserving space for controls. |

#### Unnecessary details on Play

- Klondike “0 of 52” foundation-card count → the card piles already show progress, and the count adds a technical status line → hide it or move progress to an optional stats view. Evidence: [PlayPuzzleStatus.kt:38](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayPuzzleStatus.kt:38).

### Result

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | minor | A new personal best is shown both in the “Best” stat and in a separate “Personal best” banner. This repeats the same result. | [ResultScreen.kt:125](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/ResultScreen.kt:125), [ResultScreen.kt:131](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/ResultScreen.kt:131) | Keep the banner and suppress or relabel the duplicate best-time stat when the current result sets the record. |
| 2 | minor | The result title uses `displaySmall` (30 sp) while the failed screen uses `headlineLarge` (32 sp). Similar completion states therefore have slightly different title scales. | [ResultScreen.kt:120](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/ResultScreen.kt:120); [LevelFailedScreen.kt:56](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/failed/LevelFailedScreen.kt:56); [Type.kt:20](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/theme/Type.kt:20) | Use one finish-screen title role for solved and failed states, then check the layout at font scale 2.0. |
| 3 | minor | The result frame scrolls, which protects content at larger font scales, but its “Next level” and “Back to packs” actions can move below the fold. | [ResultScreen.kt:136](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/ResultScreen.kt:136), [ResultScreen.kt:188](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/ResultScreen.kt:188) | Check at font scale 2.0 that the primary next action remains easy to find; reduce repeated stats or spacing if needed. |

#### Unnecessary details on Result

- “Best” stat when the “Personal best” banner is also shown → repeats the record result → hide the stat in that case.
- “Hints used” → may help evaluate a solve, but is secondary to the result and next action → consider moving it to optional stats. Evidence: [ResultScreen.kt:156](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/ResultScreen.kt:156).

### Level failed

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | minor | The failure title, game/level label, explanation, and two actions create a long vertical stack. At font scale 2.0 the frame scrolls, so the continue and restart actions may require scrolling to reach. | [LevelFailedScreen.kt:53](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/failed/LevelFailedScreen.kt:53), [LevelFailedScreen.kt:62](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/failed/LevelFailedScreen.kt:62), [LevelFailedScreen.kt:63](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/failed/LevelFailedScreen.kt:63) | Check the failed screen at font scale 2.0 and keep the primary continue action visible or clearly discoverable without excess scrolling. |

#### Unnecessary details on Level failed

- None found in the supplied failed-screen code. The level label and explanation provide context for the available actions.

#### Cross-page patterns

- The screenshots show dark theme only; code uses semantic `WitgridTheme` colors, but light-theme contrast could not be verified from these images.
- Font scale 2.0 and 320 dp layout behavior are inferred from the Compose constraints; no screenshots at those settings were supplied.
- The files named `minesweeper-play` and `klondike-play` show the same pack-list screens as their corresponding `*-packs` images. Their actual play boards are therefore assessed from code only.
- Review touch targets on the game boards as carefully as text sizes. Minesweeper’s fixed 36 dp cell size is the clearest mismatch.
- The supplied pages contain no “ads only after a level” claim; keep ad wording focused on the explicit rewarded continue action.

## Match packs and Match play

### Match packs page — all 14 games

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | minor | Every pack repeats “Next: level 1” on a new game, making the same status prominent four times. The pack names and tap affordance already make the choices clear. | Screenshot `dotsboxes-packs`; [MatchPacksScreen.kt:69–75](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/MatchPacksScreen.kt:69) | Keep the level number when it shows progress, but shorten the repeated prefix or hide the subtitle when all packs are at level 1. |
| 2 | minor | At the supplied 363 dp width and 1.15 font scale, the pack rows and ad button fit, but the content ends well above the bottom of the screen. The unused space is noticeable. | Screenshot `dotsboxes-packs`; [MatchPacksScreen.kt:61–64](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/MatchPacksScreen.kt:61) | Consider distributing the rows within the available height on tall screens, while retaining scrolling for large font scales. |

#### Unnecessary details on Match packs

- “Next:” on each pack row → repeats the action’s meaning → remove the prefix; retain the level number when it communicates saved progress.

### Match play screen — all 14 games

Applies to Tic-Tac-Toe, Four in a Row, Mancala, Reversi, Dots and Boxes, Sea Battle, Checkers, Chain Burst, Hearts, Spades, Crazy Eights, Dominoes, Ludo, and Chess. The shared screen and toolbar findings apply across these games; Dots and Boxes and Hearts have additional board-specific findings below.

| # | Severity | Finding | Evidence (screenshot or file:line) | Suggested fix |
|---|---|---|---|---|
| 1 | major | The UI doesn’t consistently say whose turn it is. It displays “Computer turn” only while the computer moves; on the player’s turn there is no corresponding status. It also doesn’t identify the sides or show their scores in this shared turn area. | [MatchPlayScreen.kt:197–204](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/MatchPlayScreen.kt:197); [strings_match.xml:10](../../app/src/main/res/values/strings_match.xml:10) | Show a persistent turn indicator for both sides, with clear player/computer labels and scores where applicable. |
| 2 | major | Computer actions run as soon as a state revision arrives. There is no pause between a player’s move and the computer’s move, matching the owner’s report that moves can look like a flicker or glitch. | [MatchPlayScreen.kt:110–112](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/MatchPlayScreen.kt:110); [MatchController.kt:61–68](../../app/src/main/kotlin/com/datathecodie/witgrid/play/MatchController.kt:61) | Add a brief, consistent thinking pause and make the resulting move visibly identifiable. |
| 3 | minor | Undo and Redo remain in the toolbar but are always disabled for matches. The screenshot shows them greyed out, which adds clutter and suggests unavailable actions the player might expect to use. | [MatchPlayScreen.kt:176–180](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/MatchPlayScreen.kt:176); [PlayScreenLayout.kt:280–308](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt:280) | Hide Undo and Redo in match mode. |
| 4 | minor | The supplied screen shows a large two-line intro instruction above a comparatively small board. The instruction is useful on the first level, but its prominence and spacing compete with the main play area. | Screenshot `dotsboxes-play-01`; [PlayScreenLayout.kt:178–189](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt:178) | Shorten or visually de-emphasize the one-time instruction, and give the board more of the available height where possible. |
| 5 | minor | The toolbar switches to a two-row layout above font scale 1.1, but then overrides label sizes to 12 sp and 10 sp. At font scale 2.0 those labels still scale, yet the custom sizes make hierarchy inconsistent with the shared type scale. | [PlayScreenLayout.kt:271–294](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt:271); [Type.kt:35–50](../../app/src/main/kotlin/com/datathecodie/witgrid/ui/theme/Type.kt:35) | Use named typography roles and verify toolbar wrapping at font scale 2.0. |
| 6 | major | Dots and Boxes doesn’t visually distinguish the players’ lines: every drawn edge uses the same ink color. Owned boxes use two colors, but there is no legend to tell players which side each color represents. | Screenshot `dotsboxes-play-01`; [DotsBoxesBoard.kt:100–107](../../app/src/main/kotlin/com/datathecodie/witgrid/games/dotsboxes/DotsBoxesBoard.kt:100); [DotsBoxesBoard.kt:172–175](../../app/src/main/kotlin/com/datathecodie/witgrid/games/dotsboxes/DotsBoxesBoard.kt:172) | Distinguish each side’s marks with clear, accessible styling and add a compact legend naming the player and computer. |
| 7 | major | Hearts’ playable cards are only 38 dp wide, below the 48 dp minimum tap target. The hand scrolls horizontally, but the fixed card dimensions don’t grow with font scale. | [HeartsBoard.kt:131–145](../../app/src/main/kotlin/com/datathecodie/witgrid/games/hearts/HeartsBoard.kt:131); [HeartsBoard.kt:181–191](../../app/src/main/kotlin/com/datathecodie/witgrid/games/hearts/HeartsBoard.kt:181) | Provide at least a 48 dp wide hit area per card while preserving a compact card display; check the scrolling hand at font scale 2.0. |
| 8 | major | Hearts draws each score label and value into a fixed 42 dp canvas using a hardcoded 12 dp text size. Labels such as “Player 2” plus a score can exceed that width and may clip; the drawn text also won’t follow font scaling. | [HeartsBoard.kt:210–230](../../app/src/main/kotlin/com/datathecodie/witgrid/games/hearts/HeartsBoard.kt:210) | Use scalable text in a flexible layout, with enough width for each player label and score. |

#### Unnecessary details on Match play

- Disabled Undo and Redo controls → they cannot be used in match games and take up toolbar space → remove them from the match toolbar.

#### Cross-page patterns

- The pack page uses the same four difficulty packs for every match module; it does not group games by type. The “Watch an ad to…” button matches the owner’s stated wording preference.
- Match play shares its header and toolbar across all 14 games, so fixes to turn status, computer pacing, and disabled controls should be consistent across the set.
- The supplied screenshots cover dark theme at font scale 1.15. Light theme and font scale 2.0 findings above are based on fixed dimensions and typography in code, not screenshots.

## Screenshots

- [calendar-01](audit-ui/calendar-01.png)
- [calendar-02](audit-ui/calendar-02.png)
- [calendar-03](audit-ui/calendar-03.png)
- [crowns-packs](audit-ui/crowns-packs.png)
- [crowns-play](audit-ui/crowns-play.png)
- [dotsboxes-packs](audit-ui/dotsboxes-packs.png)
- [dotsboxes-play-01](audit-ui/dotsboxes-play-01.png)
- [home-01](audit-ui/home-01.png)
- [home-02](audit-ui/home-02.png)
- [home-03](audit-ui/home-03.png)
- [home-04](audit-ui/home-04.png)
- [home-05](audit-ui/home-05.png)
- [home-06](audit-ui/home-06.png)
- [home-07](audit-ui/home-07.png)
- [home-08](audit-ui/home-08.png)
- [home-09](audit-ui/home-09.png)
- [home-10](audit-ui/home-10.png)
- [klondike-packs](audit-ui/klondike-packs.png)
- [klondike-play](audit-ui/klondike-play.png)
- [minesweeper-packs](audit-ui/minesweeper-packs.png)
- [minesweeper-play](audit-ui/minesweeper-play.png)
- [settings-01](audit-ui/settings-01.png)
- [settings-02](audit-ui/settings-02.png)
- [settings-03](audit-ui/settings-03.png)
- [statistics-01](audit-ui/statistics-01.png)
- [statistics-02](audit-ui/statistics-02.png)
- [statistics-03](audit-ui/statistics-03.png)
