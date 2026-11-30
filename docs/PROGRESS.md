# Witgrid progress

Updated 01 Dec 2026 from the status column in `docs/TASKS.md`. Rebuild with `python scripts/progress.py`.

█ done   ▒ in progress (active or in review)   ░ not started (ready, todo or blocked)

```text
All tasks                         █████████████▒▒▒▒▒░░  65 %  (124 of 190 done, 49 in progress)

Launch                            ████░░░░░░░░░░░░░░░░  18 %  (2 of 11 done)
Expansion foundations             ███████████████████░  96 %  (23 of 24 done)
Wave 1 — Solo games               █████████████▒▒▒▒▒▒▒  67 %  (46 of 69 done, 22 in progress)
Wave 2 — Against the computer     █████████████▒▒▒▒▒▒▒  63 %  (45 of 71 done, 25 in progress)
Wave 3 — Word games               ███████████▒▒░░░░░░░  53 %  (8 of 15 done, 2 in progress)

Expansion games, by lane
  Nuts & Bolts                    █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Minesweeper                     ██████████████▒▒▒▒▒▒  71 %  (5 of 7 done, 2 in progress)
  Maze Paint                      █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Number Merge                    █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Sliding Puzzle                  █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Memory Pairs                    █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Block Escape                    █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Yatzy                           █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Shikaku                         ██████████████▒▒▒▒▒▒  71 %  (5 of 7 done, 2 in progress)
  Spider Solitaire                █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  FreeCell                        █████████████▒▒▒▒▒▒▒  67 %  (4 of 6 done, 2 in progress)
  Tic-Tac-Toe                     ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Four in a Row                   ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Mancala                         ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Reversi                         ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Dots and Boxes                  ████████████████▒▒▒▒  80 %  (4 of 5 done, 1 in progress)
  Sea Battle                      ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Checkers                        ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Chain Burst                     ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Hearts                          ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Spades                          ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Crazy Eights                    ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Dominoes                        ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Ludo                            ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Chess                           ████████████▒▒▒▒▒▒▒▒  60 %  (3 of 5 done, 2 in progress)
  Word Search                     ███████████▒▒▒░░░░░░  57 %  (4 of 7 done, 1 in progress)
  Secret Word                     ███████████▒▒▒░░░░░░  57 %  (4 of 7 done, 1 in progress)

Games playable                    ███████░░░░░░░░░░░░░  34 %  (14 of 41 ready)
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
