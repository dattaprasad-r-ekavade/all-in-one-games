# Witgrid progress

Updated 04 Dec 2026. This is the one progress page. It is built from the status column in `docs/TASKS.md`, the `Result:` line of each `docs/reports/ai-*.md`, and the git branches. Rebuild it with `python scripts/progress.py`; do not edit it by hand.

**238 of 259 task cards are done, 5 are in progress or review, and 41 of 41 games are playable.**

```mermaid
pie showData
    title Task cards (259)
    "Done" : 238
    "In progress or review" : 5
    "Not started" : 16
```

## By area

█ done   ▒ in progress (active or in review)   ░ not started (ready, todo or blocked)

```text
All tasks                         ██████████████████▒░  92 %  (238 of 259 done, 5 in progress)

Launch                            ████░░░░░░░░░░░░░░░░  18 %  (2 of 11 done)
Expansion foundations             ████████████████████ 100 %  (27 of 27 done)
Wave 1 — Solo games               ████████████████████  99 %  (68 of 69 done)
Wave 2 — Against the computer     ████████████████████  99 %  (74 of 75 done)
Wave 3 — Word games               ███████████████████░  93 %  (14 of 15 done)
UX pass — owner feedback          ███████████████████▒  96 %  (50 of 52 done, 2 in progress)
App translations                  ██████▒▒▒▒▒▒░░░░░░░░  30 %  (3 of 10 done, 3 in progress)

Games playable                    ████████████████████ 100 %  (41 of 41 ready)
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
Word Search       WS1 ●  WS2 ●  WS3 ●  WSA ●  WSB ●  WSC ●  WSF ●
Secret Word       HM1 ●  HM2 ●  HM3 ●  HMF ●  HMA ●  HMB ●  HMC ●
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
| Wave 1 — Solo games | H9 | Hand-test Wave 1 games | Human | Wave 1 xC cards | todo |
| Wave 2 — Against the computer | H10 | Hand-test Wave 2 games | Human | Wave 2 xC cards | todo |
| Wave 3 — Word games | H11 | Hand-test Wave 3 games | Human | Wave 3 xC cards | todo |
| UX pass — owner feedback | BAN2 | Play screen reserves the banner height from puzzle start (portrait, online, not Premium) so the board never moves; no play banner in landscape (plan 8.1a) | Codex | BAN1b | review (branch task/BAN2, includes task/LOC2D; code only: PC 2 compiles and merges) |
| UX pass — owner feedback | TST1 | Bring the instrumented UI tests up to date (stale UX8/RN1/FIX10 assertions, board-grid text floor 8 sp, reminder dialog at 2.0x font) so the androidTest suite is green | Codex | — | active (PC 1, branch task/TST1, code only) |
| App translations | LOC2 | Move remaining player-facing text into translation resources | Claude | LOC1 | active (split: LOC2A, LOC2C on PC 1; LOC2B, LOC2D next) |
| App translations | LOC2B | Convert the other 11 technique solvers to translatable hint messages (LOC2A recipe) | Codex | LOC2A | review (branch task/LOC2B1 = all 11 solvers + technique names, built on task/LOC2A; code only: PC 2 compiles and merges) |
| App translations | LOC2D | Same sweep for Home and the play screen, plus the English-only notice on Word Search and Secret Word | Codex | LOC2C, BAN1b | review (branch task/LOC2D, code only: PC 2 compiles and merges) |
| App translations | LOC3 | German and Japanese | Codex | LOC2 | todo |
| App translations | LOC4 | French and Korean | Codex | LOC3 | todo |
| App translations | LOC5 | Spanish and Brazilian Portuguese | Codex | LOC3 | todo |
| App translations | H13 | Translate the Play store listing into the six languages | Human | H0.1 | todo |

Open human tasks: H0.1, H1, H4, H5, H7, H6, H9, H10, H11, H13.

## Branches not merged into main

Task and lane branches on this PC or on GitHub (as last fetched) with commits that `main` does not have. Fetch first for the latest view.

| Branch | Commits not on main | Last commit | Where |
|---|---:|---|---|
| `task/BAN2` | 5 | 04 Dec 12:37 Merge task/LOC2D into BAN2 (lead: resolve PlayScreenLayout imports) | GitHub and this PC |
| `task/LOC1` | 1 | 03 Dec 18:21 LOC1: offline language picker with AppCompat per-app locales (code only, not compiled) | GitHub and this PC |
| `task/LOC2B1` | 9 | 04 Dec 12:22 Merge task/LOC2B2 into LOC2B1 | GitHub and this PC |
| `task/LOC2B2` | 3 | 04 Dec 12:07 LOC2B2b: Finish keyed hints and exact-English tests | this PC |
| `task/LOC2D` | 2 | 04 Dec 11:49 LOC2D: keep formatDuration callable without a locale (tests) | GitHub and this PC |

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
| Dominoes | Pass, with little margin: Expert against Hard is one win above the limit. |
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
