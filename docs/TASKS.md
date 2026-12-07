# Witgrid task backlog (v2)

Each card is one unit of work for one agent in one worktree. The lead updates this file. Agents never edit it.

The v1 backlog (Phases 0 to 7 and the device-play polish cards, all launch build work) is in `docs/archive/TASKS-v1.md`. Read a v1 card there when a v2 card says "same pattern as v1".

- **Tier**: L, M, H or Human. See `docs/AGENT_WORKFLOW.md` section 2.
- **Build / Review**: the default agent family. You can swap the families. Keep the reviewer from another family. Haiku and Grok have no shell, so they cannot do xB (bank) cards.
- **Status**: `todo` → `ready` (all needs done) → `active` → `review` → `done`. `blocked` if waiting on a person.
- **Status `review` (lead, 30 Nov 2026):** the Wave 1 and Wave 2 cards marked `review` were built on unmerged `lane/<ID>` branches (worktrees in `../witgrid-wt/`) on a PC without a JDK. They are not compiled or tested yet. A card moves to `done` after `check-batch` passes and the lane merges.
- Path short forms: `engine/…` = `engine/src/{main,test}/kotlin/com/datathecodie/witgrid/engine/…`; `app/…` = `app/src/{main,test,androidTest}/kotlin/com/datathecodie/witgrid/…`; `bankgen/…` = `bankgen/src/{main,test}/kotlin/com/datathecodie/witgrid/bankgen/…`.

## Index

| ID | Title | Tier | Build | Review | Needs | Status |
|---|---|---|---|---|---|---|
| **Launch (remaining)** |||||||
| H0.1 | Accounts, legal, website | Human | — | — | — | ready |
| H1 | Hand-test the bank | Human | — | — | — | ready |
| H4 | Firebase project, AdMob units, licence tester | Human | — | — | H0.1 Play Console and AdMob accounts only | ready |
| M6 | Premium purchase and restore | H | Claude | Codex | H4 | blocked |
| M7 | Analytics, Crashlytics, Remote Config | M | Codex | Claude | M6, H4 | done (PC 2, 7 Dec: check and bundleRelease green; builds without google-services.json; events reach Firebase only after the Settings opt-in; owner can confirm in DebugView) |
| S3 | Release build configuration | M | Codex | Claude | M6, M7 | done (PC 2, 7 Dec: unsigned app-release.aab builds; test ad IDs unless -PwitgridProductionAds=true) |
| H5 | Art, keystore, closed test, production access | Human | — | — | S3 | todo |
| H7 | Hand-test the launch catalog | Human | — | — | — | ready |
| H6 | Live ad units, staged rollout, weekly review | Human | — | — | H5, H7 | todo |
| RN1 | Display renames: Number Link, Solitaire, Chess Puzzles, Towers | L | Claude (lead) | — | — | done |
| CSF | Colour Sort hints: shortest-win search and search limit | M | Gemini | Claude | — | done |
| **Expansion foundations** |||||||
| F4 | Home at scale: category sections | M | Codex | Claude | — | done |
| F1 | Card kit out of Klondike | M | Codex | Claude | — | done |
| F2 | Family C `MatchEngine` contract | H | Codex | Claude + human | — | done |
| F3 | Opponent AI kit | H | Codex | Claude | F2 | done |
| AIF | AI kit: Monte Carlo budget and win distance | H | Codex | Claude | F3 | done |
| H8 | Pick the word list and licence | Human | — | — | — | done |
| F5 | Word list asset | M | Codex | Claude | H8 | done |
| TF1 | Intake: correct wrong engine tests | M | Gemini | Claude | — | done |
| TF2 | Intake: lint errors and Block Escape board test | M | Gemini | Claude | — | done |
| TF3 | Intake: Hearts, Crazy Eights and Chain Burst failures | H | Codex | Claude | — | done |
| TF4 | Intake: Spider generator | H | Codex | Claude | — | done |
| TF5 | Intake: FreeCell generator | H | Gemini | Claude | — | done |
| TF6 | Intake: Tic-Tac-Toe strength rule and Yatzy targets | M | Claude (lead) | Codex | — | done |
| TF7 | Word list: adult and identity words | L | Claude (lead) | Codex | F5 | done |
| R1A | Review fixes: shared hints and stale taps (Family B) | H | Gemini | Grok | — | done |
| R1B | Review fixes: Continue checkpoint and match settings (Family C) | M | Grok | Gemini | — | done |
| RF2 | Review fixes: Hearts, Spades | H | Gemini | Codex | — | done |
| RF3 | Review fixes: Crazy Eights, Dominoes | H | Cursor | Gemini | — | done |
| RF4 | Review fixes: Yatzy, Spider, FreeCell | H | Cursor | Gemini | — | done |
| RF5 | Review fixes: Number Merge, Sliding Puzzle, Maze Paint | H | Cursor | Codex | — | done |
| RF6 | Review fixes: Nuts & Bolts, Minesweeper, Shikaku | M | Cursor | Codex | — | done |
| R7 | Review fixes: Ludo, Reversi, Checkers, Chain Burst | M | Gemini | Codex | — | done |
| R8 | Review fixes: Block Escape, Memory Pairs, Sea Battle, Tic-Tac-Toe, Chess | M | Gemini | Codex | — | done |
| R9 | AI strength runs and reports | L | Claude (lead) | — | RF2, RF3, R7 | done |
| VB1 | Faster bank validation | M | Cursor | Codex | — | done |
| DT1 | Device smoke tests for the expansion games | M | Cursor | Codex | — | done |
| AID | Dominoes AI: faster Expert move | H | Gemini (AID2) | Codex | R9 | done |
| **Wave 1 — Solo games** |||||||
| NB1–NB3 | Nuts & Bolts engine | see wave lane table | | | — | NB1 done, NB2 done, NB3 done |
| NBA | Nuts & Bolts board | M | Gemini | Codex | NB1 | done |
| NBB | Nuts & Bolts bank | L | Gemini | Claude | NB2 | done |
| NBC | Nuts & Bolts intro, extra bolt, config | L | Cursor (XCA) | Claude | NBA, NBB, F4 | done |
| MI1–MI3 | Minesweeper engine | see wave lane table | | | — | MI1 done, MI2 done, MI3 done |
| MIF | Minesweeper solver: safety check, soundness test, file split | M | Gemini | Claude | MI2 | done |
| MIA | Minesweeper board | M | Gemini | Codex | MI1 | done |
| MIB | Minesweeper bank | L | Gemini | Claude | MIF | done |
| MIC | Minesweeper intro, continue, config | L | Cursor (XCA) | Claude | MIA, MIB, F4 | done |
| MP1–MP3 | Maze Paint engine | see wave lane table | | | — | MP1 done, MP2 done, MP3 done |
| MPA | Maze Paint board | M | Gemini | Codex | MP1 | done |
| MPB | Maze Paint bank | L | Gemini | Claude | MP2 | done |
| MPC | Maze Paint intro, config | L | Cursor (XCA) | Claude | MPA, MPB, F4 | done |
| NM1–NM3 | Number Merge engine | see wave lane table | | | — | NM1 done, NM2 done, NM3 done |
| NMA | Number Merge board | M | Gemini | Codex | NM1 | done |
| NMB | Number Merge bank | L | Cursor | Claude | NM2 | done |
| NMC | Number Merge intro, continue, config | L | Cursor (XCB) | Claude | NMA, NMB, F4 | done |
| SL1–SL3 | Sliding Puzzle engine | see wave lane table | | | — | SL1 done, SL2 done, SL3 done |
| SLA | Sliding Puzzle board | M | Gemini | Codex | SL1 | done |
| SLB | Sliding Puzzle bank | L | Codex | Claude | SL2 | done |
| SLC | Sliding Puzzle intro, config | L | Cursor (XCB) | Claude | SLA, SLB, F4 | done |
| ME1–ME3 | Memory Pairs engine | see wave lane table | | | — | ME1 done, ME2 done, ME3 done |
| MEA | Memory Pairs board | M | Gemini | Codex | ME1 | done |
| MEB | Memory Pairs bank | L | Cursor | Claude | ME2 | done |
| MEC | Memory Pairs intro, continue, config | L | Cursor (XCB) | Claude | MEA, MEB, F4 | done |
| BE1–BE3 | Block Escape engine | see wave lane table | | | — | BE1 done, BE2 done, BE3 done |
| BEA | Block Escape board | M | Gemini | Codex | BE1 | done |
| BEB | Block Escape bank | L | Cursor | Claude | BE2 | done |
| BEC | Block Escape intro, config | L | Cursor (XCB) | Claude | BEA, BEB, F4 | done |
| YA1–YA3 | Yatzy engine | see wave lane table | | | — | YA1 done, YA2 done, YA3 done |
| YAA | Yatzy board | M | Gemini | Codex | YA1 | done |
| YAB | Yatzy bank | L | Cursor | Claude | YA2 | done |
| YAC | Yatzy intro, extra reroll, config | L | Codex (XCC) | Claude | YAA, YAB, F4 | done |
| SH1–SH4 | Shikaku lane | see wave lane table | | | — | SH1 done, SH2 done, SH3 done, SH4 done |
| SHA | Shikaku board | M | Gemini | Codex | SH2 | done |
| SHB | Shikaku bank | L | Gemini | Claude | SH3 | done |
| SHC | Shikaku intro, config, strings | L | Codex (XCC) | Claude | SHA, SHB, F4 | done |
| SP1–SP3 | Spider Solitaire engine | see wave lane table | | | F1 | SP1 done, SP2 done, SP3 done |
| SPA | Spider Solitaire board | M | Codex | Claude | SP1, F1 | done |
| SPB | Spider Solitaire winnable-deal bank | L | Codex | Claude | SP2 | done |
| SPC | Spider Solitaire intro, extra undo, config | L | Codex (XCC) | Claude | SPA, SPB, F4 | done |
| FC1–FC3 | FreeCell engine | see wave lane table | | | F1 | FC1 done, FC2 done, FC3 done |
| FCA | FreeCell board | M | Codex | Claude | FC1, F1 | done |
| FCB | FreeCell winnable-deal bank | L | Codex | Claude | FC2 | done |
| FCC | FreeCell intro, extra undo, config | L | Codex (XCC) | Claude | FCA, FCB, F4 | done |
| H9 | Hand-test Wave 1 games | Human | — | — | Wave 1 xC cards | todo |
| **Wave 2 — Against the computer** |||||||
| TT1–TT3 | Tic-Tac-Toe engine and AI | see wave lane table | | | F2, F3 | TT1 done, TT2 done, TT3 done |
| TTA | Tic-Tac-Toe board | M | Gemini | Codex | TT1 | done |
| TTC | Tic-Tac-Toe intro, config | L | Codex (XCD) | Claude | TTA, TT2 | done |
| FR1–FR3 | Four in a Row engine and AI | see wave lane table | | | F2, F3 | FR1 done, FR2 done, FR3 done |
| FRA | Four in a Row board | M | Gemini | Codex | FR1 | done |
| FRC | Four in a Row intro, config | L | Codex (XCD) | Claude | FRA, FR2 | done |
| MA1–MA3 | Mancala engine and AI | see wave lane table | | | F2, F3 | MA1 done, MA2 done, MA3 done |
| MAA | Mancala board | M | Gemini | Codex | MA1 | done |
| MAC | Mancala intro, config | L | Codex (XCD) | Claude | MAA, MA2 | done |
| RV1–RV3 | Reversi engine and AI | see wave lane table | | | F2, F3 | RV1 done, RV2 done, RV3 done |
| RVA | Reversi board | M | Gemini | Codex | RV1 | done |
| RVC | Reversi intro, config | L | Codex (XCD) | Claude | RVA, RV2 | done |
| DB1–DB3 | Dots and Boxes engine and AI | see wave lane table | | | F2, F3 | DB1 done, DB2 done, DB3 done |
| DBA | Dots and Boxes board | M | Gemini | Codex | DB1 | done |
| DBC | Dots and Boxes intro, config | L | Codex (XCD) | Claude | DBA, DB2 | done |
| SB1–SB3 | Sea Battle engine and AI | see wave lane table | | | F2, F3 | SB1 done, SB2 done, SB3 done |
| SBA | Sea Battle board | M | Gemini | Codex | SB1 | done |
| SBC | Sea Battle intro, config | L | Cursor (XCE) | Claude | SBA, SB2 | done |
| CK1–CK3 | Checkers engine and AI | see wave lane table | | | F2, F3 | CK1 done, CK2 done, CK3 done |
| CKA | Checkers board | M | Gemini | Codex | CK1 | done |
| CKC | Checkers intro, config | L | Cursor (XCE) | Claude | CKA, CK2 | done |
| CH1–CH3 | Chain Burst engine and AI | see wave lane table | | | F2, F3 | CH1 done, CH2 done, CH3 done |
| CHA | Chain Burst board | M | Gemini | Codex | CH1 | done |
| CHC | Chain Burst intro, config | L | Cursor (XCE) | Claude | CHA, CH2 | done |
| HE1–HE3 | Hearts engine and AI | see wave lane table | | | F1, F2, F3, AIF (x2 only) | HE1 done, HE2 done, HE3 done |
| HEA | Hearts board | M | Codex | Claude | HE1 | done |
| HEC | Hearts intro, config | L | Codex (XCF) | Claude | HEA, HE2 | done |
| SD1–SD3 | Spades engine and AI | see wave lane table | | | F1, F2, F3, AIF (x2 only) | SD1 done, SD2 done, SD3 done |
| SDA | Spades board | M | Codex | Claude | SD1 | done |
| SDC | Spades intro, config | L | Codex (XCF) | Claude | SDA, SD2 | done |
| CE1–CE3 | Crazy Eights engine and AI | see wave lane table | | | F1, F2, F3, AIF (x2 only) | CE1 done, CE2 done, CE3 done |
| CEA | Crazy Eights board | M | Codex | Claude | CE1 | done |
| CEC | Crazy Eights intro, config | L | Codex (XCF) | Claude | CEA, CE2 | done |
| DO1–DO3 | Dominoes engine and AI | see wave lane table | | | F2, F3, AIF (x2 only) | DO1 done, DO2 done, DO3 done |
| DOA | Dominoes board | M | Gemini | Codex | DO1 | done |
| DOC | Dominoes intro, config | L | Codex (XCF) | Claude | DOA, DO2 | done |
| LU1–LU3 | Ludo engine and AI | see wave lane table | | | F2, F3, AIF (x2 only) | LU1 done, LU2 done, LU3 done |
| LUA | Ludo board | M | Gemini | Codex | LU1 | done |
| LUC | Ludo intro, config | L | Cursor (XCE) | Claude | LUA, LU2 | done |
| CC1–CC3 | Chess engine and AI | see wave lane table | | | F2, F3 | CC1 done, CC2 done, CC3 done |
| CCA | Chess board | M | Codex | Claude | CC1 | done |
| CCC | Chess intro, config | L | Cursor (XCE) | Claude | CCA, CC2 | done |
| AIH | Hearts AI: strength and move time | H | Codex | Cursor | R9 | done |
| AIS | Spades AI: strength ladder | H | Codex | Cursor | R9 | done |
| AIL | Ludo AI: Expert strength | H | Cursor | Codex | R9 | done |
| AIC | Crazy Eights AI: strength ladder | H | Cursor | Codex | R9 | done |
| H10 | Hand-test Wave 2 games | Human | — | — | Wave 2 xC cards | todo |
| **Wave 3 — Word games** |||||||
| WS1–WS3 | Word Search engine | see wave lane table | | | F5 | done |
| WSA | Word Search board | M | Cursor | Codex | WS1 | done |
| WSB | Word Search bank | L | Codex | Claude | WS2 | done |
| WSC | Word Search intro, config | L | Gemini (WSC) | Codex | WSA, WSB, F4 | done |
| HM1–HM3 | Secret Word engine | see wave lane table | | | F5 | done |
| WSF | Word Search: align spec fixtures with WS1 | M | Codex | Claude | WS1–WS3 | done |
| HMF | Secret Word: add HangmanEngine, Continue, align spec fixtures | M | Codex | Claude | HM1–HM3 | done |
| HMA | Secret Word board | M | Cursor | Codex | HM1 | done |
| HMB | Secret Word bank | L | Codex | Claude | HM2 | done |
| HMC | Secret Word intro, continue, config | L | Gemini (WSC) | Codex | HMA, HMB, F4 | done |
| H11 | Hand-test Wave 3 games | Human | — | — | Wave 3 xC cards | todo |
| **UX pass — owner feedback (1 Dec 2026)** |||||||
| UX0 | UI and UX audit of every page | M | Codex | Owner | — | done |
| UX1 | Ad wording: drop the "between levels" claims | L | Codex | Claude | — | done |
| UX2 | Home: one game list in a fixed order, no type groups | M | Codex | Claude | — | done |
| UX3 | Computer turn: thinking pause, move highlight, clear turn bar | H | Codex | Claude | — | done |
| UX3B | Computer move highlight on each board; Dots and Boxes line owners | H | Codex | Claude | UX3 | done |
| UX4 | Type scale: one set of font sizes, checked at every font scale | M | Codex | Claude | UX0 | done |
| UX5 | Remove unnecessary details and data | M | Codex | Claude | UX0 (owner approves the list) | done (UX5A, UX5B, UX5D; items 1 and 8 by UX7B, UX8B) |
| UX6A | Page fixes: Welcome and Home | H | Codex | Claude | H12 | done |
| UX7A | Dots and Boxes: stop blinking, clear computer move, fix overlap (phone test 2) | H | Codex | Claude | UX3B | done |
| UX7B | First start: cut the Welcome pages and first-run popups to the minimum | M | Codex | Claude | — | done |
| UX8A | Home: 2-column game tile grid; daily puzzles as one compact row (plan `docs/reports/ux8-simplify-plan.md`) | H | Codex | Claude | UX7B | done |
| UX8B | Game page: difficulty selector and one "Play · Level N" button | H | Codex | Claude | — | done |
| UX8C | Play screen: calm header, timer hidden by default (per-game flag), icon-only toolbar | H | Codex | Claude | UX7A | done |
| UX8D | Result screen: one big Next button, details behind "Details" | M | Codex | Claude | — | done |
| UX5C | UX5 leftovers: Calendar repair line and day count, Statistics empty time tiles | L | Codex | Claude | UX5 | done |
| UX8E | Games vs the computer: score pill "You · Computer" in side colours replaces status, score and legend lines; Dots and Boxes empty lines as pale tracks | H | Codex | Claude | UX8C | done |
| UX8F | Minesweeper: Dig/Flag toggle beside the board and a mines-left pill (plan section 8) | M | Codex | Claude | UX8C | done |
| UX9A | Instrumented UI tests (androidTest) compile again on main (`onCheck`, `layout` refs in PlayLayoutMatrixTest, BoardVisualsTest) and match the UX8 screens | M | Claude | Claude | UX8C | done |
| FIX1 | No "Guided intro" name anywhere; intro guidance shown as hints (owner, 2 Dec phone pass) | M | Codex | Claude | — | done |
| FIX2 | App opens straight onto the finished Home, no load flicker | M | Codex | Claude | — | done |
| FIX3 | Spider (and Klondike/FreeCell): dragged cards leave their pile | M | Codex | Claude | — | done |
| FIX4 | Block Escape swipe slides all the way; Arrows slide animation without flicker | M | Codex | Claude | — | done |
| FIX5 | Solitaire crash | M | Claude | Claude | — | done |
| FIX6 | Home tiles: even rows, art fills the tile, "New" badge on the art | M | Codex | Claude | UX8A | done |
| FIX7 | Press feedback (scale + haptic) on every shared button, chip, card and icon | M | Codex | Claude | — | done |
| FIX8 | Slim play bottom bar (≤64 dp); messages overlay the board edge | M | Codex | Claude | UX8C | done |
| FIX9 | Sound and music settings + audio service (no files yet; silent until the owner supplies audio) | M | Codex | Claude | — | done |
| FIX10 | Text overflow review on every screen (owner: "overflows are still present everywhere") | M | Codex | Claude | FIX6, FIX8 | done |
| FIX10A | Text overflow: app pages (Welcome, Home, Game page, packs, Result, Level failed, Calendar, Statistics, Settings, dialogs, sheets) | M | Codex | Claude | FIX6, FIX8 | done |
| FIX10B | Text overflow: play screen and every board (header, bottom bar, overlays, pills, chips, labels, hand and pile text) | M | Codex | Claude | FIX6, FIX8 | done |
| ART1 | Import chess pieces (Witgrid charcoal recolour of rhosgfx, CC0) as vector drawables in Chess and Chess Puzzles; add Lilita One as the display font for titles, buttons and big numbers; Credits screen in Settings listing `docs/assets-licences.md` entries | M | Codex | Claude | owner answers 3 Dec | done (compiled and tested 3 Dec) |
| BAN1 | Bottom banner on Home and play (plan 8.1a): slot below the play bar, only after 90 s of foreground uptime, none for Premium, collapses when offline; `banner_min_uptime_sec` config key + policy unit tests; test ad unit IDs only | M | Codex | Claude | plan 8.1a | done (compiled and tested 3 Dec): `BannerPolicy`, `ForegroundUptimeClock` wired in `WitgridApp`, config keys, test ad ID |
| BAN1b | Banner view and slot: adaptive banner from the Next-Gen ads SDK (`TestAdIds.BANNER`) in a bottom slot on Home and play, requested only when `BannerPolicy.shouldRequest` (wait `millisUntilAllowed`), zero height until loaded or offline; needs the compiler to check the SDK API | M | Codex | Claude | BAN1 | done (compiled, tested, and emulator-verified 4 Dec) |
| BAN2 | Play screen reserves the banner height from puzzle start (portrait, online, not Premium) so the board never moves; no play banner in landscape (plan 8.1a) | M | Codex | Claude | BAN1b | done (merged, fixed AdSize.height and BoxWithConstraints scoping, compiled, tested, and emulator-verified 4 Dec) |
| TST1 | Bring the instrumented UI tests up to date (stale UX8/RN1/FIX10 assertions, board-grid text floor 8 sp, reminder dialog at 2.0x font) so the androidTest suite is green | M | Codex | Claude | — | done (TST2 and TST3 finished it: 53 of 53 pass on 5 Dec) |
| ST2 | Sticker restyle and motion: Dots and Boxes, Mancala, Checkers | M | Codex | Claude | ST1 | done (merged, fixed MancalaMotionTest and match-key reset in DotsBoxes/Checkers/Mancala, ExpansionSmokeTest + emulator verified 4 Dec) |
| ST1 | Sticker drawing kit (`ui/style`), shared motion timings, win burst on the result screen. Brief: `docs/handover/briefs/ST1.extra.md` | M | Codex (code only) | Claude | owner 3 Dec | done (compiled and tested 3 Dec) |
| ICN1 | Real icons in place of hand-drawn and glyph icons (play bar, Minesweeper, Crazy Eights, Home daily rows, calendar, chess thumbnails). Brief: `ICN1.extra.md` | M | Codex (code only) | Claude | ICN0 | done (compiled and tested 3 Dec) |
| NM1 | Number Merge sticker tiles and slide, merge and spawn motion. Brief: `NM1.extra.md` | M | Codex (code only) | Claude | ST1 API | done (compiled and tested 3 Dec) |
| NB1 | Nuts and Bolts pseudo-3D look, arc flight, shake and shine. Brief: `NB1.extra.md` | M | Codex (code only) | Claude | ST1 API | done (compiled and tested 3 Dec) |
| CS1 | Colour Sort glass tubes, tilt-and-pour, fill, wobble, cap on completion (showcase). Brief: `CS1.extra.md` | M | Codex (code only) | Claude | ST1 API | done (compiled and tested 3 Dec) |
| UX5D | UX5 leftovers: Welcome page 1 line, pack "cells" lines, "Next: level N" | L | Gemini | Claude | UX5 | done |
| TRK1 | Hearts and Spades: last trick in its own field (UX6I engine fix) | H | Codex | Claude | UX6I | done |
| UX6B | Page fixes: Calendar, Statistics, and Settings | H | Codex | Claude | H12 | done |
| UX6C | Page fixes: Game page, Result, and Level failed | H | Codex | Claude | H12 | done |
| UX6D | Page fixes: Board sizing and navigation | H | Codex | Claude | UX4, H12 | done |
| UX6E | Page fixes: Solo games: symbols, hints, and rules | H | Codex | Claude | H12 | done |
| UX6F | Page fixes: Solo games: board cues and play status | H | Codex | Claude | H12 | done |
| UX6G | Page fixes: Board games: marks and ownership | H | Codex | Claude | UX3B, H12 | done |
| UX6H | Page fixes: Board games: turns and state | H | Codex | Claude | H12 | done |
| UX6I | Page fixes: Card games: trick and seat information | H | Codex | Claude | UX4, H12 | done |
| UX6J | Page fixes: Card games: play controls and piles | H | Codex | Claude | H12 | done |
| H12 | Approve the UX0 findings and the UX5 removal list | Human | — | — | UX0 | done |
| **App translations** |||||||
| LOC1 | Offline language selection | M | Codex | Claude | — | done (compiled and tested 4 Dec; device checks pending) |
| LOC2 | Move remaining player-facing text into translation resources | H | Claude | Codex | LOC1 | done (LOC2A–LOC2D merged, tested, and verified on emulator 4 Dec; LOC3 unblocked) |
| LOC2A | Hint text model in engine core, app resolver, Binary converted as the pattern | H | Codex | Claude | LOC1 | done (compiled and tested 4 Dec) |
| LOC2B | Convert the other 11 technique solvers to translatable hint messages (LOC2A recipe) | H | Codex | Claude | LOC2A | done (task/LOC2B1 merged, fixed, tested, and emulator-verified 4 Dec) |
| LOC2C | Hard-coded UI text into string resources (outside Home, play screen, hints) | M | Codex | Claude | LOC1 | done (compiled, tested, and emulator-verified 4 Dec) |
| LOC2D | Same sweep for Home and the play screen, plus the English-only notice on Word Search and Secret Word | M | Codex | Claude | LOC2C, BAN1b | done (task/LOC2D merged, tested, and emulator-verified 4 Dec; fixed GameViewModel empty-catalog recreation crash) |
| LOC3 | German and Japanese | M | Codex | Claude | LOC2 | done (merged, check_translations 0 problems, bundleRelease + emulator de/ja verified 4 Dec; fluent human review pending before release) |
| LOC4 | French and Korean | M | Codex | Claude | LOC3 | done (values-fr + values-ko including HTP/INT1 strings, check_translations 0 problems, lintDebug + bundleRelease + emulator fr/ko verified 4 Dec; fluent human review pending before release) |
| LOC5 | Spanish and Brazilian Portuguese | M | Codex | Claude | LOC3 | done (values-es + values-pt-rBR including HTP/INT1 strings, check_translations 0 problems, lintDebug + bundleRelease + emulator es/pt-BR verified 4 Dec; fluent review pending before release) |
| H13 | Translate the Play store listing into the six languages | Human | — | — | H0.1 | todo |
| **How to play (owner, 4 Dec 2026, plan 6.6)** |||||||
| HTP1 | How to play sheet: content model, shown once per game, play-screen and game-page entry, Settings reset; content for the 14 launch games | H | Codex | Claude | — | done (merged origin/task/HTP, added @OptIn(ExperimentalMaterial3Api) to HowToPlaySheet, tested & emulator-verified 4 Dec) |
| HTP2 | How to play content for the other 27 games | M | Codex | Claude | HTP1 | done (merged origin/task/HTP, tested & emulator-verified 4 Dec) |
| INT1 | Remove the guided intro levels; Easy level 1 tip for nine logic grids; no New badge | H | Codex | Claude | HTP1 | done (merged origin/task/HTP, updated ArrowsPlayHostTest, validate --all 26,055 puzzles + emulator-verified 4 Dec) |
| HTPL | German, Japanese, French, Korean, Spanish and Brazilian Portuguese for the new How to play and tip strings | M | Claude | — | HTP2, INT1 | done (merged origin/task/HTP + synced LOC4/LOC5; check_translations 0 problems across de, es, fr, ja, ko, pt-rBR) |
| TST2 | androidTest suite green after INT1 (the 17 failures in the PC 2 note of 4 Dec, item 9) | M | Codex | Claude | INT1, TST1 | done (PC 2, b16cdd06 on main; PC 1 branch task/TST2 dropped) |
| HTPT | How to play flow test: the sheet opens by itself once on Pet Crowns, Play closes it, it does not reopen, the info button reopens it (plan 6.6) | L | Claude | — | TST2 | done (PC 2, 5 Dec: passes on API 35 emulator) |
| LOCR | Lead language review of the How to play, tip and Settings strings in all six languages | M | Claude | — | HTPL | done (PC 2, 5 Dec: check_translations 0 problems, lintDebug pass) |
| TST3 | Last 11 androidTest failures after TST2 (digit pads squashed to 0 height, 8 sp floors, reminder dialog, screenshot timeouts) | M | Codex | Claude | TST2 | done (PC 2, 5 Dec: 53 of 53 device tests, unit tests and lint pass) |
| SND1 | Sound effects from Kenney CC0 packs (ten sfx_* cues, keep rule), POUR / CARD_FLIP / LOSE wired, whole-word game names on Home and the match turn bar | M | Claude | — | — | done (PC 2, 7 Dec: unit, lint, 53 device tests) |
| HND1 | Card hands stay visible at 320 dp and 2.0x text: only the table scrolls in Hearts, Spades and Crazy Eights; Spades seat names keep whole words | S | Claude | — | SND1 | done (PC 2, 7 Dec: unit, lint, Hearts, Spades and layout matrix device tests) |
| RVD1 | Reversi in dark theme: the black discs are drawn black on the dark board and cannot be seen (found during store screenshots, 7 Dec) | S | Claude | — | — | done (PC 2, 7 Dec: green felt board in dark theme, ink rim on discs; unit, lint, emulator check) |
| CRW1 | Pet Crowns counter said "pets placed" while the tip, How to play and hints say crowns; now "crowns placed" in all seven languages (found in store shot 06) | S | Claude | — | — | review (branch task/CRW1; PC 2: unit, lint, retake phone shot 06) |
| TAB1 | Tablet and landscape layout: side column capped at 400 dp and centred with the board; card boards keep card-shaped cards and centre; dragged card runs drawn under the finger on centred boards; match header capped; Home 3 or 4 columns on wide windows | M | Claude | — | — | review (branch task/TAB1; PC 2: check, layout matrix tests, tablet emulator check, retake tablet shots) |

---

## App translations

### LOC1 — Offline language selection
**Owns:** `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`, app/…/MainActivity.kt, app/…/nav/, app/…/ui/screens/settings/, app/…/reminder/, `app/src/main/res/xml/` and `app/src/main/res/values*/` for locale configuration, themes and Settings strings.
**Read:** plan 18.
**Do:** Add Settings → Language for Android 7+. Use AppCompat's per-app locale APIs and an AppCompat-compatible activity theme. This card permits the AppCompat dependency. Default to System default and use AppCompat locale persistence on Android 12 and earlier. Use `app/src/main/res/xml/app_locales.xml` as the shared list of released languages for the picker and Android 13+ system settings. Ensure reminder notifications resolve strings with the selected locale, including when the app is closed on older Android versions. Set `android.bundle.language.enableSplit = false`. Enable pseudolocales in debug builds to exercise switching before the first translations ship.
**Done when:** `./gradlew check` and `./gradlew :app:bundleRelease` pass. On API 24 and API 33 or newer, switch locales and return to System default offline, reopen the app and resume a saved puzzle. Verify the Android 13+ system setting updates the app and that reminder text follows the chosen language.

### LOC2 — Move remaining player-facing text into translation resources
**Owns:** app/…/ui/, app/…/games/, app/…/play/, `app/src/main/res/values/` string resources and `engine/` hint message definitions and producers.
**Read:** plan 7.6, 17.5 and 18.
**Do:** Move remaining player-facing text into resources. Convert hints that reach the UI as preformatted English to typed message keys and arguments resolved by the app. Use full phrases with positional placeholders and plurals. Check date and number formatting uses the app locale. Add a shared English-only gameplay notice to the Word Search and Secret Word entry pages. Keep their puzzle content, word assets and banks English.
**Done when:** `./gradlew :engine:test` and `./gradlew check` pass. Use debug pseudolocales to check live hints, rules, accessibility labels and notices. Confirm English hint meaning and board highlights still match the original behavior.

### LOC3 — German and Japanese
**Owns:** `app/src/main/res/values-de/`, `app/src/main/res/values-ja/`, `app/src/main/res/font/` for a Japanese display fallback, `app/src/main/res/xml/app_locales.xml`, and app/…/ui/theme/Type.kt for glyph fallback.
**Read:** plan 17.5 and 18.
**Do:** Translate and review the complete app resource set in German and Japanese. Preserve placeholders and use each language's plural categories. Add a display-font fallback so Japanese headings stay readable. List the reviewed languages in Settings and the Android locale configuration.
**Done when:** `./gradlew check` and `./gradlew :app:bundleRelease` pass. Fluent reviewers check both locales in context. Verify a Play-style bundle install can switch offline, English fallback works for unsupported device languages, text fits at 320 dp and 2.0× font scale (German is the longest), and both word games keep their English content.

### LOC4 — French and Korean
**Owns:** `app/src/main/res/values-fr/`, `app/src/main/res/values-ko/`, `app/src/main/res/font/` for a Korean display fallback, `app/src/main/res/xml/app_locales.xml`, and app/…/ui/theme/Type.kt for glyph fallback.
**Read:** plan 18.
**Do:** Translate and review the complete app resource set in French and Korean, with the LOC3 approach. Add a display-font fallback for Korean headings.
**Done when:** `./gradlew check` and `./gradlew :app:bundleRelease` pass. Apply the LOC3 review and device checks to both locales.

### LOC5 — Spanish and Brazilian Portuguese
**Owns:** `app/src/main/res/values-es/`, `app/src/main/res/values-pt-rBR/`, `app/src/main/res/xml/app_locales.xml`.
**Read:** plan 18.
**Do:** Translate and review the complete app resource set in Spanish and Brazilian Portuguese, with the LOC3 approach. Use neutral Latin American Spanish wording.
**Done when:** `./gradlew check` and `./gradlew :app:bundleRelease` pass. Apply the LOC3 review and device checks to both locales.

---

## How to play (owner, 4 Dec 2026)

The owner replaced the guided intro levels with one How to play sheet per game (plan 6.6). HTP1, HTP2 and INT1 run in this order on one branch, `task/HTP`.

### HTP1 — How to play sheet
**Owns:** new `app/.../ui/howtoplay/`, `app/.../ui/screens/play/PlayScreen.kt`, `PlayScreenLayout.kt`, `MatchPlayScreen.kt`, `app/.../ui/screens/game/GameScreen.kt`, `MatchPacksScreen.kt`, `app/.../nav/WitgridNavigation.kt`, `app/.../data/settings/` (seen set), `SettingsScreen.kt`, `res/values/strings.xml` and the new `strings_howtoplay.xml`.
**Read:** plan 6.6, 8.1a.
**Do:** A `HowToPlay` content model (header motif, goal line, 2–5 step strings, optional family line) kept in one content registry in `ui/howtoplay/` keyed by game id. One sheet composable used by the play-screen info button, the game-page info button and the match pack page; it replaces `GameRulesSheet` and the play rules sheet. Show it once automatically on the first level start of a game (per-game seen set in player data, the `RECORDED_MATCH_COMPLETIONS` pattern); the timer does not run while it is open. Settings gets "Show How to play again" (clears the set). Write the content for the 14 launch games; the other 27 fall back to their current `play_rules_<id>` paragraph until HTP2.
**Done when:** `./gradlew check` passes. JVM tests for the seen policy, the model (every launch game has a goal and 2–5 steps) and the settings reset.

### HTP2 — How to play content for 27 games
**Owns:** `ui/howtoplay/` (content registry), `strings_howtoplay.xml`, and removal of `play_rules_<id>` (strings in every locale, `playRulesResource`, `MatchGameModule.rulesResourceId` and its overrides).
**Read:** plan 6.6, the HTP1 model, each game's `play_rules_<id>` and its section in plan 12 or 17.
**Do:** Content for every remaining game. Remove the fallback and the now unused `play_rules_<id>` strings in every locale.
**Done when:** `./gradlew check` passes; the model test covers all 41 games.

### INT1 — Remove the guided intro levels
**Owns:** `GameModule.kt`, `PlayGameModule.kt`, `MatchGameModule.kt`, every `games/<id>/Intro.kt` and `*GameModule.kt` intro line, `app/src/main/assets/bank/*-intro.txt`, `bankgen/` intro handling, `data/progress/EndlessProgress.kt`, `ui/screens/play/IntroSpotlight.kt`, the play, result, game, home and stats screens where they branch on `isIntro`, the matching tests, and `intro_coach_<id>` strings in every locale.
**Read:** plan 6.6; `docs/SESSION_HANDOFF.md` (intro map in the HTP brief).
**Do:** Delete the intro levels, `GameIntro`, the intro assets and bankgen's intro file type. Replace `LevelRef.introCoachLineResourceId` and `isIntro` with a `firstLevelTipResourceId` that only Easy level 1 of the nine games in plan 6.6 sets; keep the first-move spotlight for those. Every intro-only branch goes (labels show "Level 1"). Remove the Home New badge and its strings. Old intro progress rows stay in the database and are ignored. Update plan-count docs only through the handoff note.
**Done when:** `./gradlew check` and `./gradlew :bankgen:run --args="validate --all"` pass; no `isIntro`, `GameIntro` or `intro_coach_` remains.

### HTPL — German and Japanese for HTP and INT1 strings
**Owns:** `res/values-de/`, `res/values-ja/`.
**Do:** Translate the new strings with the LOC3 brief; `scripts/check_translations.py de ja` reports 0 problems.

### TST2 — androidTest suite green
**Owns:** `app/src/androidTest/`, plus a production fix only where a test finds a real bug (explain it in the handoff).
**Read:** `docs/SESSION_HANDOFF.md` item 9 (PC 2, 4 Dec).
**Do:** Update the intro-based tests to the How to play flow, fix the highlight and swipe assertions, and resolve the font-floor layout failures (fix the layout, or change the assertion when the spec allows it).
**Done when:** `./gradlew connectedDebugAndroidTest` is green on PC 2 (the three harness tests may be skipped with a reason).

### TST3 — last androidTest failures
**Owns:** `app/src/androidTest/`, plus a production layout fix where a test finds a real bug (explain it in the handoff).
**Read:** plan 6.6 and the FIX10 notes; `FittedBoardText` and the digit pad code used by Sudoku, Towers (skyscrapers) and Futoshiki.
**Facts (PC 2, 5 Dec, emulator API 35, main at 2baa4ff3):** 42 of 53 device tests pass. The 11 failures:
1. `PlayLayoutMatrixTest.everyGameFitsPhoneSizesThemesAndFontScales`: Futoshiki digit pad labels ("1", "6 left") have height 0 at 360 x 780, font scale 1.0 and 1.3. Real bug: the digit pad keys are squashed.
2. `PlayLayoutMatrixTest.everyGameFitsLandscapeAtShortScreenWithLargeFont`: "1 respects its 8.0.sp text floor".
3. `SudokuBoardLayoutTest.nineDigitPadShowsEveryRemainingCountAtDoubleFontScale` and `SkyscrapersBoardLayoutTest.sevenDigitPadShowsEveryRemainingCountAtDoubleFontScale`: "Key 1 must show the full count".
4. `SkyscrapersBoardLayoutTest.constrainedBoardKeepsTheDigitPadAndModeControlsVisibleAtLargeFontScale`: assertFalse failed ("4").
5. `NonogramBoardTest.denseExpertCluesFitTheirCellsWithLargeSystemText`: "Grid clue 1 must respect the 8 sp readability floor".
6. `MosaicBoardTest.expertFitsAboveBothControlsAndSupportsDragAndZoomInLargeTextPortrait`: "Row 1, column 15, empty" is not displayed.
7. `UtilityScreensTest.reminderDialogScrollsAtSystemFontScaleAndKeepsCloseVisible` (assertTrue) and `captureFiveScreensInLightDarkAndLargeText` ("no parent layout with a Scroll SemanticsAction").
8. `BoardVisualsTest.markedBoardsInBothThemes` (10 s timeout) and `ScreenshotCaptureTest.capturesScreenProfile` (30 s timeout).
**Round 2 (PC 2, 5 Dec, after commit on task/TST3):** 48 of 53 pass. Five still fail:
1. `PlayLayoutMatrixTest.everyGameFitsLandscapeAtShortScreenWithLargeFont`: Sudoku at 840 x 360, font scale 1.3: keypad labels ("7", "9 left") have height 0. The Sudoku keypad gets no height in short landscape, the same fault as Futoshiki in round 1.
2. `SudokuBoardLayoutTest.nineDigitPadShowsEveryRemainingCountAtDoubleFontScale` and `SkyscrapersBoardLayoutTest.sevenDigitPadShowsEveryRemainingCountAtDoubleFontScale`: "Key 1 must show the full count" (`hasVisualOverflow`). Check the vertical space too, not only the width.
3. `SkyscrapersBoardLayoutTest.constrainedBoardKeepsTheDigitPadAndModeControlsVisibleAtLargeFontScale`: "Size 4 label 4 must fit".
4. `NonogramBoardTest.denseExpertCluesFitTheirCellsWithLargeSystemText`: "Clue 1 must fit its allocated cell: size=27 x 51, font=8.0.sp, height=51.0, width=41.0" (the text is taller than its cell).
Also: round 1 changed the keypad digit in `SudokuKeypadLabels` from `NumberStyles.keypadDigit` (18 sp) to `regionLabel` (12 sp). Restore `keypadDigit`; the digit is the main label of the key. Keys may grow taller than 48 dp to fit.

**Do:** Fix the digit pad so each key keeps a readable height and shows its full count (items 1 to 4). For the other items, fix the layout, or change the assertion only when it is stale against the current spec (FittedBoardText has an 11 sp floor for board text; grid clues may use the 8 sp floor). Say for each item which one you did and why.
**Done when:** `./gradlew :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest` pass and `connectedDebugAndroidTest` is green on PC 2 (the lead runs the device tests).

---
## UX pass — owner feedback (1 Dec 2026)

The owner tested the build of 1 Dec 2026 on a phone (CPH2767, Android 17). Feedback, in the owner's words: the UI is not optimal; font sizes need to be checked everywhere; do not group games by type; in Dots and Boxes the computer turn finished in 0.1 s and looked like a flicker or glitch, and it was not clear which entries were the computer's and which the player's; every page needs a UI and UX review; pages show unnecessary details and data; do not mention that ads come only after a level.

**Owner decisions (1 Dec 2026):** games on Home in one fixed order (no type groups); a computer turn shows a short thinking pause, then the move with a highlight, and a clear bar says whose turn it is; only the "between levels" ad claims go (the "Watch an ad to…" buttons and "Remove ads" on the premium offer stay).

Rules for every UX card: change only what the card names; user-visible text in `strings.xml`; no ad during a puzzle (AGENTS.md rule 1 still holds, only the wording about it goes); test at font scale 1.0 and 2.0 and at 320 dp and 411 dp widths; light and dark theme. `docs/reports/audit-expansion.md` (37 major, 25 minor defects in the 25 expansion games) feeds UX6.

### UX0 — UI and UX audit of every page
Tier M · Lead with the owner. Uses the phone over adb (screenshots with `adb exec-out screencap -p`); no install unless the owner asks.
**Do:** For every page — Welcome, Home, Game (pack list), Play for each game family (grid, play, match), Result, Level failed, Calendar, Statistics, Settings, Match packs — take screenshots at font scale 1.0 and 2.0, light and dark. For each page list: layout problems (crowding, clipping, alignment, spacing, tap targets under 48 dp), text problems (sizes, hierarchy, wording), flow problems (unclear next step, dead ends, extra taps), and every detail or number that does not help the player (UX5). Mark each finding blocker / major / minor. Merge in the relevant findings of `docs/reports/audit-expansion.md`.
**Output:** `docs/reports/audit-ui.md` with one section per page and screenshots under `docs/reports/audit-ui/`. The owner approves it (H12) before UX4 to UX6 start.

### UX1 — Ad wording: drop the "between levels" claims
Tier L. **Owns:** `app/src/main/res/values/strings.xml`, the Welcome and Home premium UI that shows these strings, their tests.
**Do:** Remove `welcome_ads_title` / `welcome_ads_body` ("Ads only between levels. An ad never interrupts a puzzle. Premium removes the ads.") and the Welcome page or point that shows them; change `home_premium_subtitle` ("No ads between levels. Unlimited hints.") to a line without the ad claim (for example "Unlimited hints, checks and continues."). Search all strings, the store text drafts and screenshots captions for "between levels", "never interrupts" and similar claims, and list any you find in the handoff. Keep "Watch an ad to…" buttons and the premium "Remove ads" offer. Update tests that read these strings.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass.

### UX2 — Home: one game list in a fixed order, no type groups
Tier M. **Owns:** `app/…/ui/screens/home/**`, `app/…/games/GameCategory.kt` users on Home, Home strings, their tests.
**Do:** Show all games in one grid with no section headers (`HomeCategorySection`, `home_category_*`). Order: one fixed list kept in one place (a constant list of game ids), starting with the launch catalog in today's order, then Wave 1, Wave 2 and Wave 3 in registry order. The owner can reorder it later by editing that list. Keep Continue and daily entries as they are. Remove the category strings if nothing else uses them; keep `GameCategory` if other code needs it. Test: the Home state lists every registered game exactly once, in the fixed order, with no sections.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass.

### UX3 — Computer turn: thinking pause, move highlight, clear turn bar
Tier H. **Owns:** `app/…/ui/screens/play/MatchPlayScreen.kt`, `app/…/play/MatchController.kt` (pacing only), the shared match UI, `strings_match.xml`, each Family C board's highlight hook, their tests. Do not change engines or AI.
**Now:** `MatchPlayScreen` calls `playComputerAction` as soon as the state revision changes, so a computer move lands in about 0.1 s and the only label is "Computer turn".
**Do:**
1. Pacing: before each computer action show "Computer is thinking…" for a fixed pause (about 700 ms; one constant; 0 in tests), then apply the move. Several computer moves in a row (card games, Ludo, a Dots and Boxes chain) each get the pause, so the player can follow them. Input stays locked during a computer turn. Pause and resume must not skip or repeat a move.
2. Highlight: after a computer move, mark what changed (the line, cell, card or piece) for about 1 s, with a shape or outline, not colour only. Use the move the controller just applied; each Family C board draws it.
3. Turn bar: always show whose turn it is ("Your turn" / "Computer's turn"), with each side's colour or symbol next to its name and the score per side where the game has one. In Dots and Boxes, lines and boxes of each side must be told apart by colour and pattern or letter, with a legend.
4. TalkBack announces the computer move.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass; tests cover the pause, a chain of computer moves, pause and resume during the pause, and the turn bar text.

### UX4 — Type scale: one set of font sizes, checked at every font scale
Tier M. **Needs:** UX0. **Owns:** `app/…/ui/theme/Type.kt`, `Spacing.kt`, and the font sizes in screens and boards.
**Now:** `Type.kt` has a type scale, but 28 hand-set `.sp` sizes sit in 14 files (most game boards, `PlayScreenLayout.kt`, `Spacing.kt`).
**Do:** Define the roles the app needs (screen title, section title, body, label, caption, number on a board cell) in `Type.kt`. Replace hand-set sizes in screens with these roles. Board glyphs size from the cell (in px, with a readable minimum and `maxLines = 1`) so they never clip at font scale 2.0. Fix the sizes UX0 lists. Add a test or a preview set at font scale 1.0, 1.3 and 2.0 for each page.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass; no `.sp` literal is left outside `Type.kt` except cell-sized board glyphs, each with a comment.

### UX5 — Remove unnecessary details and data
Tier M. **Needs:** UX0 and the owner's approved list (H12).
**List:** `docs/reports/ux5-removal-list.md` (prepared 1 Dec 2026; the owner ticks Remove or Keep).
**Do:** Remove or hide each item ticked Remove on that list. Do not remove anything the owner did not approve. Update tests.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass.

### FIX10A, FIX10B — Text overflow on every screen (3 Dec 2026)
Tier M. Owner (2 Dec phone pass): "overflows are still present everywhere". The owner's phone is 363 dp wide, font scale 1.15, dark theme.
**FIX10A owns:** `app/src/main/kotlin/com/datathecodie/witgrid/ui/**` except `ui/screens/play/**` and `ui/board/**`; `app/src/main/res/values/strings*.xml` only to shorten a text (keep the meaning; no new claims); tests beside the changed code.
**FIX10B owns:** `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/**`, `ui/board/**`, `games/**` (Compose files only: no rules, no engine), the same strings rule, tests beside the changed code.
**Do:**
1. Read every Composable in your area. List each `Text` (and drawn text) that can overflow, clip, overlap or be cut with an ellipsis that hides the meaning, at widths 320, 363 and 411 dp and font scales 1.0, 1.15, 1.3 and 2.0, in both themes, with the longest real value (12-letter words, 4-digit scores, "Level 9999", the longest game name and pack name, the longest translation-free string we have).
2. Fix each one with the smallest change that keeps the design: let text wrap (`maxLines` 2 where a label can grow), `Modifier.weight` instead of a fixed width, `heightIn(min = …)` instead of a fixed height for anything that holds text, `FlowRow` for chip rows, scroll for a long page, a shorter string. Text drawn on a Canvas is sized from its box (measure it; never a fixed sp in a fixed dp box). Single-line labels that must stay on one line use `autoSize`-like fitting through the shared helper if one exists (search `ui/theme` and `ui/components` first); do not add a library.
3. Touch targets stay at least 48 dp (44 dp where a card already allows it). Do not change layout structure, colours or behaviour beyond the fix.
4. Write the list from step 1 in your handoff: file:line, what overflowed, the fix. Mark anything you did not fix and why.
5. Add or extend JVM tests where logic decides a layout (for example a column count or a label choice). Do not add screenshot libraries.
**Done when:** the lead's `:app:testDebugUnitTest :app:lintDebug :app:compileDebugAndroidTestKotlin` pass and the lead's check on the phone sizes finds no overflow.

### UX5D — UX5 leftovers (3 Dec 2026)
Tier L. **Owns:** `ui/screens/welcome/**` (or wherever `welcome_offline_body` is used), `ui/screens/game/**`, `ui/screens/match/**` or the Match packs screen, `app/src/main/res/values/strings.xml`, `strings_packs.xml`, their tests. Owner approved items 1, 7 and 8 of `docs/reports/ux5-removal-list.md` as written:
1. Welcome page 1: replace `welcome_offline_body` with one short line, for example "Over 40 games. Play anywhere, no connection needed." If the string or page is already gone, say so.
7. Game page packs: replace "N cells" / "N to M cells" with the board size ("8 × 8", "8 × 8 to 12 × 12") where the pack has a fixed grid, otherwise remove the line. Remove strings that are no longer used.
8. Game page and Match packs: "Next: level N" becomes "Level N"; a pack not started yet shows nothing.
**Done when:** the lead's `:app:testDebugUnitTest :app:lintDebug` pass.

### WSC + HMC — Register Word Search and Secret Word (3 Dec 2026)
Tier M. One agent, task name WSC. The boards and game files are merged (WSA, HMA). Use the merge of `task/XC2` as the pattern (`git show --stat` of that merge, then read its files) and `docs/handover/HANDOVER.md` step 3.
**Owns:** the shared registration files: `games/GameRegistry.kt` or `PlayRegistry`, `games/GameNames.kt`, `ui/preview/GameArt.kt`, `ui/screens/failed/ContinueCopy.kt`, `ui/screens/play/ActionHints.kt`, `ConfigKeys` and its defaults, `INTERSTITIAL_GAME_IDS`, the tall-board and zoom sets in `ui/screens/play/**`, pack labels in `strings_packs.xml`, `Local*BoardOptions` providers, `app/src/main/assets/bank/wordsearch-intro.txt` and `hangman-intro.txt`, `RegisteredGamesTest` and other registry tests, `docs/reports/name-check-expansion.md`.
**Do:** register both games everywhere the other 39 games are registered (search for `"yatzy"` and `YatzyGameModule` to find every place). Hints: Word Search `Select` marks its first and last cell; Secret Word `Guess` marks key index A = 0 to Z = 25 (the board reads `LocalBoardHighlightCells`). Both boards need the tall board slot. Interstitial interval 2 (lead value, as the agents used; plan 17.5 has none). Intro levels `WS-INTRO-01` and `HM-INTRO-01`: hand-made easy levels that are not in the bank, in the bank line format, valid for the validator (Word Search: only words of the playable list, no blocked word in the filler; Secret Word: a common 4-letter word). Home order: they are already in `HOME_GAME_IDS`; remove the test skip for them.
**Done when:** the lead's `:app:testDebugUnitTest :app:lintDebug` and `:bankgen:run --args="validate --all"` pass.

### AID2 — Dominoes: same search, faster (3 Dec 2026)
Tier H. **Owns:** `engine/…/dominoes/DominoesAi.kt`, new files in `engine/…/dominoes/`, tests in `engine/…/dominoes/`. Do not edit `engine/ai/**`.
The first try (branch `task/AID`, rule policies and a new search) was fast but lost strength: 53, 50, 57 of 100 (limit: more than 60). The current AI on `main` passes (74, 63, 61) but its slowest Expert move is 810 ms on the PC; a phone is slower.
**Do:** keep the same algorithm and the same strength. Write a Dominoes-only copy of the determinised Monte Carlo loop that `DominoesAi` uses now (`engine/ai/DeterminisedMonteCarlo.kt`), with the same budgets (`AiStrength.forPack`), the same weak-move rule, the same estimate and the same random-number use, but a cheap state: bit masks for hands and boneyard, two open-end pips, counts, no list copies and no `validate` call inside a playout. If you keep the random sequence exactly, the moves are the same as now: add a test that compares the new and the old chooser on 200 positions from seeded matches (the old chooser stays available in the test through the shared class). If an exact match is not possible, say why in the handoff.
**Done when:** the lead's harness gives more than 60 for each pair and the slowest Expert move is under 200 ms on the PC.

### TRK1 — Hearts and Spades: last trick in its own field (3 Dec 2026)
Tier H. **Owns:** `engine/…/hearts/**`, `engine/…/spades/**` (main and test), `app/…/games/hearts/**`, `app/…/games/spades/**` and their tests.
UX6I kept the finished four-card trick in the current-trick field (`HeartsState.trick`, `SpadesState.currentTrick`) so the board can show the winning card. That broke 6 rule tests (`HeartsMatchSpecTest`, `SpadesEngineTest`, `SpadesBiddingAndPlaySpecTest`; the full gate of 3 Dec shows them) and it misleads the AI: at a new lead the AI reads the old trick (Hearts `PlayPolicy.leadSuit`, Hearts `estimate` adds the old trick's points a second time, `determinise` void seats; Spades `TrickPolicy`, `effectiveVoidSuits`).
**Do:**
1. Restore the rule meaning: the current-trick field holds only the cards of the trick in play (0 to 3 cards; empty at a lead), as before UX6I (`git show cb2f98da -- engine` shows the change).
2. Add a separate field for display, `lastTrick` (the four cards of the last completed trick, empty before the first one and after a new deal starts, or kept until the next card is played: keep what UX6I showed on the board). The engine sets it when a trick completes. Rules, legal actions, scoring and the AI never read it.
3. State codecs: new version that writes `lastTrick`; decode the previous versions too (a saved state of the UX6I version with a four-card trick becomes `lastTrick` with an empty current trick). Keep every validation from before UX6I for the current trick, and validate `lastTrick` (4 cards, one per seat, in seat order from its leader, no card also in a hand or in the current trick).
4. Boards: show `lastTrick` where UX6I showed the full trick, with the same look. Board input tests update.
5. Tests: the failing rule tests pass unchanged (do not edit the spec tests in `spec/`); add codec tests for both versions; add an AI test that a lead after a completed trick gives the same move as the same position with `lastTrick` empty.
**Done when:** the lead's `:engine:test --tests "*hearts*" --tests "*spades*"`, the Hearts and Spades strength harnesses and `:app:testDebugUnitTest --tests "*games.hearts*" --tests "*games.spades*"` pass.

### UX6 — Page fixes from the audits
Tier H. Split into ten batches UX6A to UX6J (1 Dec 2026): the findings, owned files and order are in `docs/reports/ux6-batches.md`. Each batch is one card; findings marked "Decision? yes" wait for the owner (H12).
**Do:** Fix the approved blocker and major findings of `docs/reports/audit-ui.md` and `docs/reports/audit-expansion.md` for the batch's pages. Check each finding in the code first.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass for each batch; screenshots before and after in the handoff.

### UX3B — Computer move highlight on each board; Dots and Boxes line owners
Tier H. **Needs:** UX3 merged. **Owns:** each Family C board in `app/…/games/<game>/`, `engine/…/dotsboxes/**` (state, rules, codec), their tests.
**Why:** UX3 added the pause, the turn bar and a move announcement, but only Dots and Boxes marks the changed line; the other 13 boards flash a border around the whole board, which does not show what changed. Dots and Boxes cannot colour lines by player: the engine does not record who drew each line.
**Do:**
1. Each Family C board overrides `BoardWithHighlight` (or an equivalent hook) to mark exactly what the computer changed for about 1 s: the cell, piece path, pit, card played, domino, token, or shot. Use an outline or shape, not colour only. Remove the whole-board border fallback once every board has its own.
2. Dots and Boxes: store the owner of each drawn line in the engine state (new state codec version; the old version still decodes, with owner unknown drawn as neutral). Draw each side's lines and boxes in that side's colour plus a pattern or letter, and show a small legend ("You" / "Computer") next to the score.
**Done when:** `./gradlew :engine:test :app:testDebugUnitTest :app:lintDebug` pass; a test per board shows the highlight for a computer move; Dots and Boxes codec tests cover the old and new versions.

### H12 — Approve the UX0 findings and the UX5 removal list (Human)
Read `docs/reports/audit-ui.md`. Mark each finding fix / skip, and tick the details to remove for UX5.

---

## Launch (remaining)

Plan section 11. These v1 cards are copied without change.

### H0.1 — Accounts, legal, website (Human)
Plan: 11 (phase 0), 8.7, 15.
- [ ] Search Google and the Play Store for "Witgrid". Record the date and any game or app with the same or a very similar name.
- [ ] Open the Play Console account. Complete developer verification. Check which personal details Play shows.
- [ ] Open the AdMob account. Do **not** create live ad units in code yet.
- [x] Make the developer website: privacy policy page and `app-ads.txt`.
**Done when:** The Google and Play Store name search is dated and recorded; Play Console and AdMob accounts are verified; the public HTTPS privacy policy and `app-ads.txt` URLs are live. Send the public privacy-policy URL and support email to the lead so the app setting and store drafts can be finalized. Record public URLs and account status, never credentials.
**Lead progress note (17 Nov 2026):** The privacy policy at `https://datathecodie.com/witgrid/privacy-policy.html` and `https://datathecodie.com/app-ads.txt` are live and were verified on 17 Nov; the policy matches the committed page and the Settings URL.

**Lead progress note (18 Nov 2026):** An initial USPTO Wordmark query for "Witgrid" returned 0 records on the [official Trademark Search](https://tmsearch.uspto.gov/search/) with all statuses included.

**Owner decision (18 Nov 2026):** No formal trademark check (USPTO, EUIPO, UKIPO) is required. A Google and Play Store search for the name is enough. The GDD section 7 export is dropped: no Witgrid source exists, and `DEVELOPMENT_PLAN.md` is the source of truth. Still open: the name search, Play Console verification and AdMob account.

**Lead progress note (7 Dec 2026):** Name search done. A Google web search for "Witgrid" and a search for a Witgrid puzzle game on Google Play found no app or game with that name. Nearest names: WidgetGrid (iOS widget app, different category), the Play developer "Witaps", and the puzzle games Witty Ways and Quiet Grid. None conflicts. The owner should still type "Witgrid" into the Play Store app once, because web search does not index every listing. The privacy policy now describes the bottom banner (plan 8.1a); the live page matches `docs/privacy-policy.html` (verified 7 Dec 2026). Live `app-ads.txt` lists publisher `pub-2679539736200885`, which matches the AdMob account that holds the Witgrid app (checked 7 Dec 2026). AdMob app and the interstitial, rewarded and banner units exist; their IDs live outside the repository. Still open: Play Console verification and the AdMob account.

### H1 — Hand-test the bank (Human)
**Owns:** `docs/reports/bank-hand-test.md`.
**Do:** Solve 20 puzzles for each of the four games in each of the four packs (320 solves) using the first app build. Record puzzle ID, elapsed time, whether a guess was needed, and any grade or clue issue. Give issue details to the lead for bug-card creation; do not edit `docs/TASKS.md` directly.
**Done when:** The report has 20 records for every game/pack pair; the lead creates a bug card for every issue found before H1 closes. If no issues were found, record that explicitly.
**Lead prep note (17 Nov 2026):** The log is prefilled with the first 20 regular bank IDs in app order for each game/pack pair (320 IDs total). H1 remains ready until the human records all solves and any issues.

### H4 — Firebase project, AdMob units, licence tester (Human)
Needs only the verified Play Console and AdMob accounts from H0.1. The name search does not block H4 (owner decision, 18 Nov 2026). Do the licence tester and Premium product first: they unblock M6.
- [ ] Create the Firebase project, register this Android app, and enable Analytics, Crashlytics, and Remote Config. Put `google-services.json` in `app/` locally (it is git-ignored).
- [ ] Create the AdMob app and ad units. Store the IDs in `~/.gradle/gradle.properties`, not in the repo.
- [ ] Configure and publish the required UMP consent message(s) in AdMob. S3 verifies the in-app flow after wiring the owner app ID; keep Google test app and ad unit IDs in test builds.
- [ ] Create the one-time non-consumable Play product `witgrid_premium_lifetime` at $7.99 and add your Google account as a Play licence tester.
**Done when:** Firebase is registered for this Android app and its local config remains uncommitted; AdMob has the app, interstitial/rewarded units, and published consent messages; the Play product exists at the planned price and the licence tester is enabled. Keep Google test ad IDs in all debug and closed-test builds; production IDs stay outside the repository.

### M6 — Premium purchase and restore
Tier H · Build Claude (`builder`) · Review Codex
Plan: 8.5.
**Owns:** `app/…/billing/**`, `app/…/ads/flow/**`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/settings/SettingsScreen.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/HomeScreen.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/game/GameScreen.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/failed/LevelFailedScreen.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/calendar/CalendarScreen.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/nav/WitgridNavigation.kt`, `app/src/main/res/values/strings.xml`.
**Do:** `BillingService` interface, real and fake. Add Google Play Billing Library 9.1.0 as the only new library for this card. Implement one non-consumable product with ID `witgrid_premium_lifetime`; show its localized Play price. Acknowledge completed purchases. Keep the local flag working offline and re-check owned purchases when connected. Restore in Settings. Handle pending purchases without granting Premium early. Make the Premium offer actionable from Home, Settings, unavailable rewarded offers, failed-level Continue, and streak repair. H4 creates the Play product at the plan's $7.99 price and supplies the licence tester.
**Done when:** `./gradlew check` passes. The lead buys and restores with a licence-test account.
  **Lead status note (17 Nov 2026):** Code and review are complete. Waiting on H4's Play product and licence tester for the required device purchase and restore check.

### M7 — Analytics, Crashlytics, Remote Config
Tier M · Build Codex (`gpt-6.1-sol`) · Review Claude
Plan: 8.6, 10.
**Owns:** `app/…/analytics/**`, `app/…/play/**`, `app/…/nav/WitgridNavigation.kt`, `app/…/ui/screens/home/**`, `app/…/ui/screens/play/**`, `app/…/ui/screens/result/**`, `app/…/ui/screens/failed/**`, `app/…/ui/screens/calendar/**`, `app/…/ui/screens/settings/**`, `app/…/ads/flow/**`, `app/…/billing/**`, `app/…/domain/daily/**`, `app/…/MainActivity.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/data/settings/PlayerData.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/data/settings/PlayerDataRepository.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/data/settings/DataStorePlayerDataRepository.kt`, `app/src/main/res/values/strings.xml`, `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`.
**Do:** `Analytics` interface with Firebase and fake implementations. Instrument every event in plan 10 at its source. Analytics and Crashlytics are disabled by default; enable them only after explicit Settings opt-in and disable them when consent is withdrawn. This is separate from UMP ad consent. Remote Config bound to `Config` from M1, in-app defaults first. The build works when `google-services.json` is missing (CI and agents): use the fake.
**Done when:** `./gradlew check` passes in CI without `google-services.json`.

### S3 — Release build configuration
Tier M · Build Codex (`gpt-6.1-sol`) · Review Claude
**Owns:** release parts of `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/com/datathecodie/witgrid/ads/GoogleAdService.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/ads/TestAdIds.kt`.
**Do:** R8 on, rules for Room, Billing, Ads, Firebase. Version code scheme. Gradle may consume owner-provided `keystore.properties` if present; agents must never open, print or commit signing files or values. Debug and closed-test builds always use Google's test ad IDs; live IDs activate only for production builds from Gradle properties outside the repo.
**Done when:** `./gradlew :app:bundleRelease` builds an unsigned bundle when no keystore is present.
  **Lead scope clarification (17 Nov 2026):** Manifest and ad-service files are included so S3 can implement the required test-versus-production ID selection within its Owns boundary.
  **Lead status note (17 Nov 2026):** Release signing activates only when all four owner signing properties are nonblank; R8 and resource shrinking are enabled. `:app:bundleRelease` succeeds unsigned with blank signing overrides, `jarsigner -verify` confirms it is unsigned, and `check` passes. GPT-6.1-Sol review found no remaining signing-config blocker. S3 remains open: production-only ad IDs, M7 Firebase rules, H4 consent verification, and M6/M7 dependencies remain.

### H5 — Art, keystore, closed test, production access (Human)
Plan: 11 phase 5, 4 (art).
**Lead progress note (17 Nov 2026):** Launcher/Play icon and 1024×500 feature-graphic drafts are committed. The graphic uses first Easy puzzle examples from the committed bank; GPT-6.1-Sol found no visual/spec blockers. Human artwork/screenshot approval, keystore, closed-test upload, and production-access steps remain.
- [ ] App icon, feature graphic, final screenshots (agents may draft; you approve).
- [ ] Create the upload keystore. Back it up outside the PC.
- [ ] Upload to the closed test track. 12+ testers for 14 days.
- [ ] Make bug cards from tester reports.
- [ ] Data safety, content rating, target audience, ads declaration. Apply for production.

### H7 — Hand-test the launch catalog (Human)
**Owns:** `docs/reports/catalog-hand-test.md`.
**Do:** For each of the 10 new games, solve 5 puzzles in each of the 4 packs (200 solves), plus 2 daily puzzles each. Record puzzle ID, time, whether a guess was needed (Family A) or the level was winnable (Family B), and any issue. Give issue details to the lead.
**Done when:** The report has 20 records for every new game, and the lead has a bug card for each issue. H6 waits for H7.

### H6 — Live ad units, staged rollout, weekly review (Human)
Plan: 11 phase 6, 3.


### RN1 — Display renames
Tier L · Build Claude (lead)
Plan: 12, 13.
**Done (27 Nov 2026):** `game_path` Number Link, `game_klondike` Solitaire, `game_tactics` Chess Puzzles, `game_skyscrapers` Towers, plus copy that names those games. Engine ids, packages, bank files and config keys unchanged. Colour Sort keeps its name; "water sort" is a store keyword only.

---

## Expansion foundations

Plan 17.2. F4 must merge before the first Wave 1 xC card registers a game.

### CSF — Colour Sort hints: shortest-win search and search limit
Tier M · Build Gemini · Review Claude
Plan: 12.2, 14 ("Hints that never finish").
**Owns:** `engine/src/main/kotlin/com/datathecodie/witgrid/engine/coloursort/ColourSortSolver.kt`, `ColourSortEngine.kt` (`hintAction` only), `engine/src/test/kotlin/com/datathecodie/witgrid/engine/coloursort/ColourSortEngineTest.kt`.
**Do:** `max(boundaries, spread)` is not admissible, because a won level can have one colour in several tubes. Use `boundaries` only for the shortest-win search. Tell "unsolvable" and "limit reached" apart. On a limit, use a second bounded greedy search that returns a verified winning path; `isWinnable` and hints use it too. Remove the mutable global counters; return the explored count in a result. Follow `nutsbolts/NutsBoltsSolver.kt`, but do not import from it. Do not change rules, generator, codec or bank files.
**Done when:** A test compares the solution length with a plain breadth-first search (full legal move set) on at least 100 small seeded boards, with split-colour boards. A test covers the limit path. Same seed still gives the same levels. `./gradlew :engine:test` and `./gradlew :bankgen:run --args="validate --all"` pass with no bank change.

### MIF — Minesweeper solver: safety check, soundness test, file split
Tier M · Build Gemini · Review Claude
Plan: 17.3 (Minesweeper), 7.3.
**Owns:** `engine/…/minesweeper/**` and its tests.
**Do:** (1) In `solveFromState`, `check` that a deduced safe cell is not a mine. (2) Add a test that compares `deduceVisible` at each tier with enumeration of every mine layout on small boards from `SplitMix64` seeds: each safe cell and each mine cell must hold in every consistent layout. Also cover the bounded-probe and local-cluster paths. To reach them on small boards, pass the limits as internal parameters whose defaults are the current values. (3) Split `MinesweeperSolver.kt` into small files (AGENTS.md section 6) with no behaviour change. (4) Name the pack and the attempt count in the generator error.
**Done when:** `./gradlew :engine:test` passes. Seed 1 gives the same 10 levels in each pack as before the split (pin them in a test first).

### F4 — Home at scale: category sections
Tier M · Build Codex · Review Claude
Plan: 17.2, 4, 4.1, 9.
**Owns:** `app/…/ui/screens/home/**`, `app/…/games/GameModule.kt`, `app/…/games/PlayGameModule.kt`, `app/…/games/GameRegistry.kt` (category field only), `app/src/main/res/values/strings.xml` (new keys only), their tests.
**Do:** Add `category` to each game module: Logic, Sort and Move, Cards, Board, Word. Set it for the 14 launch games (Colour Sort, Arrows: Sort and Move; Solitaire: Cards; the rest: Logic). Home shows one titled section for each category that has a game, each a 2-column grid of the existing game cards, in registry order. Hide an empty category. No count in any text. Today's puzzles card stays first.
**Done when:** `./gradlew :app:testDebugUnitTest` passes. A unit test shows that an empty category is hidden and that every registered game is in exactly one section.

### F1 — Card kit out of Klondike
Tier M · Build Codex · Review Claude
Plan: 17.2, 12.5.
**Owns:** new `engine/…/cards/**`, new `app/…/games/cards/**`, `engine/…/klondike/**`, `app/…/games/klondike/**`, their tests.
**Do:** Move `Card`, `Suit`, `Rank`, deck build and `SplitMix64` shuffle to `engine/…/cards/`. Move the code-drawn card face and back, pile layout, run drag-and-drop and the fly-to-pile animation to `app/…/games/cards/`. Klondike uses the kit. The deck shuffle must give the same order as today for the same seed, so the Klondike bank stays valid.
**Done when:** `./gradlew :engine:test :app:testDebugUnitTest` pass. `./gradlew :bankgen:run --args="validate --all"` passes with no bank change. No visible change to Solitaire.

### F2 — Family C `MatchEngine` contract
Tier H · Build Codex (high) · Review Claude + human
Plan: 17.2, 17.4, 7.3, 8.4.
**Owns:** new `engine/…/core/MatchEngine.kt` (and neighbouring core types), its tests, new `app/…/games/MatchGameModule.kt`, new `app/…/games/MatchRegistry.kt`, the Play, Result, Level failed and Statistics code that must show Won / Lost / Draw, and their tests. Do not change `GameEngine` or `PlayEngine`.
**Do:** `MatchEngine<P, S, A>`: new match from a seed and a strength, players and side to move, legal actions, apply, outcome (ongoing, win, loss, draw), computer move hook (filled by F3), hint hook, codec. `MatchGameModule` wraps it for Home, Play, Result, saves and endless levels (a level = one match, packs = strengths). Loss → Level failed: Continue takes back the last full turn (one rewarded ad, or free with Premium); Restart is free. No bank and no daily puzzle; Home daily row skips Family C. Interstitial after "Next" as plan 8.1. A tiny fake game (for example Nim) proves the contract. Human reads the contract before merge.
**Done when:** `./gradlew :engine:test :app:testDebugUnitTest` pass with the fake game. The 14 launch games still play in unit tests.

### F3 — Opponent AI kit
Tier H · Build Codex (high) · Review Claude
Plan: 17.2, 17.4.
**Owns:** new `engine/…/ai/**` and its tests.
**Do:** (1) Alpha-beta with iterative deepening, move ordering and an integer evaluation function supplied by the game. (2) Determinised Monte Carlo playouts for hidden-card and dice games, `SplitMix64` only. Both stop on a **node budget**, never on a clock, so a seed gives the same move on every machine. Strength levels Easy, Medium, Hard, Expert = budget plus a chance to pick a weaker move. A harness plays strength against strength for N games and prints win rates.
**Done when:** `./gradlew :engine:test` passes. With the F2 fake game, Expert never loses a won position, and each strength beats the one below in more than 60 % of 100 harness games.

### AIF — AI kit: Monte Carlo budget and win distance
Tier H · Build Codex (high) · Review Claude
Plan: 17.2, 17.4.
**Owns:** `engine/…/ai/**` and its tests. Do not change `core/MatchEngine.kt`.
**Why (lead review, 30 Nov 2026):** F3 passes its card with Nim, but two faults show up in real games.
1. `DeterminisedMonteCarlo.chooseAction` splits `nodeBudget` evenly across root actions and drops any playout that does not finish inside its share. With about 20 legal actions and playouts of 30 to 100 steps (Hearts, Spades, Crazy Eights, Dominoes, Ludo), Easy gets 1 node per action, Medium 6 and Hard 25. No playout finishes, so all three play `legal.first()` and the strength ladder fails.
2. `AlphaBeta` scores every win as `WIN_SCORE` and every loss as `-WIN_SCORE`, whatever the depth. Weaker strengths do not prefer a short win, and no strength delays a loss.
**Do:**
- (1) Monte Carlo: give each playout a game-supplied step cap. At the cap, score the position with a game-supplied integer estimate, so every playout counts. Sample root actions round-robin (one playout per action per round) until the budget ends, so every action gets samples. Use the same determinisation for every action in a round (common random numbers). Keep `SplitMix64` only, integer maths and deterministic tie-breaks. If you have to change the Monte Carlo budgets in `AiStrength`, keep the alpha-beta budgets as they are.
- (2) Alpha-beta: score a win as `WIN_SCORE - ply` and a loss as `-WIN_SCORE + ply`, so a shorter win and a longer loss score better.
- (3) Weaker move: choose from the next-best candidates (for example the second or third best), not uniformly from all lower moves.
- (4) KDoc on the public entry points: the seed passed to `chooseAction` must come from the match state (for example match seed xor move count), never a constant. Family C x2 cards follow this.
- Add a small hidden-information fake game in the tests (for example a 3-card high-card trick game, or Nim with a hidden pile) whose playouts are long enough to need the step cap.
**Done when:** `./gradlew :engine:test` passes. With the new fake game, each Monte Carlo strength beats the one below in more than 60 % of 100 harness games. A test shows that alpha-beta at Easy picks a win in 1 over a win in 3. All existing F3 tests still pass, or the handoff explains each changed expectation.

### H8 — Pick the word list and licence (Human)
Plan: 17.2, 17.5.
**Do:** Choose an English word list with a licence that allows use in a paid app, for example a public-domain or permissive list. Record the source, version and licence in `docs/decisions/word-list.md`.
**Lead completion note (30 Nov 2026):** Owner accepted option A: ENABLE2K as the validity pool and 12dicts 6.0.2 `American/2of12.txt` as playable words. Both public domain; credit Alan Beale and M. Cooper. Do not use Google 10k / Norvig / wordfreq. Memo: `docs/decisions/word-list.md`.

### TF1 — Intake: correct wrong engine tests
Tier M · Build Gemini · Review Claude
**Owns:** only these test files under `engine/src/test/kotlin/com/datathecodie/witgrid/engine/`: `chainburst/ChainBurstEngineTest.kt`, `chainburst/spec/ChainBurstSpecTest.kt` (`criticalMassIsTheOrthogonalNeighbourCount` only), `fourinrow/FourInRowEngineTest.kt`, `fourinrow/spec/FourInRowSpecBoardTest.kt`, `nutsbolts/spec/NutsBoltsMoveSpecTest.kt`, `ludo/LudoEngineTest.kt`, `tictactoe/spec/TicTacToeSpecComputerTest.kt`.
**Do:** Each test below fails on 30 Nov 2026 and the lead thinks the test is wrong. Check each one against plan 17.3 or 17.4 and the engine before you change it. If the engine is wrong, do not change the test; explain in the handoff. Correct only the fixture or the wrong expectation. Keep the rule that the test guards: never remove an assertion without an equal one.
- Chain Burst: cell 30 of a 6x6 board is a corner, not an edge. `matchContractAndCodecPreserveTheCompletePosition` expects the wrong side to move after two moves.
- Four in a Row: after two drops in one column, the second token is one row up (a different cell index). `matchHasTwoSeatsWithExactlyOneHumanAndStableIds` compares two different matches.
- Nuts & Bolts: the "roomy" case moves a nut onto another colour; use the same colour, so that only capacity decides.
- Ludo: `aComputerFinishingFirstIsALossForTheHuman` builds an illegal start position before `copy`.
- Tic-Tac-Toe: `MatchOutcome` is from the human side, so "Expert never loses" means the outcome is never `WIN`. Do not change the 60 % strength test.
**Done when:** `./gradlew :engine:test` passes for these classes.

### TF2 — Intake: lint errors and Block Escape board test
Tier M · Build Gemini · Review Claude
**Owns:** `app/src/main/kotlin/com/datathecodie/witgrid/games/fourinrow/FourInRowBoard.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/games/mazepaint/MazePaintBoard.kt`, `app/src/test/kotlin/com/datathecodie/witgrid/games/blockescape/BlockEscapeBoardTest.kt`, `app/src/main/kotlin/com/datathecodie/witgrid/games/blockescape/BlockEscapeBoardInput.kt`.
**Do:** (1) Replace `BoxWithConstraints` with `Box` where its scope is not used (`FourInRowBoard.kt:44`, `MazePaintBoard.kt:122`), with the same look; fix imports. Do not suppress lint. (2) `dragAndAccessibleMovePlayFixtureToTheEnd` expects `SlideBlock(1, -1)` but gets null. Find whether the test or the input code is wrong (block 1 is vertical), and correct that one.
**Done when:** `./gradlew :app:testDebugUnitTest :app:lintDebug` pass.

### TF3 — Intake: Hearts, Crazy Eights and Chain Burst failures
Tier H · Build Codex (high) · Review Claude
Plan: 17.4 (Hearts, Crazy Eights, Chain Burst).
**Owns:** `engine/…/hearts/**`, `engine/…/crazyeights/**`, `app/…/games/crazyeights/**`, `engine/…/chainburst/**` main code and `chainburst/spec/ChainBurstSpecTest.kt` (`crowdedBoardStopsExplodingWhenTheOtherPlayerHasNoCells` only), their tests. Do not edit `core`, `cards` or `ai`.
**Do:** Find the root cause of each failure, decide from the plan whether the game or the test is wrong, and correct that one. In the handoff give one line for each: cause, which side was wrong, the rule that decides it.
- Hearts (5): `HeartsMatchSpecTest` codec, hint and 100-point tests; `HeartsRulesSpecTest` `threeCardsPassLeftThenRightThenAcross` and `twoOfClubsLeadsTheFirstTrickAfterPassing`. Four fail with "Illegal Hearts action: Pass(...)"; one fails with the wrong trick winner.
- Crazy Eights (3): `CrazyEightsPlaySpecTest` `eightIsWild...` and `prismIsWild...` (next player expected 1, was 0); `CrazyEightsBoardTest.legalCardActionsPlayHandBuiltFixtureToTheEnd` (empty list).
- Chain Burst (1): `crowdedBoardStopsExplodingWhenTheOtherPlayerHasNoCells`.
Never remove an assertion without an equal one. Do not change AI strength tests or thresholds.
**Done when:** the engine packages `hearts`, `crazyeights`, `chainburst` pass, except the Chain Burst tests that TF1 owns, and the app package `games.crazyeights` passes.

### TF4 — Intake: Spider generator
Tier H · Build Codex (high) · Review Claude
Plan: 17.3 (Spider Solitaire), 6.5, 7.3.
**Owns:** `engine/…/spider/**` and its tests.
**Do:** Five Spider tests fail: `SpiderReverseDealBuilder` finds no deal within 12,000 states. Plan 17.3 says: deal from `SplitMix64` and keep seeds that the solver wins. Find the cause and repair the generator.
- Prefer the plan method (seeded shuffle plus solver). Then remove the reverse builder. If a 4-suit seeded deal is not solvable in a practical budget, report measured numbers before you choose another method.
- `initialState(puzzle)` must rebuild the deal from the bank line alone, with no search: it runs on a phone.
- The winning line must not exist only in a process cache: a hint must work after an app restart from a decoded puzzle and state. Follow the Klondike `SolveVerdict` pattern (Unknown is never a loss).
- Bank generation may be slow (it runs on the developer PC), but use node budgets only, never a clock.
- Never remove an assertion without an equal one. Do not reduce "10 winnable levels in each pack".
**Done when:** `./gradlew :engine:test --tests "*engine.spider.*"` passes. Handoff: generation time and solver win rate for each pack, seed 1.

### TF5 — Intake: FreeCell generator
Tier H · Build Gemini · Review Claude
Plan: 17.3 (FreeCell).
**Owns:** `engine/…/freecell/**` and its tests.
**Do:** Medium finds no deal in 200 attempts. The pack ranges were guesses. The lead gives the measured distribution of solver move count and fewest empty free cells. The measurement showed that the old solver wins only 18 % of deals, so the lead extended the card to the solver and hints. Set ranges from it so that each pack accepts at least 1 candidate in 10, Easy to Expert still get harder, and the packs do not overlap fully. Record the numbers in the KDoc. Never remove an assertion without an equal one.
**Done when:** `./gradlew :engine:test --tests "*engine.freecell.*"` passes.

### TF6 — Intake: Tic-Tac-Toe strength rule and Yatzy targets
Tier M · Build Claude (lead) · Review Codex
Plan: 17.3 (Yatzy), 17.4 (Tic-Tac-Toe).
**Owns:** `engine/…/tictactoe/**` tests, `engine/…/yatzy/YatzyCodec.kt`, `YatzyEngine.generate` (keep only levels that the hint line wins), Yatzy tests, `docs/reports/ai-tictactoe.md`, `docs/reports/bank-yatzy-targets.md`.
**Owner decision (30 Nov 2026):** Expert against Hard in Tic-Tac-Toe: Expert never loses on 3x3 and wins more games than Hard. Lower pairs keep the 60 % rule. Yatzy: lower the Hard target a little, from a fresh simulation.
**Done when:** the engine packages `tictactoe` and `yatzy` pass.

### TF7 — Word list: adult and identity words
Tier L · Build Claude (lead) · Review Codex
**Owns:** `bankgen/…/words/**`, `app/src/main/assets/words/**`, `engine/…/words/NOTICE`, their tests.
**Owner decision (30 Nov 2026):** sexual words leave both sets. Identity words leave the playable set only. Drug and violence words stay out of the playable set (F5).
**Done when:** `./gradlew :bankgen:test` passes, with a test for each rule.

### WSF — Word Search: align spec fixtures with WS1
Tier M · Build Codex (high) · Review Claude
Plan: 17.5, 7.3, 8.4.
**Owns:** `engine/…/wordsearch/**` and its tests.
**Context:** WS1–WS3 / HM1–HM3 were built on PC 1 with no JDK (not compiled). The spec tests (x3) were written before x1 existed; every engine call sits in the `spec/*SpecFixtures.kt` adapter.
**Do:** apply these review findings. Never remove an assertion without an equal one.

1. (required) Align the spec-test adapter `engine/src/test/kotlin/com/datathecodie/witgrid/engine/wordsearch/spec/WordSearchSpecFixtures.kt` with the real API (it was written before WS1 existed). Change only this adapter where possible, and the two spec test files only where an assumed name cannot be hidden in the adapter:
   - the action is the top-level `com.datathecodie.witgrid.engine.wordsearch.Select(start, end)`, not `WordSearchAction.Select`;
   - `WordSearchPuzzle` needs `bankId`, `pack`, `difficulty`, `rows`, `words`, `allowedDirections`; fixtures that use all eight directions pass every `WordSearchDirection` value; words and rows are uppercase;
   - there is no `blockedWordsIn`. Implement that check inside the adapter (scan every allowed direction of the grid for each block-list word) or call the real generator's check if one is public. The block list for the spec: use the generator's `forbiddenWords` parameter (`WordSearchEngine.generate(rng, pack, themeWords, forbiddenWords)`) with a small hand-made forbidden set, and assert no forbidden word appears in the filler. Do not depend on an asset.
2. (required) Illegal selections: decide from WordSearchRules what happens (throw IllegalArgumentException, as PlayEngine says, or no change), and tighten the spec test `attemptSelection` helper to assert that one rule only. Reversed selection (last letter to first): check WordSearchRules (it has an `opposite` direction helper) and make the spec test match what the rules do; say which in the handoff.
3. (should fix) `WordSearchEngine.generate(rng, pack)` uses a built-in DEFAULT_WORDS list. Keep it, but make sure the KDoc says bank generation must use the F5 theme overload.
4. (required) `WordSearchGenerator.containsAny` also finds a blocked word inside a placed theme word, so such a word rejects every grid and generation can throw. Reject a blocked word only when at least one of its cells is filler or it crosses two placed words; add a test with a theme word that contains a blocked word.

**Done when:** `./gradlew :engine:test` passes for this package.

### HMF — Secret Word: add HangmanEngine, Continue, align spec fixtures
Tier M · Build Codex (high) · Review Claude
Plan: 17.5, 7.3, 8.4.
**Owns:** `engine/…/hangman/**` and its tests.
**Context:** WS1–WS3 / HM1–HM3 were built on PC 1 with no JDK (not compiled). The spec tests (x3) were written before x1 existed; every engine call sits in the `spec/*SpecFixtures.kt` adapter.
**Do:** apply these review findings. Never remove an assertion without an equal one.

1. (required) There is no `HangmanEngine`. Every other Family B game has `object <Game>Engine : PlayEngine<P, S, A>` (see engine/.../memory/MemoryEngine.kt, engine/.../nutsbolts/NutsBoltsEngine.kt and engine/.../core/PlayEngine.kt). Add `engine/.../hangman/HangmanEngine.kt`: `object HangmanEngine : PlayEngine<HangmanPuzzle, HangmanState, HangmanAction>` with id "hangman", delegating to HangmanCodec, HangmanRules, HangmanSolver, HangmanStateCodec. `generate(rng, pack)` must work with no asset: follow the Word Search pattern (engine/.../wordsearch/WordSearchEngine.kt in the WS lane uses a small built-in DEFAULT_WORDS list) — add a small built-in lowercase word list with enough words in every pack band, and an overload `generate(rng, pack, playableWords)` for the F5 asset. `applyContinue` (plan 8.4 / 17.5: one extra wrong letter) must clear isLost; implement it with an `extraWrongAllowed` (or similar) field in HangmanState, kept in the state codec, and make isLost use 6 + extra. Add an engine test for each public function you add.
2. (required) Align the spec-test adapter `engine/src/test/kotlin/com/datathecodie/witgrid/engine/hangman/spec/SecretWordSpecFixtures.kt` with the real API. Change only this adapter where possible:
   - `secretWordPuzzle(answer, pack)` builds `HangmanPuzzle(bankId = "HM-SPEC", pack = pack, difficulty = HangmanGenerator.configFor(pack).difficulty, word = answer.uppercase())`.
   - `secretWordAnswer` returns `puzzle.word.lowercase()`; `secretWordGuess` applies `HangmanAction(letter)` through `HangmanEngine.applyAction`.
   - `secretWordPattern` must compare case-insensitively (guessed letters are stored uppercase) and return lowercase letters and `_`.
   - `secretWordWrongCount` uses `HangmanRules.wrongGuessCount(state.puzzle, state)`.
   - `secretWordPackLengths` must return the real bands from `HangmanGenerator.configFor(pack)` (3..4, 5..6, 7..8, 9..12) instead of the placeholder.
3. (required) Repeat guesses: the engine throws IllegalArgumentException on a repeated letter, which matches the PlayEngine contract (illegal actions throw). In `SecretWordGuessSpecTest.kt`, change the two repeat-guess tests to assert that the second identical guess throws IllegalArgumentException (assertThrows), and keep an assertion that the first guess's pattern / wrong count is unchanged. Never remove an assertion without an equal one.
4. (should fix) A spec test calls `generate(SplitMix64(seed), pack)` for seeds 1..50 per pack and checks the length band: make sure the built-in list from finding 1 makes this pass for every pack.

**Done when:** `./gradlew :engine:test` passes for this package.

### F5 — Word list asset
Tier M · Build Codex · Review Claude
Plan: 17.2, 17.5.
**Owns:** new `engine/…/words/**`, new `bankgen` word command, `app/src/main/assets/words/**`, the licence screen entry, their tests.
**Do:** Import the lists in `docs/decisions/word-list.md` (accepted option A): 12dicts 6.0.2 `American/2of12.txt` as the playable set, ENABLE2K as the validity pool. Do not use Google 10k, Norvig counts, or wordfreq. Remove profanity, slurs and proper nouns with a reviewed block list. Bands by length (3 to 12). Theme lists for Word Search (animals, food, nature, …) from a hand-made file drawn from the playable set. Gzip asset under 1 MB. Put the credit text from the memo on the licences screen (add `app/src/main/assets/licences/words.txt`; you may extend the Settings licences reader to concatenate it). Record source URLs and SHA-256 in the engine package KDoc or a `NOTICE`.
**Done when:** `./gradlew :engine:test :bankgen:test` pass. A test shows no block-list word is in the asset.
**Lead completion note (30 Nov 2026):** Merged `task/F5`. Playable set is 12dicts `2of12` after block list, stems, and a not-playable file for sexual/drug/self-harm/violence spellings. Validity is ENABLE2K plus every remaining playable word. Asset is 643,487 bytes with 36,312 playable and 152,951 validity words. Isolated F5 tests passed. Full `:engine:test :bankgen:test` still hit unrelated Spider / TicTacToe compile errors on older snapshots; those packages were later fixed on main by TF1–TF3.

---

### R1A — Review fixes: shared hints and stale taps
Tier H · Build Gemini · Review Grok
Plan: 8.4, 17.3.
**Owns:** `app/…/ui/screens/play/PlayScreen.kt`, `app/…/play/PlayActionController.kt`, `app/…/play/HintController.kt`, `app/…/play/PlayController.kt`, and their tests.
**Do:**
1. Hint search must not run on the main thread. Today `controller.hintAction()` runs in the Hint tap handler and in the intro spotlight `LaunchedEffect` of the Family B screen. Run the engine search on a background dispatcher against a captured state. The dispatcher is a constructor parameter with default `Dispatchers.Default`, so that tests can control it.
2. The search must not hold the interaction mutex or the mutation mutex: a move, Undo, Restart, pause and Back must work during a slow search. After the search, take the lock and compare the current state with the captured state. If the state changed, show nothing, charge nothing and record no use. Only then call the allowance and `recordHintUse`.
3. Leave the composition or start a new request: cancel the old search, or ignore its result. `hintOperationPending` must always clear.
4. "Apply hint" must not search again on the main thread. Keep the revealed action with the state it belongs to; apply it only if the state is still the same. If a search is still necessary, run it on the background dispatcher.
5. The Family A screen uses the same tap pattern (`controller.nextHint`). Apply rules 1 to 4 there too, and keep every `HintController` rule and test.
6. A fast second tap on a stale board: `PlayActionController.applyAction` throws from the engine and the screen shows "save failed". By contract an illegal action throws `IllegalArgumentException`. Return false for that exception from the engine call only, with no history entry and no save. Do not catch exceptions from encode, persist or win/loss checks.
**Tests:** stale action returns false and does not change state, history or saves; a save error still throws; hint on a state that changed during the search is not shown and not charged; apply of a hint from an old state returns false; no second search when the state is the same. Use fakes; no Android classes.
Never remove an assertion without an equal one.
**Done when:** `./gradlew :app:testDebugUnitTest` passes.

### R1B — Review fixes: Continue checkpoint and match settings
Tier M · Build Grok · Review Gemini
Plan: 8.4, 17.2, 17.4.
**Owns:** `app/…/play/MatchController.kt`, `app/…/play/MatchProgress.kt`, `app/…/nav/MatchBoardOptions.kt` (new), the Family C branch of `app/…/nav/WitgridNavigation.kt`, and their tests (`games/match/`, `nav/`).
**Do:**
1. Continue checkpoint. `MatchController.playHumanAction` replaces the checkpoint (`turnStart`) at every human action. A forced action (the last card, a forced draw) then makes Continue replay the same loss. Keep the old checkpoint when the human has exactly one legal action and a checkpoint exists. Replace it when the human has two or more legal actions, or when no checkpoint exists.
2. The rule must hold after save and load, and for Continue two times in a row. An old save must still load.
3. Settings. The Family C route does not give the boards the haptics and reduce-motion settings. Add a `MatchBoardOptions.kt` helper that provides every Family C board options local (`tictactoe`, `fourinrow`, `mancala`, `reversi`, `dotsboxes`, `seabattle`, `checkers`, `chainburst`, `hearts`, `spades`, `crazyeights`, `dominoes`, `ludo`, `chess`) from `AppSettings`, with the same pattern as `PlayBoardOptions.kt`. Read each `*BoardOptions.kt` for its real fields. Use the helper around `MatchPlayScreenRoute` in `WitgridNavigation.kt`. Change nothing else in that file.
**Tests:** forced last action then Continue returns to the last real choice; two forced actions in one turn; a first action that is forced still gives a checkpoint; save and load between; Continue twice; each of the 14 mappings follows the settings (both values).
Never remove an assertion without an equal one.
**Done when:** `./gradlew :app:testDebugUnitTest` passes.

### RF2 — Review fixes: Hearts, Spades
Tier H · Build Gemini · Review Codex
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `hearts`, `spades`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Hearts: the human loses when any seat has a lower final score; DRAW only for a tie at the minimum. Use one function in the engine and the AI.
- Hearts AI: no hidden information. Sort the unseen card pool in a canonical sequence before the shuffle, and resample every other seat's private pass. Do not look at a hand that is not dealt yet. Test: swapping hidden cards does not change the action or the hint.
- Hearts: add a 100-game strength and timing harness behind an environment variable, like `SpadesAiHarnessTest`.
- Spades, owner decision: a match to 200 points. Hands repeat with new seeded deals; scores and bags carry over; 10 bags = -100. The match ends after a hand when a team has 200 or more; the higher score wins; a tie plays one more hand. A team at -200 or below loses. The AI evaluates at the hand boundary and never looks at the next deal. State, codec (new version), board score line and tests follow.
- Spades nil: the nil bidder's tricks do not count for the partner's contract; they count as bags. A failed nil is -100.
- Spades board: show the human's hand during bidding.
- Spades AI: samples respect publicly known void suits.
- Both codecs: per-seat hand size checks and phase checks from the findings.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

### RF3 — Review fixes: Crazy Eights, Dominoes
Tier H · Build Cursor · Review Gemini
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `crazyeights`, `dominoes`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Crazy Eights: the match ends after 300 actions: the fewest cards wins; a tie for the fewest that includes the human is DRAW. Save the action count (new codec version).
- Crazy Eights AI and hints: recycles in a simulation use the simulation RNG, never the live recycle result.
- Crazy Eights board: show and announce the active suit. The hint text names the card and the suit, or draw or pass. Draw real heart and club shapes. Draw and pass text must use their own strings.
- Dominoes, owner decision: Draw game only for launch. Do not add Block. Remove any claim of a Block variant.
- Dominoes: any double outranks any non-double for the start; `determinise` must not throw when the human's turn is a pass (set the sampled turn to the acting seat); all 28 tiles unique at decode; no empty hand without a winner; strings for tile and placement labels; opponent and boneyard counters.
- Both harnesses: measure the slowest Expert move; an unfinished match is a failure.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

### RF4 — Review fixes: Yatzy, Spider, FreeCell
Tier H · Build Cursor · Review Gemini
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `yatzy`, `spider`, `freecell`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Yatzy, owner decision: the player's hint uses visible dice and probabilities only (integer maths, all outcomes or a fixed seeded sample that does not come from the state's dice stream). Two states with the same visible dice and card give the same hint. The generator keeps its "can be won" check: keep the old selector as an internal generator planner, so generated levels do not change. Tests that claim "the hint line wins" move to the planner, and a new test covers the honest hint (legal, deterministic, same for equal visible states).
- Yatzy: a second Continue gives a new bonus roll, also after save and load; decode checks for the last category and possible box values; no die selection after roll three.
- Spider: one fresh undo for each Continue, for any number of Continues and after save and load; partial runs can be selected from the tapped card; decode rejects wrong stock visibility and deck. LEAD RULING: full-information hints stay in Spider (same as Solitaire); do not change `SpiderHints` or `SpiderSearch`.
- FreeCell: Continue works two or more times in a row, also after save and load (keep an undo history; new codec version, old saves load); decode rejects face-down cards; TalkBack actions for every legal suffix; the board passes the resolved reduce-motion option; ten seed-1 deals in every pack.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

### RF5 — Review fixes: Number Merge, Sliding Puzzle, Maze Paint
Tier H · Build Cursor · Review Codex
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `numbermerge`, `sliding`, `mazepaint`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Number Merge: real deals. The generator must not place a ready three-swipe win. Start with two seeded tiles (or a seeded progressive start for harder packs), and prove each level is winnable with a bounded, deterministic search that plays the real spawn sequence. If a full game to the target is too long to prove, use a pack target that the search reaches in the budget, and write the numbers as "to be measured" for the lead. Use the search line for a hint only with a node limit; after that use a bounded heuristic. No unlimited BFS. Keep the move count after Continue.
- Sliding: never start solved; a minimum distance from the goal for each pack (Manhattan lower bound) that rises Easy to Expert; every level stays solvable because it comes from legal moves. The hint must work from any solvable position with a node limit (IDA* or weighted A*, then a deterministic constructive fallback). Hints-only wins on 10 seed-1 levels in every pack.
- Maze Paint: cell labels with state, and roll actions in four directions for TalkBack; codec rejects duplicate or unsorted walls; no one-frame flash.
- All three boards: row, column and content in TalkBack text.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

### RF6 — Review fixes: Nuts & Bolts, Minesweeper, Shikaku
Tier M · Build Cursor · Review Claude
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `nutsbolts`, `minesweeper`, `shikaku`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Nuts & Bolts: a position that is proven unwinnable is a loss, so that Continue shows; a search that reaches its limit is not a loss. The search has a small node limit because `isLost` runs after each move, and it must stay false on every fresh deal. Continue from that loss must give a winnable position, or clear the loss by the extra bolt. Undo during a transfer cancels it and never throws. Codec checks colour counts.
- Nuts & Bolts packs: bounds on the shortest solution length that do not overlap, with the numbers as "to be measured" if you cannot run code.
- Minesweeper: decode requires the initial flood to be revealed. The stale tap fix is in R1A, so do not repeat it. Test Continue two times with save and load between.
- Shikaku: a candidate rectangle must cover every cell already assigned to that rectangle; new technique tests for partial assignments; TalkBack labels for clue, assigned and empty cells; codec rejection tests; a drag that contains exactly one clue selects that clue.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

### R7 — Review fixes: Ludo, Reversi, Checkers, Chain Burst
Tier M · Build Gemini · Review Codex
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `ludo`, `reversi`, `checkers`, `chainburst`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Ludo: yards do not overlap the track; finished tokens have their own place; tokens in one cell are offset, with legal and suggested tokens on top; die value and token location in TalkBack text; no Roll button after the match ends. JVM tests for the geometry.
- Reversi: a Pass button with a label and hint highlight when the human must pass; labels for square contents; a 100-game strength and timing harness behind an environment variable.
- Checkers: extend the selected path before "select another piece"; a four-jump king cycle that returns to its origin completes; no selection on the computer's turn; own strings, not the Tactics pawn labels.
- Chain Burst: labels with owner and orb count; a strength and timing harness behind an environment variable.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

### R8 — Review fixes: Block Escape, Memory Pairs, Sea Battle, Tic-Tac-Toe, Chess
Tier M · Build Cursor · Review Claude
Plan: 17.3, 17.4, 8.4 (the paragraphs of these games).
**Owns:** for each of `blockescape`, `memory`, `seabattle`, `tictactoe`, `chess`: `engine/…/<game>/**`, `app/…/games/<game>/**`, their tests, `app/src/main/res/values/strings_<game>.xml` (new; do not edit `strings.xml`), `docs/reports/ai-<game>.md`.
**Do:** fix every blocker in the lane review findings file that the prompt names, with the lead notes below (the notes win). Check each finding in the code first; if one is wrong, say so in the handoff. Shared play code (`PlayScreen.kt`, `MatchController.kt`, `WitgridNavigation.kt`) is in R1A and R1B: do not edit it. Strength measurements are R9: do not invent numbers.
- Block Escape: no solver in tap or TalkBack handlers; a legal one-step slide instead; the key block exits with a one-cell drag at the exit; codec rejection tests; input off after escape.
- Memory Pairs: board labels in strings; `remember` for the symbol shuffle; pips use the ink colour; Continue several times with save and load.
- Sea Battle: decode requires hits = shots on ships for both sides; a light thumbnail.
- Tic-Tac-Toe: decode rejects boards with no legal last move; the winner is the owner of the line; no clickable cell on the computer's turn or when occupied.
- Chess: the repetition key keeps the en passant square only when a legal en passant capture exists; input uses `ChessEngine.legalActions`; replace the tautological assertion; codec rejection tests.

Add a test for each fix. A test that asserted the old wrong behaviour changes to the new rule. Otherwise never remove an assertion without an equal one.
**Done when:** the engine and app test packages of these games pass.

## Waves 1 to 3

Plan 17.3, 17.4, 17.5. Same lane pattern as the v1 launch catalog (`docs/archive/TASKS-v1.md`, "Hub Family A lanes" and "Hub Family B lanes"). Each lane is one package: `engine/…/<id>/**` and `app/…/games/<id>/**`.

### Wave lane table

| Lane | Engine id | Family | Plan | Actions or input | Generator or AI | x2 tier |
|---|---|---|---|---|---|---|
| NB | `nutsbolts` | B | 17.3 | `MoveNuts(from, to)` | Copy `coloursort` as a new package (do not edit it). Reverse-shuffle, solver re-sorts. 4 / 6 / 8 / 10 bolts. | M |
| MI | `minesweeper` | B | 17.3 | `Reveal(cell)`, `Flag(cell)` | Seeded mines plus a given opening; a deduction solver clears the board with no guess. | H |
| MP | `mazepaint` | B | 17.3 | `Roll(direction)` | Random walls, BFS solution, pack by solution length. No fail. | M |
| NM | `numbermerge` | B | 17.3 | `Swipe(direction)` | Spawns from state `SplitMix64`. Target tile per pack. Fail when no swipe moves. | M |
| SL | `sliding` | B | 17.3 | `SlideTile(cell)` | Random solvable permutation (parity), pack by bounded move count. | M |
| ME | `memory` | B | 17.3 | `Flip(cell)` | Seeded layout; flip limit in harder packs. | L |
| BE | `blockescape` | B | 17.3 | `SlideBlock(block, steps)` | Random layout, BFS minimum moves, pack by move count. No fail. | H |
| YA | `yatzy` | B | 17.3 | `Roll(keepMask)`, `Score(category)` | Dice from state `SplitMix64`. Pack target score; tune targets with a simulation of a simple strategy (report). | M |
| SH | `shikaku` | A | 17.3 | `SetDigit` = rectangle id | Unique and technique-solvable. Techniques: single fitting rectangle, cell reachable by one clue, overlap. 7 / 10 / 12 / 15. | H |
| SP | `spider` | B | 17.3 | `CardMove`, `DealRow` | F1 kit. Seed deal, solver must win (`SolveVerdict`: Unknown is never a loss). 1 / 2 / 4 / 4 suits. | H |
| FC | `freecell` | B | 17.3 | `CardMove` | F1 kit. Seed deal, solver must win. Pack by solution length. | H |
| TT | `tictactoe` | C | 17.4 | `Place(cell)` | F3 alpha-beta. 3x3, 5x5 four-in-line, 7x7 five-in-line. | M |
| FR | `fourinrow` | C | 17.4 | `Drop(column)` | F3 alpha-beta, 7x6. | M |
| MA | `mancala` | C | 17.4 | `Sow(pit)` | F3 alpha-beta, Kalah 6 pits 4 seeds. | M |
| RV | `reversi` | C | 17.4 | `Place(cell)`, `Pass` | F3 alpha-beta with a position table, 8x8. | H |
| DB | `dotsboxes` | C | 17.4 | `DrawLine(edge)` | F3 alpha-beta with chain counting. 4x4 to 6x6 boxes. | H |
| SB | `seabattle` | C | 17.4 | `PlaceFleet`, `Fire(cell)` | Seeded computer fleet. Hunt-and-target AI with probability counts. 10x10. | M |
| CK | `checkers` | C | 17.4 | `Move(path)` | English draughts, forced capture. F3 alpha-beta. | H |
| CH | `chainburst` | C | 17.4 | `Place(cell)` | Critical-mass explosions, 2 players. F3 alpha-beta, shallow. | M |
| HE | `hearts` | C | 17.4 | `Pass(cards)`, `Play(card)` | F1 kit, 3 computer players, F3 Monte Carlo. | H |
| SD | `spades` | C | 17.4 | `Bid(n)`, `Play(card)` | F1 kit, partners, bidding, F3 Monte Carlo. | H |
| CE | `crazyeights` | C | 17.4 | `Play(card)`, `Draw` | F1 kit plus our own action cards (original names and art). F3 Monte Carlo. | H |
| DO | `dominoes` | C | 17.4 | `Place(tile, end)`, `Draw` | Draw game, double-six set. F3 Monte Carlo. | H |
| LU | `ludo` | C | 17.4 | `Roll`, `MoveToken(token)` | 4 players, dice from `SplitMix64`, F3 Monte Carlo or rule AI. | H |
| CC | `chess` | C | 17.4 | `Move(from, to)` | Reuse `tactics` move rules (read-only; do not edit `tactics`). F3 alpha-beta with a node budget. | H |
| WS | `wordsearch` | B | 17.5 | `Select(start, end)` | F5 theme lists. Words in allowed directions, filler letters with no extra block-list words. | M |
| HM | `hangman` | B | 17.5 | `Guess(letter)` | F5 word bands by pack. Six wrong letters fail. | L |

### Lead review notes (30 Nov 2026)

The cards named here must also do these items.

- **SP2, FC2:** The state codec saves `previousState` only one level deep, so after a save and load a second Continue in a row has no earlier position. Make Continue legal several times in a row (plan: the policy is the limit): either save the chain the Continue needs, or keep a snapshot without a chain as FreeCell does now. Spider chains every earlier state in memory; make it match FreeCell. In the round-trip tests, assert `previousState`, because `equals` ignores it. Make `hintAction` and `generate` follow the same pattern in both games.
- **MIB:** The bank line stores only the seed and the opening cell. `validate` must re-prove that every level can be solved from its opening with no guess (`isSolvable`), not just decode it. Record the Expert generation time in the report.
- **MI3:** Add a test that makes random safe reveals, then asserts that the hint is not null while a safe cell is still hidden.
- **Family C x2 (all lanes):** Build the AI seed from the match state, never a constant (see AIF). "Expert never loses a won position" holds only when the win is inside the node budget. Do not claim it for large games (RV, CK, CC). Monte Carlo lanes (HE, SD, CE, DO, LU) start x2 only after AIF merges.

### Engine cards

| Card | Family A (SH) | Family B | Family C | Tier |
|---|---|---|---|---|
| x1 | Rules, codec, solution counter | Rules, state, actions, `isWon` / `isLost`, codec. `isLost` is false at deal start. | Rules, state, actions, outcome, codec, on F2 | M |
| x2 | Technique solver, grader, hints | Hint action (first move of a shortest win where a solver exists), packs, generator. Same seed, same output. | F3 AI at four strengths, hint = Expert move. Write `docs/reports/ai-<id>.md`: harness win rates and the slowest move time. | see lane table |
| x3 | Generator | Independent spec tests from plan 17 with hand-made fixtures (`engine/…/<id>/spec/**` only) | Independent spec tests from plan 17 (`engine/…/<id>/spec/**` only) | L |
| x4 | Independent spec tests (`engine/…/<id>/spec/**` only) | — | — | L |

**Done when (each engine card):** `./gradlew :engine:test` passes. Family B x2: seed 1 gives 10 winnable levels in each pack, a hints-only test reaches a win. Family C x2: each strength beats the one below in more than 60 % of 100 harness games; Expert move under 1 s on the harness PC with the node budget.

### App cards

**xA — board.** Tier M. **Owns:** `app/…/games/<id>/**`. Code-drawn board in the paper-and-ink style; TalkBack labels; reduce-motion keeps snaps; haptics from Settings (`Local*BoardOptions`). **Done when:** `./gradlew :app:testDebugUnitTest` passes and a test plays a fixture to the end.

**xB — bank (Family A and B only).** Tier L. Codex, Gemini or Cursor (Grok models; owner decision, 1 Dec 2026). The agent edits files only: the registry line and a `<Game>BankValidatorTest.kt` in `bankgen` (Family A: the registry line and its test). The lead generates the bank files, runs `validate` and writes the report with the measured numbers. **Owns:** `app/src/main/assets/bank/<id>-*.txt.gz`, `docs/reports/bank-<id>.md`, the game's line in `engine/…/Registry.kt` (Family A) or `bankgen/…/FamilyBRegistry.kt` (Family B) and its registry test. 4×150 + 365 daily. Seeds, counts, sizes, histograms and a spread line in the report. **Done when:** `./gradlew :bankgen:run --args="validate --all"` passes.

**xC — intro, Continue, config, registration.** Tier L. **Owns:** `app/…/games/<id>/Intro.kt`, `app/src/main/assets/intro/<id>-intro.txt` (A and B), `app/src/main/res/values/strings.xml` (new keys only), `GameRegistry` / `PlayRegistry` / `MatchRegistry` line, the six `gameNameResource` maps, `playRulesResource`, `INTERSTITIAL_GAME_IDS`, `ConfigKeys` interstitial default, Home motif and result thumbnail, category (F4). Continue as plan 17.3 / 17.4. Run the checklist in `_logs/xC-checklist.txt`. Check the display name in Play search and a trademark database; write the result in the handoff. **Done when:** `./gradlew check` passes (lead batch).

### XCA to XCF — xC batches (1 Dec 2026)
Tier M. The 25 xC cards are done in six batches. The agents write only the files of each game. The lead does the shared registration (registries, name and rules maps, board options, config keys, Home, Result, bank intro lines) and runs every test.

| Batch | Build | Games |
|---|---|---|
| XCA | Cursor | nutsbolts, minesweeper, mazepaint |
| XCB | Cursor | numbermerge, sliding, memory, blockescape |
| XCC | Codex | yatzy, shikaku, spider, freecell |
| XCD | Codex | tictactoe, fourinrow, mancala, reversi, dotsboxes |
| XCE | Cursor | seabattle, checkers, chainburst, chess, ludo |
| XCF | Codex | hearts, spades, crazyeights, dominoes |

**Owns, for each game of the batch:** `app/src/main/kotlin/com/datathecodie/witgrid/games/<pkg>/**`, `app/src/test/kotlin/com/datathecodie/witgrid/games/<pkg>/**`, `app/src/main/res/values/strings_<id>.xml` (add to it when it exists). Do not edit any other file.

**Do, for every game:**
1. Strings in `strings_<id>.xml`: `game_<id>` (display name from plan 17.3 or 17.4), `intro_coach_<id>` (one short line that tells a new player what to do first), `play_rules_<id>` (the full rules from the plan paragraph and the engine, in plain words; 3 to 8 short sentences; include the pack differences, the fail rule and the Continue rule). No forbidden names (AGENTS.md rule 4). Escape apostrophes.
2. `<Game>Motif.kt` with `internal fun DrawScope.draw<Game>Motif(colors: WitgridColors)`: a small static picture of the game for a 64 dp square tile on Home, code-drawn in the paper-and-ink style, scaled from `size`, with no text smaller than a quarter of the tile. Look at `ui/screens/home/GameBoardPreview.kt` for the style. Each motif must be easy to tell from the others. `<Game>` is the prefix of the game's other classes (for example `NutsBolts`).
3. A JVM test for the module values below.

**Solo games (XCA, XCB, XCC) also:**
- `Intro.kt`: `internal object Intro { val definition = GameIntro(levelId = "<PFX>-INTRO-01", coachLineResourceId = R.string.intro_coach_<id>) }`, where PFX is the lane prefix (NB, MI, MP, NM, SL, ME, BE, YA, SH, SP, FC).
- The `<Game>GameModule`: `intro = Intro.definition`; `interstitialRule` from the plan 17.3 table ("Each 2 levels" is 2, "Each level" or "Each deal" is 1); an explicit `category`: CARDS for spider and freecell, LOGIC for minesweeper and shikaku, BOARD for yatzy, SORT_AND_MOVE for the rest. Spider, Yatzy and Shikaku have no module file: create it (FreeCell is the pattern for Spider, a Family B module for Yatzy, `games/tactics` or another Family A module for Shikaku).
- In `<Game>Motif.kt`: `internal fun DrawScope.draw<Game>Thumbnail(state: <Game>State, colors: WitgridColors)`: a compact picture of the finished state for the Result screen.

**Games against the computer (XCD, XCE, XCF) also:**
- The `<Game>GameModule`: `nameResourceId = R.string.game_<id>`, `rulesResourceId = R.string.play_rules_<id>`, `introCoachLineResourceId = R.string.intro_coach_<id>`; keep the category (CARDS for hearts, spades and crazyeights; BOARD for the rest).
- The rules text must state what each strength changes, and how a match ends (win, loss, draw).

**Done when:** the lead's batch passes `:app:testDebugUnitTest` and `check`.

**Lead notes (1 Dec 2026):** Exceptions to Owns: XCE moved four Sea Battle and Ludo keys out of `strings.xml`; the lead added bankgen proof files, `YatzyEngine.isWinnable`, pack checks on generators and a new Block Escape generator in the bank branch. Name check: `docs/reports/name-check-expansion.md`. Interstitial interval for games against the computer: 1 match, 2 for Tic-Tac-Toe and Four in a Row (lead value, owner may change it).

### VB1 — Faster bank validation (1 Dec 2026)
Tier M. **Owns:** `bankgen/src/main/**`, `bankgen/src/test/**`, `bankgen/build.gradle.kts`.
`./gradlew check` takes more than one hour because `validateBank` checks every bank file in one thread. Validate in parallel on a fixed thread pool (available processors minus one, at least 1; an optional `--threads N` argument). Only the validate command changes. Rules: the same checks for each puzzle, none skipped; the output sequence and the exit code do not depend on the thread timing; every failure is reported and one failure still fails the run; an exception in a worker fails the run and names the file; checks that compare puzzles (duplicates, spread, counts) stay correct. First find every shared mutable object that validators or engines use (caches, singletons, lazy values) and list them in the handoff; when an engine is not safe to run in parallel with itself, keep that game in one thread and say so. No new library. Add tests: a parallel run and a one-thread run give the same report for a good bank and for a bank with two failures.
**Done when:** `:bankgen:test` passes and the lead's `validate --all` gives the same result as before in less time.

### DT1 — Device smoke tests for the expansion games (1 Dec 2026)
Tier M. **Owns:** `app/src/androidTest/**`.
Read the existing tests in `app/src/androidTest` (`GameSmokeTest` first) and reuse their helpers. Make every file there match the current main code (names, signatures, the number of games). Add smoke tests for the registered expansion games (solo games from `GameRegistry`, games against the computer from `MatchRegistry`): the board opens for Easy and for Expert on a 320 dp and a 411 dp wide screen, in light and dark theme, with font scale 1.0 and 2.0; the board has a non-zero size and nothing throws; for the solo games, the hint line from `hintAction` is applied until the level ends or 20 moves pass, and the board still shows. Data-driven over the registries, not one copy for each game. No fixed sleeps. No bank file access through the shared module caches: make levels with the engine's `generate` or `newMatch`.
**Done when:** the lead's `:app:compileDebugAndroidTestKotlin` passes. The lead runs the tests on an emulator.

### AID — Dominoes AI: faster Expert move (1 Dec 2026)
Tier H. **Owns:** `engine/…/dominoes/DominoesAi.kt`, new files in `engine/…/dominoes/`, tests in `engine/…/dominoes/`.
R9 measured 74, 63 and 61 wins of 100, and a slowest Expert move of 810 ms on the harness PC. A phone is slower. Rules 1 to 8 of "AIH, AIS, AIL, AIC" below apply. Goal: slowest move under 200 ms on the harness PC, and each pair still more than 60 of 100 (aim for 65 for Expert against Hard). Find where the steps are spent first (allocation in legal actions, sampling, random playouts), then use a cheaper state, a rule-based playout policy and shared samples.
**Done when:** the lead's harness run meets the goal.

### AIH, AIS, AIL, AIC — AI strength fixes (1 Dec 2026)
Tier H. Each card fixes one game. R9 measured these results (100 matches, two seats or one team for each strength, the same harness that is in the tests):

| Card | Game | Measured | Files that you may edit |
|---|---|---|---|
| AIH | Hearts | Medium vs Easy 90; one Medium move took 5,661 ms; the other pairs did not run | `engine/…/hearts/HeartsAi.kt`, tests in `engine/…/hearts/` |
| AIS | Spades | Medium vs Easy 57; the other pairs did not run; slowest move 69 ms | `engine/…/spades/SpadesAi.kt`, tests in `engine/…/spades/` |
| AIL | Ludo | 74, 74, Expert vs Hard 54 | `engine/…/ludo/LudoAi.kt`, tests in `engine/…/ludo/` |
| AIC | Crazy Eights | Medium vs Easy 52; the other pairs did not run | `engine/…/crazyeights/CrazyEightsAi.kt`, tests in `engine/…/crazyeights/` |

**Goal:** each strength wins more than 60 of 100 against the strength below it, and the slowest move is under 1 second on the harness PC (aim for under 300 ms: phones are slower).

**Owner decision (1 Dec 2026):** Ludo (AIL) and Crazy Eights (AIC) get a lower limit, because dice and draw luck dominate: in each adjacent pair the stronger side wins more of the same 100 harness games than the weaker side (draws count for neither), and the slowest move stays under 1 s. This replaces the 60 % limit for those two games only; rule 7 still applies otherwise. Spades (AIS) keeps the 60 % limit. PC 1 measured on 1 Dec 2026, before the fix round: AIS 100, 46, 76 (Hard below Medium); AIC 44–56, 59–41, 51–49; AIL 61–15 (24 draws), 70–30, 50–50.

**Do:**
1. Find the cause first. Read `AiStrength`, `DeterminisedMonteCarlo`, the game's AI, rules and harness. Write the cause in the handoff.
2. Keep the search in the game's own AI file. You may add new files in the game's engine package. Do not edit `engine/ai/**` (other games depend on it): when the shared search does not fit, write a game-specific policy or search, or pass a game-specific `AiStrength` table to it.
3. Good levers: a rule-based move policy in place of random playouts (random playouts give little signal in card and dice games), a better integer estimate, candidates that cost less to build, and a strength table for this game with a clearly weaker Easy and Medium (more weak moves, less foresight).
4. Easy must still look like sensible play. It makes legal, plausible weak moves. It never throws the match away on purpose, and its team-mate is never sabotaged by rule.
5. Fair play: the AI never uses a hidden hand, the stock sequence or a future die. Swapping hidden cards between other seats must not change the action. Keep the existing tests for this.
6. Deterministic: integer maths, `SplitMix64` only, node or step budgets only (never a clock). The same saved position gives the same move. The hint is the Expert move.
7. Do not change rules, state, codec or the harness pass limits. Never weaken a test. When the harness asserts stop at the first failing pair, change only the order: measure and print all three pairs, with the slowest move time of each strength, and then assert.
8. Add a unit test for each new policy function with a hand-made position where the good move is clear.

**Done when:** the lead's harness run meets the goal.

### WSA + WSC, HMA + HMC — Word Search and Secret Word boards and game files (1 Dec 2026)
Tier M. One agent does the board and the game files for one game together (task name WSA or HMA). The lead does the shared registration.

**Owns:** `app/src/main/kotlin/com/datathecodie/witgrid/games/<pkg>/**`, `app/src/test/kotlin/com/datathecodie/witgrid/games/<pkg>/**`, `app/src/main/res/values/strings_<id>.xml`. `<pkg>` and `<id>` are `wordsearch` (class prefix `WordSearch`, lane prefix WS) or `hangman` (class prefix `Hangman`, lane prefix HM). Do not edit any other file.

**Do, both games:** the xA rules above; a solo game's part of the section "XCA to XCF" above (strings, `Intro.kt`, module, motif, thumbnail, JVM test). Follow the `games/memory` and `games/yatzy` files for the board, input class, options and module patterns. Put the input logic in a plain Kotlin class with JVM tests. The board must fit a small phone (320 dp) with large text. Touch targets 44 dp or more where the layout permits. Dark theme through `WitgridColors` only. Colour is never the only signal. `interstitialRule` from plan 17.5.

**Word Search board:** drag from the first letter to the last letter; the line snaps to the nearest direction that the puzzle permits and stays on the grid; a tap on the first cell and then on the last cell does the same for TalkBack and for people who cannot drag. A wrong selection clears with no penalty. A found word keeps its line and is crossed out in the word list. The list never hides a word (wrap or scroll). Grids are 8x8 to 14x14; the module must not need letters smaller than the cell permits. TalkBack: each cell reads its letter, row, column and found state; each listed word reads found or not found. `category = LOGIC`.

**Secret Word board:** one blank for each letter, a candle row that burns down one step for each wrong letter (no gallows, no figure), an A to Z key grid with clear used-right and used-wrong states (shape and colour), and a status line with the wrong guesses that are left. After Continue, show the extra wrong letter. When the level is lost, the board does not show the answer until the fail screen is final, because Continue can follow. TalkBack: the word reads as letters and "blank"; each key reads its state. `category = LOGIC`.

**Done when:** a JVM test plays a fixture to the end with the input class, and the lead's `:app:testDebugUnitTest` and `check` pass.

### H9, H10, H11 — Hand-test each wave (Human)
Play 10 levels (or matches) of each pack of each new game on a phone. Note any unfair level, wrong hint, too-strong or too-weak computer, or unclear rule in `FEEDBACK.md`. The lead turns notes into cards.
