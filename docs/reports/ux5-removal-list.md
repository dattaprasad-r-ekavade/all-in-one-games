# UX5 removal list (for the owner, H12)

From the "Unnecessary details" lists in [audit-ui.md](audit-ui.md). The lead checked each item in the code on 1 Dec 2026. Tick **Remove** or **Keep** for each item, and add a note if you want a different change. UX5 removes only the ticked items.

## Already handled by other cards (no decision needed)

| Item | Card |
|---|---|
| Welcome ad page ("Ads only between levels. An ad never interrupts a puzzle.") | UX1 |
| Home premium line "No ads between levels." | UX1 |
| Home category headings (Logic, Sort and Move, Cards, Board, Word) | UX2 |
| Greyed-out Undo and Redo in games against the computer | UX3 |

## For your decision

| # | Page | What the player sees | Where in the code | Lead suggestion | Remove | Keep |
|---|---|---|---|---|:-:|:-:|
| 1 | Welcome, page 1 | "Grid puzzles have one logical answer. Colour Sort, Arrows and Solitaire are play games you can finish without a unique solution." | `welcome_offline_body` in `strings.xml`; `WelcomeScreen.kt` | Replace with one short line, for example "Over 40 games. Play anywhere, no connection needed." | [ ] | [ ] |
| 2 | Home | "0 days" streak chip when there is no streak | `HomeScreen.kt:114` (`home_streak_days`) | Hide the chip at 0 days; show it from 1 day | [ ] | [ ] |
| 3 | Home | "Easy guided intro" under every game not yet started (wraps to two lines) | `home_guided_intro` in `strings.xml`; `HomeScreen.kt` card text | Show "New" instead; keep "Level 3 · Easy" for started games | [ ] | [ ] |
| 4 | Calendar | "No streak repair is available" line above the calendar | `CalendarScreen.kt:211-216` (`calendar_repair_unavailable`) | Show nothing when no repair is available; keep the repair button when one is | [ ] | [ ] |
| 5 | Calendar | "N completed" count for the selected day, above the list of that day's games | `CalendarScreen.kt:277` (`calendar_completed_count`) | Remove; the per-game ticks already show it | [ ] | [ ] |
| 6 | Statistics | "Not available" for best and average time before any timed solve (drawn in large display type, wraps to three lines) | `stats_time_unavailable` in `strings.xml`; `ui/screens/stats/**` | Hide the time tiles until there is a time | [ ] | [ ] |
| 7 | Game page (packs) | "64 cells", "144 cells", "256 cells" under each pack | `game_cell_count`, `game_cell_count_range` in `strings_packs.xml` | Replace with the board size ("8 × 8") where that helps, otherwise remove | [ ] | [ ] |
| 8 | Game page and Match packs | "Next: level 1" under every pack | `game_next_level` in `strings.xml`; `MatchPacksScreen.kt:69-75` | Show "Level 1" without "Next:"; show nothing for a pack not yet started | [ ] | [ ] |
| 9 | Play, Solitaire | "0 of 52 cells filled" under the board (counts cards, and calls them cells) | `PlayPuzzleStatus.kt:38` (`play_cells_count`) | Remove for Solitaire | [ ] | [ ] |
| 10 | Play, Colour Sort and Arrows | "N of M cells filled" (counts finished tubes or cleared arrows) | `PlayPuzzleStatus.kt:35-37` | Remove for these two | [ ] | [ ] |
| 11 | Play, grid games (Mini Sudoku, Sudoku, Killer Sudoku, Futoshiki, Skyscrapers, Number Link, Nonogram, Mosaic) | "N of M cells filled" (Nonogram and Mosaic: "N of M marked") under the board | `PlayPuzzleStatus.kt:28-34, 39` | Your call: it shows progress, but the board already shows it | [ ] | [ ] |
| 12 | Result | "Best" time next to the "Personal best" banner (same time twice) | `ResultScreen.kt:131, 158` | Hide the "Best" stat when the banner shows | [ ] | [ ] |
| 13 | Result | "Hints used" stat | `ResultScreen.kt:156` | Keep (it tells the player how they solved it) | [ ] | [ ] |

No unnecessary details were found on Settings or Level failed.
