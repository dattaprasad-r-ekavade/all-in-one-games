# Witgrid progress

Updated 01 Dec 2026. This is the one progress page. It is built from the status column in `docs/TASKS.md`, the `Result:` line of each `docs/reports/ai-*.md`, and the git branches. Rebuild it with `python scripts/progress.py`; do not edit it by hand.

**184 of 215 task cards are done, 15 are in progress or review, and 39 of 41 games are playable.**

```mermaid
pie showData
    title Task cards (215)
    "Done" : 184
    "In progress or review" : 15
    "Not started" : 16
```

## By area

█ done   ▒ in progress (active or in review)   ░ not started (ready, todo or blocked)

```text
All tasks                         █████████████████▒▒░  86 %  (184 of 215 done, 15 in progress)

Launch                            ████░░░░░░░░░░░░░░░░  18 %  (2 of 11 done)
Expansion foundations             ██████████████████▒░  89 %  (24 of 27 done, 2 in progress)
Wave 1 — Solo games               ████████████████████  99 %  (68 of 69 done)
Wave 2 — Against the computer     ████████████████████  99 %  (74 of 75 done)
Wave 3 — Word games               ████████████████▒▒▒░  80 %  (12 of 15 done, 2 in progress)
UX pass — owner feedback          ████▒▒▒▒▒▒▒▒▒▒▒▒▒░░░  22 %  (4 of 18 done, 11 in progress)

Games playable                    ███████████████████░  95 %  (39 of 41 ready)
```

A game is playable when its engine, board, bank (solo games) and registration cards are done.

## By game

● done   ◐ active or in review   ○ not started. Card order: engine (1 to 4), board (A), bank (B), intro and config (C).

```text
Nuts & Bolts      NB1 ●  NB2 ●  NB3 ●  NBA ●  NBB ●  NBC ●
Minesweeper       MI1 ●  MI2 ●  MI3 ●  MIF ●  MIA ●  MIB ●  MIC ●
Maze Paint        MP1 ●  MP2 ●  MP3 ●  MPA ●  MPB ●  MPC ●
Number Merge      NM1 ●  NM2 ●  NM3 ●  NMA ●  NMB ●  NMC ●
Sliding Puzzle    SL1 ●  SL2 ●  SL3 ●  SLA ●  SLB ●  SLC ●
Memory Pairs      ME1 ●  ME2 ●  ME3 ●  MEA ●  MEB ●  MEC ●
Block Escape      BE1 ●  BE2 ●  BE3 ●  BEA ●  BEB ●  BEC ●
Yatzy             YA1 ●  YA2 ●  YA3 ●  YAA ●  YAB ●  YAC ●
Shikaku           SH1 ●  SH2 ●  SH3 ●  SH4 ●  SHA ●  SHB ●  SHC ●
Spider Solitaire  SP1 ●  SP2 ●  SP3 ●  SPA ●  SPB ●  SPC ●
FreeCell          FC1 ●  FC2 ●  FC3 ●  FCA ●  FCB ●  FCC ●
Tic-Tac-Toe       TT1 ●  TT2 ●  TT3 ●  TTA ●  TTC ●
Four in a Row     FR1 ●  FR2 ●  FR3 ●  FRA ●  FRC ●
Mancala           MA1 ●  MA2 ●  MA3 ●  MAA ●  MAC ●
Reversi           RV1 ●  RV2 ●  RV3 ●  RVA ●  RVC ●
Dots and Boxes    DB1 ●  DB2 ●  DB3 ●  DBA ●  DBC ●
Sea Battle        SB1 ●  SB2 ●  SB3 ●  SBA ●  SBC ●
Checkers          CK1 ●  CK2 ●  CK3 ●  CKA ●  CKC ●
Chain Burst       CH1 ●  CH2 ●  CH3 ●  CHA ●  CHC ●
Hearts            HE1 ●  HE2 ●  HE3 ●  HEA ●  HEC ●
Spades            SD1 ●  SD2 ●  SD3 ●  SDA ●  SDC ●
Crazy Eights      CE1 ●  CE2 ●  CE3 ●  CEA ●  CEC ●
Dominoes          DO1 ●  DO2 ●  DO3 ●  DOA ●  DOC ●
Ludo              LU1 ●  LU2 ●  LU3 ●  LUA ●  LUC ●
Chess             CC1 ●  CC2 ●  CC3 ●  CCA ●  CCC ●
Word Search       WS1 ●  WS2 ●  WS3 ●  WSA ●  WSB ●  WSC ◐  WSF ●
Secret Word       HM1 ●  HM2 ●  HM3 ●  HMF ●  HMA ●  HMB ●  HMC ◐
```

## Open cards

Every index row in `docs/TASKS.md` that is not done.

| Area | Card | Title | Build | Needs | Status |
|---|---|---|---|---|---|
| Launch | H0.1 | Accounts, legal, website | Human | — | ready |
| Launch | H1 | Hand-test the bank | Human | — | ready |
| Launch | H4 | Firebase project, AdMob units, licence tester | Human | H0.1 Play Console and AdMob accounts only | ready |
| Launch | M6 | Premium purchase and restore | Claude | H4 | blocked |
| Launch | M7 | Analytics, Crashlytics, Remote Config | Codex | M6, H4 | todo |
| Launch | S3 | Release build configuration | Codex | M6, M7 | todo |
| Launch | H5 | Art, keystore, closed test, production access | Human | S3 | todo |
| Launch | H7 | Hand-test the launch catalog | Human | — | ready |
| Launch | H6 | Live ad units, staged rollout, weekly review | Human | H5, H7 | todo |
| Expansion foundations | VB1 | Faster bank validation | Cursor | — | review |
| Expansion foundations | DT1 | Device smoke tests for the expansion games | Cursor | — | review |
| Expansion foundations | AID | Dominoes AI: faster Expert move | Cursor | R9 | ready |
| Wave 1 — Solo games | H9 | Hand-test Wave 1 games | Human | Wave 1 xC cards | todo |
| Wave 2 — Against the computer | H10 | Hand-test Wave 2 games | Human | Wave 2 xC cards | todo |
| Wave 3 — Word games | WSC | Word Search intro, config | Cursor | WSA, WSB, F4 | review |
| Wave 3 — Word games | HMC | Secret Word intro, continue, config | Cursor | HMA, HMB, F4 | review |
| Wave 3 — Word games | H11 | Hand-test Wave 3 games | Human | Wave 3 xC cards | todo |
| UX pass — owner feedback | UX3B | Computer move highlight on each board; Dots and Boxes line owners | Codex | UX3 | active (PC 1) |
| UX pass — owner feedback | UX4 | Type scale: one set of font sizes, checked at every font scale | Codex | UX0 | active (PC 1) |
| UX pass — owner feedback | UX5 | Remove unnecessary details and data | Codex | UX0 (owner approves the list) | todo |
| UX pass — owner feedback | UX6A | Page fixes: Welcome and Home | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | UX6B | Page fixes: Calendar, Statistics, and Settings | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | UX6C | Page fixes: Game page, Result, and Level failed | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | UX6D | Page fixes: Board sizing and navigation | Codex | UX4, H12 | active (PC 1) |
| UX pass — owner feedback | UX6E | Page fixes: Solo games: symbols, hints, and rules | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | UX6F | Page fixes: Solo games: board cues and play status | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | UX6G | Page fixes: Board games: marks and ownership | Codex | UX3B, H12 | todo |
| UX pass — owner feedback | UX6H | Page fixes: Board games: turns and state | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | UX6I | Page fixes: Card games: trick and seat information | Codex | UX4, H12 | active (PC 1) |
| UX pass — owner feedback | UX6J | Page fixes: Card games: play controls and piles | Codex | H12 | active (PC 1) |
| UX pass — owner feedback | H12 | Approve the UX0 findings and the UX5 removal list | Human | UX0 | ready |

Open human tasks: H0.1, H1, H4, H5, H7, H6, H9, H10, H11, H12.

## Branches not merged into main

Task and lane branches on this PC or on GitHub (as last fetched) with commits that `main` does not have. Fetch first for the latest view.

| Branch | Commits not on main | Last commit | Where |
|---|---:|---|---|
| `task/DT1` | 1 | 01 Dec 09:52 DT1: device smoke tests for the expansion games | GitHub |
| `task/UX3B` | 2 | 01 Dec 15:18 UX3B: Highlight match moves and track Dots and Boxes line owners | this PC |
| `task/UX6A` | 1 | 01 Dec 15:29 UX6A: Compact Welcome and Home layouts | this PC |
| `task/UX6C` | 1 | 01 Dec 15:32 UX6C: Move primary game actions earlier | this PC |
| `task/UX6E` | 1 | 01 Dec 15:48 UX6E: Add solo-game accessibility cues and remaining-turn fixes | this PC |
| `task/UX6F` | 1 | 01 Dec 15:47 UX6F: Improve solo board cues and touch targets | this PC |
| `task/UX6H` | 1 | 01 Dec 15:47 UX6H: Clarify board game turns and state | this PC |
| `task/UX6J` | 1 | 01 Dec 15:58 UX6J: Show card game actions and enlarge domino tiles | this PC |
| `task/VB1` | 2 | 01 Dec 10:04 VB1: report every failure with its file name in a fixed sequence | GitHub |

## Computer opponents: strength runs

From `docs/reports/ai-<game>.md`. Limit: each strength wins more than 60 of 100 games against the one below, and the slowest move is under 1 s.

| Game | Result |
|---|---|
| Tic-Tac-Toe | Pass. Expert against Hard uses the owner rule of 30 Nov 2026 (more wins than losses). |
| Four in a Row | Pass. |
| Mancala | Pass. |
| Reversi | Pass. |
| Dots and Boxes | Pass. Each pair uses the stronger pack's board size. |
| Sea Battle | Pass. |
| Checkers | Pass. |
| Chain Burst | Pass. |
| Hearts | Pass. |
| Spades | Pass. |
| Crazy Eights | **Pass** (owner's lowered limit of 1 Dec 2026: the stronger side wins more games than the weaker side). |
| Dominoes | Pass, with little margin: Expert against Hard is one win above the limit, and the slowest move is close to one second. Measure the move time on a phone. |
| Ludo | Pass, with little margin: Expert against Hard is two wins ahead. |
| Chess | Pass. |

## Review fixes: 10 of 10 merged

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
R9   ████████████  merged                  AI strength runs and reports (Claude (lead))
```
