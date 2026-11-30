# Witgrid progress

Updated 01 Dec 2026 from the status column in `docs/TASKS.md`. Rebuild with `python scripts/progress.py`.

█ done   ▒ in progress (active or in review)   ░ not started (ready, todo or blocked)

```text
All tasks                         █████████████████▒░░  85 %  (162 of 190 done, 11 in progress)

Launch                            ████░░░░░░░░░░░░░░░░  18 %  (2 of 11 done)
Expansion foundations             ███████████████████░  96 %  (23 of 24 done)
Wave 1 — Solo games               ████████████████████  99 %  (68 of 69 done)
Wave 2 — Against the computer     █████████████████▒▒▒  83 %  (59 of 71 done, 11 in progress)
Wave 3 — Word games               █████████████░░░░░░░  67 %  (10 of 15 done)

Expansion games, by lane
  Nuts & Bolts                    ████████████████████ 100 %  (6 of 6 done)
  Minesweeper                     ████████████████████ 100 %  (7 of 7 done)
  Maze Paint                      ████████████████████ 100 %  (6 of 6 done)
  Number Merge                    ████████████████████ 100 %  (6 of 6 done)
  Sliding Puzzle                  ████████████████████ 100 %  (6 of 6 done)
  Memory Pairs                    ████████████████████ 100 %  (6 of 6 done)
  Block Escape                    ████████████████████ 100 %  (6 of 6 done)
  Yatzy                           ████████████████████ 100 %  (6 of 6 done)
  Shikaku                         ████████████████████ 100 %  (7 of 7 done)
  Spider Solitaire                ████████████████████ 100 %  (6 of 6 done)
  FreeCell                        ████████████████████ 100 %  (6 of 6 done)
  Tic-Tac-Toe                     ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Four in a Row                   ████████████████████ 100 %  (5 of 5 done)
  Mancala                         ████████████████████ 100 %  (5 of 5 done)
  Reversi                         ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Dots and Boxes                  ████████████████████ 100 %  (5 of 5 done)
  Sea Battle                      ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Checkers                        ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Chain Burst                     ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Hearts                          ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Spades                          ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Crazy Eights                    ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Dominoes                        ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Ludo                            ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Chess                           ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Word Search                     ██████████████░░░░░░  71 %  (5 of 7 done)
  Secret Word                     ██████████████░░░░░░  71 %  (5 of 7 done)

Games playable                    ██████████████░░░░░░  68 %  (28 of 41 ready)
```

Open human tasks: H0.1, H1, H4, H5, H7, H6, H9, H10, H11.

## Review fixes: 9 of 10 merged

These cards fix the problems that the lane reviews found on 30 Nov 2026.

```text
R1A  ████████████  merged                  shared hints and stale taps (Family B) (Gemini)
R1B  ████████████  merged                  Continue checkpoint and match settings (Family C) (Grok)
RF2  ████████████  merged                  Hearts, Spades (Gemini)
RF3  ████████████  merged                  Crazy Eights, Dominoes (Cursor)
RF4  ████████████  merged                  Yatzy, Spider, FreeCell (Cursor)
RF5  ████████████  merged                  Number Merge, Sliding Puzzle, Maze Paint (Cursor)
RF6  ████████████  merged                  Nuts & Bolts, Minesweeper, Shikaku (Cursor)
R7   ████████████  merged                  Ludo, Reversi, Checkers, Chain Burst (Gemini)
R8   ████████████  merged                  Block Escape, Memory Pairs, Sea Battle, Tic-Tac-Toe, Chess (Gemini)
R9   ░░░░░░░░░░░░  waiting                 AI strength runs and reports (Claude (lead))
```

A game is playable when its engine, board, bank (solo games) and registration cards are done.
