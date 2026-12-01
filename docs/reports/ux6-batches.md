# UX6 batches (prepared 1 Dec 2026)

Codex (read-only) split the findings of [audit-ui.md](audit-ui.md) and [audit-expansion.md](audit-expansion.md) that no other card covers into ten batches. No two batches change the same file. Findings marked **Decision? yes** need the owner's choice in H12 before the batch fixes them; the batch skips them until then. Each batch checks every finding in the code before it changes anything.

Order: UX6D and UX6I start after UX4 (they share PlayScreenLayout.kt and the Hearts board with the font work); UX6G starts after UX3B (Dots and Boxes).

## Covered elsewhere

| Source | Finding (short) | Card |
|---|---|---|
| audit-ui Welcome #1 | Ad timing claims on onboarding | UX1 |
| audit-ui Welcome #2 | Unique-solution wording and named exceptions | UX5 |
| audit-ui Home #1 | Games grouped by category | UX2 |
| audit-ui Home #2 | Premium offer says “No ads between levels” | UX1 |
| audit-ui Home #5 | Zero-day streak chip | UX5 |
| audit-ui Home #6 | Repeated “Easy guided intro” on game cards | UX5 |
| audit-ui Calendar #1 | Message when no streak repair is available | UX5 |
| audit-ui Calendar #3 | Selected-day completion count | UX5 |
| audit-ui Statistics #1 | “Not available” time tiles | UX5 |
| audit-ui Game #2 | Pack cell counts and repeated next-level detail | UX5 |
| audit-ui Play (Unnecessary details) | Solitaire and other games’ “N of M cells” status | UX5 |
| audit-ui Result #1 | Duplicate best-time stat and personal-best banner | UX5 |
| audit-ui Result (Unnecessary details) | “Hints used” stat | UX5 |
| audit-ui Match packs #1 | Repeated “Next: level 1” | UX5 |
| ux5-removal-list #1–13 | All listed items, pending the owner’s Remove/Keep choices | UX5 |
| audit-ui Match play #1 | No persistent indicator of whose turn it is | UX3 |
| audit-ui Match play #2 | No pause before computer actions | UX3 |
| audit-ui Match play #3 | Disabled Undo/Redo in match mode | UX3 |
| audit-ui Match play #5 | Hand-set toolbar font sizes and typography roles | UX4 |
| audit-ui Match play #6 | Dots and Boxes line ownership and legend | UX3B |
| audit-ui Match play #7 | Hand-card font scaling only; the undersized tap target remains in UX6I | UX4 |
| audit-ui Match play #8 | Score-chip text clipping and scaling | UX4 |
| audit-expansion Number Merge #1 | Tile digit clipping at larger font scales; color alias remains in UX6E | UX4 |
| audit-expansion Mancala #1 | Seed-count text clipping at larger font scales | UX4 |
| audit-expansion Chain Burst #3 | Small count text; non-color ownership marking is in UX6G | UX4 |
| audit-expansion Chess #2 | Coordinate text clipping and scaling | UX4 |
| audit-expansion Shikaku #3 | Clue-chip text clipping at larger font scales | UX4 |
| audit-expansion Hearts #4 | Score-chip text clipping and scaling | UX4 |
| audit-expansion Spades #3 | Font-scale clipping; narrow-width score layout remains in UX6I | UX4 |
| audit-expansion Crazy Eights #4 | Card-face text clipping; suit-button target remains in UX6J | UX4 |

## Stale findings

| Source | Finding (short) | Why stale (file:line) |
|---|---|---|
| — | None found among findings not covered elsewhere | — |

## Batches

### UX6A - Welcome and Home

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/welcome/WelcomeScreen.kt`; `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-ui Welcome #3 | minor | At font scale 2.0, the fixed footer and Skip row make additional onboarding content hard to discover. | `WelcomeScreen.kt:82–175` | Make the scrollable content’s continuation visible or reduce its layout pressure. | No |
| 2 | audit-ui Home #3 | minor | Daily-game chips can be cut off with no visible indication that the row scrolls. | `HomeScreen.kt:117–127` | Wrap the chips or add a clear scroll cue. | No |
| 3 | audit-ui Home #4 | minor | Daily chips and the primary daily button offer unclear, overlapping ways to start. | `HomeScreen.kt:121–135` | Make one daily-start path primary and ensure its action matches the player’s selection. | Yes |
| 4 | audit-ui Home #7 | minor | At large font scales, the two-column cards and daily card add substantial scrolling before later games. | `HomeScreen.kt:101–102, 186–200` | Rework card width or supporting content to reduce unnecessary vertical growth. | No |

### UX6B - Calendar, Statistics, and Settings

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/calendar/CalendarScreen.kt`; `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/stats/**`; `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/settings/SettingsScreen.kt`; `app/src/main/res/values/strings.xml`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-ui Calendar #2 | minor | The calendar’s check and cross day marks have no visible legend. | `CalendarScreen.kt:351–357, 372–378` | Add a compact legend or make each day state self-explanatory. | Yes |
| 2 | audit-ui Calendar #4 | minor | “Weekly freeze” is unexplained and its wording may not match plural counts. | `strings.xml:151` | Use a familiar label and a correctly pluralized resource, or explain the term. | Yes |
| 3 | audit-ui Statistics #2 | minor | Four large metric tiles per game make the statistics page slow to scan. | `StatisticsScreen.kt:98–124`; `StatTile.kt:16–20` | Use a denser arrangement for available metrics while keeping labels readable. | No |
| 4 | audit-ui Statistics #3 | minor | “Average best” is unclear without context. | `strings.xml:418` | Rename it to a descriptive label such as “Average best time.” | Yes |
| 5 | audit-ui Settings #1 | minor | Colourway choices are unlabeled circles except for the selected choice. | `SettingsScreen.kt:257–267, 327–334` | Show names or use a labeled chooser, retaining selection and accessibility labels. | Yes |
| 6 | audit-ui Settings #2 | minor | The colour-blind-aids subtitle uses “Crowns” instead of the displayed game name. | `SettingsScreen.kt:272`; `strings.xml:433` | Use “Pet Crowns” in the subtitle. | No |
| 7 | audit-ui Settings #3 | minor | At font scale 2.0, the theme selector becomes tall and settings subtitles add substantial scrolling. | `SettingsScreen.kt:246–269`; `SegmentedControl.kt:41–71`; `ListRow.kt:51–59` | Make the theme control more compact while preserving 48 dp targets. | Yes |
| 8 | audit-ui Settings #4 | minor | Billing and action/reminder messages can appear together far from their controls. | `SettingsScreen.kt:320–321` | Keep feedback near its action or show it transiently. | Yes |

### UX6C - Game page, Result, and Level failed

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt`; `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/result/**`; `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/failed/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-ui Game #1 | minor | The game name appears in both the top bar and the large page heading. | `GameScreen.kt:138` | Keep one prominent game name and reclaim space for pack choices. | No |
| 2 | audit-ui Game #3 | minor | At font scale 2.0, pack choices may start below the fold. | `GameScreen.kt:133, 205`; `ListRow.kt:51` | Reduce repeated heading or subtitle content so pack choices remain easy to reach. | No |
| 3 | audit-ui Result #3 | minor | Result actions can move below the fold in the scrollable frame. | `ResultScreen.kt:136, 188` | Keep the primary next action easy to find at large font scales. | No |
| 4 | audit-ui Level failed #1 | minor | The failed screen’s long stack can push Continue and Restart below the fold. | `LevelFailedScreen.kt:53, 62–63` | Keep the primary Continue action visible or clearly discoverable. | No |

### UX6D - Board sizing and navigation

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt`; `app/src/main/kotlin/com/datathecodie/witgrid/games/reversi/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/seabattle/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/shikaku/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/sliding/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-ui Play #6 | minor | The Crowns board is vertically detached from its header on portrait screens. | `PlayScreenLayout.kt:181–187` | Anchor the board closer to the header while preserving room for controls. | No |
| 2 | audit-expansion Sliding Puzzle #1 | minor | Expert tiles are about 44 dp on a 320 dp phone, below the target size. | `SlidingBoardLayout.kt:9–14` | Keep tiles at least 48 dp and scroll when the board cannot fit. | No |
| 3 | audit-expansion Reversi #1 | major | Dark-theme black and white discs use theme colors that reverse the rules’ intended appearance. | `ReversiBoard.kt:114–127, 226–227` | Use fixed dark and light disc fills in every theme. | No |
| 4 | audit-expansion Reversi #2 | minor | The player cannot see the disc counts that determine the winner. | `ReversiBoard.kt:114–130` | Show You and Computer disc counts above the board. | No |
| 5 | audit-expansion Reversi #3 | minor | Reversi cells are under 48 dp on narrow phones and have no Enlarge control. | `PlayScreenLayout.kt:405–418`; `ReversiBoard.kt:114` | Connect the board to the viewport mode or provide an equivalent enlargement path. | Yes |
| 6 | audit-expansion Sea Battle #1 | major | After fleet placement, the target grid can be below the fold and fleet-grid drags do not scroll the page. | `SeaBattleBoard.kt:65–91, 123–136`; `PlayScreenLayout.kt:412–418` | Preserve vertical scrolling from the fleet grid and keep the target grid reachable. | No |
| 7 | audit-expansion Sea Battle #2 | major | TalkBack exposes Clear and Undo actions that Sea Battle does not implement. | `SeaBattleBoard.kt:106–136` | Omit unsupported accessibility actions and remove buttons that do nothing. | No |
| 8 | audit-expansion Sea Battle #3 | minor | Target cells are below 48 dp and the game has no Enlarge control. | `PlayScreenLayout.kt:405–418` | Enable enlargement so target cells can reach a usable size. | Yes |
| 9 | audit-expansion Shikaku #1 | major | Filled Shikaku cells display rectangle IDs as if they were clues. | `ShikakuBoard.kt:76–80` | Draw only the puzzle’s actual clue values. | No |
| 10 | audit-expansion Shikaku #2 | major | Hard and Expert cells are too small to tap reliably, and the game has no Enlarge control. | `PlayScreenLayout.kt:405–418`; `ShikakuBoard.kt:66–80` | Add enlargement while preserving rectangle drag painting and panning. | Yes |

### UX6E - Solo games: symbols, hints, and rules

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/nutsbolts/**`; `app/src/main/res/values/strings_nutsbolts.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/mazepaint/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/numbermerge/**`; `app/src/main/res/values/strings_numbermerge.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/memory/**`; `engine/src/main/kotlin/com/datathecodie/witgrid/engine/memory/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/spider/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-expansion Nuts & Bolts #1 | major | Expert nuts rely on color alone; the TalkBack label’s color number is not drawn on the nut. | `NutsBoltsBoard.kt:301–316`; `strings_nutsbolts.xml:4` | Draw a readable region mark on each nut and announce that mark. | No |
| 2 | audit-expansion Nuts & Bolts #2 | minor | Rules imply every bolt is full, despite deals starting with empty bolts. | `strings_nutsbolts.xml:5` | Clarify bolt capacity and the number of initially empty bolts. | Yes |
| 3 | audit-expansion Maze Paint #1 | major | Painted and unpainted floor have weak contrast and no second distinguishing mark. | `MazePaintBoard.kt:150–154` | Use a stronger fill and add a non-color mark for painted cells. | No |
| 4 | audit-expansion Number Merge #1 | major | Different tile values can share a color, making a clipped or hard-to-read value ambiguous. | `NumberMergeBoard.kt:121–126, 149–157` | Give values that currently share colors a distinct visual cue. | No |
| 5 | audit-expansion Number Merge #2 | minor | Hard and Expert rules omit that their boards are 4 by 4. | `strings_numbermerge.xml:5` | State the board size for Hard and Expert. | Yes |
| 6 | audit-expansion Memory Pairs #1 | major | Hint can select a card that is already face up when two unmatched cards are visible. | `MemorySolver.kt:10–19` | Return the first face-down unmatched card in that state. | No |
| 7 | audit-expansion Memory Pairs #2 | major | The board does not show the remaining turns before a level fails. | `MemoryBoard.kt:49–70` | Show `flipLimit + extraFlips - flipCount` when a flip limit exists. | No |
| 8 | audit-expansion Memory Pairs #3 | major | Reused shapes are distinguished by tiny pips that are not countable at phone size. | `MemoryBoard.kt:122–165` | Use a readable mark that distinguishes symbols even when shape and palette color repeat. | No |
| 9 | audit-expansion Spider Solitaire #1 | major | TalkBack can select only the longest legal run in a column. | `SpiderBoard.kt:261–268` | Add a custom accessibility action for each movable suffix. | No |

### UX6F - Solo games: board cues and play status

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/crowns/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/klondike/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/minesweeper/**`; `app/src/main/res/values/strings_minesweeper.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/blockescape/**`; `app/src/main/res/values/strings_hints.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/yatzy/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-ui Play #4 | minor | Crowns region identity relies on color unless optional aids are enabled. | `CrownsBoard.kt:73–76` | Make region identity distinguishable without relying on color alone. | No |
| 2 | audit-ui Play #5 | minor | Crowns and Klondike have no on-board cue for their basic input gestures. | `CrownsBoard.kt:112–118`; `KlondikeBoard.kt:95, 127` | Show short contextual gesture instructions on first play. | Yes |
| 3 | audit-ui Play #1; audit-expansion Minesweeper #2 | major (audit-ui); minor (expansion) | Minesweeper cells have undersized tap areas; a miss can reveal a mine. | `MinesweeperBoard.kt:85–110, 132–133` | Provide at least 48 dp hit targets while keeping clues usable. | No |
| 4 | audit-expansion Minesweeper #1 | major | An opened blank cell looks almost the same as a covered cell. | `MinesweeperBoard.kt:79–84, 114–123` | Increase contrast between covered and revealed cells. | No |
| 5 | audit-expansion Minesweeper #3 | minor | The remaining-mine count scrolls away with the board. | `MinesweeperBoard.kt:47–53` | Pin the count above the scrolling grid. | No |
| 6 | audit-ui Play #3 | major | Tap-to-reveal and long-press-to-flag are not introduced near the Minesweeper board. | `MinesweeperBoard.kt:95–110` | Show a brief gesture cue or offer explicit reveal and flag controls. | Yes |
| 7 | audit-expansion Block Escape #1 | major | Hint wording says to slide the marked key even when the suggested move targets a different block. | `strings_hints.xml:16` | Change the hint wording to identify the highlighted block. | Yes |
| 8 | audit-expansion Yatzy #1 | minor | After Continue, the roll status can say “Roll 3 of 4” for a turn with fewer rolls used. | `YatzyBoard.kt:108–115` | Use an extra-roll message after Continue and normal roll numbering otherwise. | Yes |
| 9 | audit-expansion Yatzy #2 | minor | Dice hit targets are about 45 dp on a 320 dp phone. | `YatzyBoard.kt:167–174` | Preserve a 48 dp minimum while keeping each die square. | No |

### UX6G - Board games: marks and ownership

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/fourinrow/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/mancala/**`; `app/src/main/res/values/strings_mancala.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/dotsboxes/DotsBoxesBoardInput.kt`; `app/src/main/kotlin/com/datathecodie/witgrid/games/chainburst/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-expansion Four in a Row #1 | major | Player and computer discs are identical circles distinguished only by color. | `FourInRowBoard.kt:68–80` | Use distinct marks or shapes and add a You/Computer legend. | No |
| 2 | audit-expansion Four in a Row #2 | major | TalkBack does not describe the discs in a column or say when the column is full. | `FourInRowBoard.kt:86–101` | Describe the column’s contents and full state. | No |
| 3 | audit-expansion Four in a Row #3 | minor | Empty board holes are nearly invisible in the dark theme. | `FourInRowBoard.kt:73–79` | Draw a clear, full-strength outline for each empty hole. | No |
| 4 | audit-expansion Mancala #2 | minor | North and South store labels do not tell players which store is theirs. | `MancalaBoard.kt:60–67`; `strings.xml:534–537` | Label the stores You and Computer in speech and on screen. | No |
| 5 | audit-expansion Dots and Boxes #2 | minor | Taps can snap to a neighboring line, and the resulting move cannot be undone. | `DotsBoxesBoardInput.kt:12–46` | Accept a tap only when one line is a clear nearest choice. | No |
| 6 | audit-expansion Chain Burst #1 | major | Human and computer orbs use the same circles and rely on hue alone for ownership. | `ChainBurstBoard.kt:63–75, 90–117` | Add a non-color ownership mark and improve dark-theme color contrast. | No |
| 7 | audit-expansion Chain Burst #2 | minor | A winning cascade can leave a cell displaying more orbs than its critical mass. | `ChainBurstBoard.kt:104–117`; `ChainBurstRules.kt:55` | Resolve the full cascade and draw no more than the cell’s valid orb count. | No |

### UX6H - Board games: turns and state

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/checkers/**`; `app/src/main/res/values/strings_checkers.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/chess/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/ludo/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-expansion Checkers #1 | major | Dark-theme pieces are difficult to distinguish, and the king mark is shared by both sides. | `CheckersBoard.kt:142–170` | Distinguish the two sides and use a king mark that identifies only kings. | No |
| 2 | audit-expansion Checkers #2 | minor | The coach says a jump is available when a capture is compulsory. | `strings_checkers.xml:10`; `CheckersBoard.kt:36–38` | State that the player must capture when a capture is available. | Yes |
| 3 | audit-expansion Chess #1 | major | Dark-theme piece fills conflict with the coach’s instruction to tap a white piece. | `ChessBoard.kt:74–78`; `TacticsPieceDrawing.kt:71` | Use distinct light and dark fills that remain clear against both square colors. | No |
| 4 | audit-expansion Chess #3 | minor | The board does not mark or announce when the king is in check. | `ChessBoard.kt:70–105, 126–133` | Mark the checked king and include “in check” in its accessibility label. | No |
| 5 | audit-expansion Ludo #1 | major | Rolls that no token can use disappear before the player can see the die result. | `LudoEngine.kt:99–107`; `LudoBoard.kt:114–125, 258` | Preserve and display the last roll after a pass. | No |
| 6 | audit-expansion Ludo #2 | major | Token hit targets can be much smaller than 48 dp, especially when tokens share a square. | `LudoBoard.kt:143–189`; `LudoBoardGeometry.kt:157–161` | Provide usable token hit targets and mark tokens that can move. | No |
| 7 | audit-expansion Ludo #3 | major | Four player tokens rely on hue alone for ownership. | `LudoBoard.kt:48–53, 162–189` | Draw each player’s region letter or hatch on the token. | No |
| 8 | audit-expansion Ludo #4 | major | Tokens can cover the die and its pips. | `LudoBoard.kt:106–143` | Keep the die clear of home lanes and make its result visible above tokens. | No |
| 9 | audit-expansion Ludo #5 | major | The track square before each home lane is not next to that lane. | `LudoBoardGeometry.kt:70–75, 151` | Place each final track square beside its home lane entrance. | No |
| 10 | audit-expansion Ludo #6 | major | Four safe squares are not visually marked as safe. | `LudoEngine.kt:121–122, 175`; `LudoBoard.kt:69–71` | Mark the safe squares consistently with the start squares. | No |
| 11 | audit-expansion Ludo #7 | minor | The roll control shows five pips before a roll occurs. | `LudoBoard.kt:230–240` | Show a blank die face or a Roll label until a result exists. | No |

### UX6I - Card games: trick and seat information

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/hearts/**`; `engine/src/main/kotlin/com/datathecodie/witgrid/engine/hearts/**`; `app/src/main/res/values/strings_hearts.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/spades/**`; `engine/src/main/kotlin/com/datathecodie/witgrid/engine/spades/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-expansion Hearts #1 | major | The fourth card in a Hearts trick disappears as the score changes. | `HeartsEngine.kt:83–102`; `HeartsBoard.kt:97–107` | Keep the completed trick visible until the next lead. | No |
| 2 | audit-expansion Hearts #2 | major | Players cannot see which seat played each trick card or map left, right, and across. | `HeartsBoard.kt:91–115`; `HeartsRules.kt:29` | Name the seats and identify the seat on each trick card. | No |
| 3 | audit-expansion Hearts #3 | major | The coach keeps saying “left” even when later pass directions differ. | `strings_hearts.xml:4`; `HeartsRules.kt:29`; `HeartsBoard.kt:68` | Make the coach direction-neutral or make its direction match the current pass. | Yes |
| 4 | audit-ui Match play #7; audit-expansion Hearts #5 | major | Hearts hand-card tap targets are only 38 dp wide. | `HeartsBoard.kt:131–145, 181–191` | Make the hit area at least 48 dp while keeping the hand scrollable. | No |
| 5 | audit-expansion Spades #1 | major | The winning Spades card disappears when the fourth card completes a trick. | `SpadesRules.kt:194–226`; `SpadesBoard.kt:181–201` | Keep the completed trick visible until the next card is led. | No |
| 6 | audit-expansion Spades #2 | major | Bid and trick boxes do not identify You, Partner, and opponents. | `SpadesBoard.kt:146–162`; `SpadesRules.kt:162` | Label each seat and use the same names in the trick area. | No |
| 7 | audit-expansion Spades #3 | major | The score row has no flexible width, so long score text runs beyond narrow layouts. | `SpadesBoard.kt:126–144`; `SpadesBoardLayout.kt:84` | Give the score text remaining width and allow it to wrap. | No |
| 8 | audit-expansion Spades #4 | minor | Thirteen hand cards can be narrower than 48 dp on a 320 dp phone. | `SpadesBoardLayout.kt:185` | Preserve a 48 dp card hit width and allow the hand to scroll. | No |

### UX6J - Card games: play controls and piles

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/crazyeights/**`; `app/src/main/res/values/strings_crazyeights.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/dominoes/**`; `app/src/main/res/values/strings_dominoes.xml`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-expansion Crazy Eights #1 | major | The draw pile’s count or Pass state is not visible, and its spoken count can be wrong after recycling. | `CrazyEightsBoard.kt:102–117, 248`; `CrazyEightsRules.kt:87, 179` | Show the action and the count that corresponds to that action. | No |
| 2 | audit-expansion Crazy Eights #2 | major | Opponent hand counts, turn ownership, and reversed play direction are not shown. | `CrazyEightsBoard.kt:216–229`; `CrazyEightsRules.kt:118` | Show counts, identify the active seat, and indicate play direction. | No |
| 3 | audit-expansion Crazy Eights #3 | minor | The coach omits legal wild and action-card plays. | `strings_crazyeights.xml:3`; `CrazyEightsRules.kt:34, 48` | Explain that matching action cards and wilds can be played. | Yes |
| 4 | audit-expansion Crazy Eights #4 | minor | Suit-choice buttons have 44 dp hit targets. | `CrazyEightsBoard.kt:271–286` | Increase each suit-choice target to at least 48 dp. | No |
| 5 | audit-expansion Dominoes #1 | major | The two placement choices can overflow the screen when a tile fits both ends. | `DominoesBoard.kt:122–145`; `strings_dominoes.xml:18` | Stack the choices or make their row scroll horizontally. | Yes |
| 6 | audit-expansion Dominoes #2 | minor | Domino tiles are 38 dp tall and their pips are small to count. | `DominoesTileFace.kt:100–111` | Enlarge the tile and increase pip size while preserving clear values. | No |

## Summary

UX6A — 4 findings (0 major, 4 minor); WelcomeScreen.kt, HomeScreen.kt.  
UX6B — 8 findings (0 major, 8 minor); CalendarScreen.kt, StatisticsScreen.kt, StatTile.kt, SettingsScreen.kt, values/strings.xml.  
UX6C — 4 findings (0 major, 4 minor); GameScreen.kt, ResultScreen.kt, LevelFailedScreen.kt.  
UX6D — 10 findings (5 major, 5 minor); PlayScreenLayout.kt, Reversi, Sea Battle, Shikaku, Sliding.  
UX6E — 9 findings (7 major, 2 minor); Nuts & Bolts, Maze Paint, Number Merge, Memory Pairs, Spider Solitaire.  
UX6F — 9 findings (3 major, 6 minor); Crowns, Klondike, Minesweeper, Block Escape, Yatzy.  
UX6G — 7 findings (3 major, 4 minor); Four in a Row, Mancala, Dots and Boxes, Chain Burst.  
UX6H — 11 findings (8 major, 3 minor); Checkers, Chess, Ludo.  
UX6I — 8 findings (7 major, 1 minor); Hearts, Spades.  
UX6J — 6 findings (3 major, 3 minor); Crazy Eights, Dominoes.
