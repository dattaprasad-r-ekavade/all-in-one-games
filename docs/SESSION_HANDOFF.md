# Session handoff: start here

Last update: 2 Dec 2026, PC 1. Start with sections 5.2a and 5.2b for the changes awaiting verification on PC 2.

A new Claude Code session starts by reading, in this order: `AGENTS.md`, `CLAUDE.md`, this file, then `docs/TASKS.md` (the "UX pass" section).
This file replaces the chat history of the 1 Dec 2026 session. The older `docs/handover/HANDOVER.md` describes the state before 1 Dec and is out of date for the branch table.

---

## 1. How the owner wants the work done

These are standing instructions from the owner. Follow them without asking.

| Rule | Detail |
|---|---|
| Roles | The Claude session is the **lead**: it picks cards, starts Codex, reviews, fixes, tests and merges. Codex (gpt-6-luna) is the builder for UX and audit cards. |
| Merge when green | Merge each reviewed branch into `main` as soon as its tests pass. Do not wait for the owner to look at visuals; the owner reviews everything at the end of the build. Explicit owner decisions still apply before merging. |
| Testing amount | Per branch: targeted package tests and a code review. After a group of merges: one full `:app:testDebugUnitTest :app:lintDebug` on `main`. Full `./gradlew check` (about 1–2 h) only at the end of a pass. |
| Push | Never push and never mention push status. The owner pushes. |
| Phone | Install on the phone only when the owner asks. Never drive the phone UI with the system Back key (it leaves the app). |
| Artifacts | Do not publish web artifacts. Status and reports go in local `.md` files. |
| Machine | PC 1 has SentinelOne. Only normal developer actions: no random downloads, no system setting changes. Keep load light: one Gradle job at a time when the owner is working or on a call; stop everything at once if the owner says the PC is slow. |
| Owner's working style | Short timeboxes ("work 20 minutes then commit"). At the end of a timebox, commit everything and update the docs so the other PC can continue. |

---

## 2. Environment on PC 1

- Repo: `C:\Backup-Admin\Downloads\Downloads\non-work\all-in-one` (moved from `C:\Users\Admin\...` on 2 Dec 2026). Worktrees: `..\witgrid-wt\<ID>` on branch `task/<ID>`. Logs: `..\witgrid-wt\_logs\`.
  The old worktree folders were lost in the move; their records were pruned on 2 Dec. The `task/*` and `lane/*` branches remain. Create the `witgrid-wt` and `_logs` folders again before the first card run.
- JDK, Android SDK, Codex and `.gradle` still live under `C:\Users\Admin\...` (paths below are correct).
- The Claude shell may start with an empty environment. Prefix every Gradle command:
  ```
  export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot" ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"; export PATH="$JAVA_HOME/bin:$PATH"
  ```
- Always `./gradlew --no-daemon ...` (a Codex sandbox daemon once locked `.gradle`).
- adb: `$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe`. Phone: CPH2767, 363 dp wide, font scale 1.15, dark theme. Debug APK: `:app:assembleDebug`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- Codex binary: `/c/Users/Admin/.cursor/extensions/openai.chatgpt-26.1120.50957-win32-x64/bin/windows-x86_64/codex.exe`.
  Run: `codex exec -m gpt-6-luna -c model_reasoning_effort=medium -s workspace-write -C <worktree> --add-dir <repo>/.git --add-dir C:/Users/Admin/.gradle -o <log>/<ID>.md - < <prompt file>`.
  The runner script is saved at `docs/handover/scripts/codex-card-run.sh` (it adds `_logs/<ID>.extra.md` to the prompt).
- Codex limits learned on 1 Dec:
  - Its sandbox cannot write git's lock file: the lead commits, using the `COMMIT:` line of the Codex answer.
  - Gradle often fails inside its sandbox: the lead always runs the tests.
  - It sometimes writes non-ASCII symbols double-encoded (mojibake). Scan every Codex diff for `Ã`, `Â`, `â€`, `âš`, `âœ` before merging.
  - It sometimes writes JUnit 4 tests; the project uses JUnit 5 (`org.junit.jupiter.api`). JUnit 4 tests are silently not run.
  - It used `stringResource` for a plurals resource once (compiles, crashes at run time). Plurals need `pluralStringResource`.
- Progress page: `py scripts/progress.py` rebuilds `docs/PROGRESS.md` and the one-line summary in `DEVELOPMENT_PLAN.md`. Run it after changing card statuses.
- Commit trailer: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

---

## 3. Done (merged into `main`)

### Before the UX pass (1 Dec, morning)
- AI cards merged after lead review and measurement: **AIH** (Hearts), **AIS** (Spades), **AIL** (Ludo), **AIC** (Crazy Eights). Owner lowered the bar for Ludo and Crazy Eights: a stronger level must beat a weaker one (results in `docs/reports/ai-*.md`).
- Word game boards: **WSA** (Word Search), **HMA** (Secret Word). The games are not registered yet (WSC, HMC).
- One progress page: `docs/PROGRESS.md` from `scripts/progress.py`; the old STATUS files were deleted.
- Full `./gradlew check` passed on `main` at `45ff862` (engine 1784, bankgen 68, app 590 tests, lint).

### UX pass (owner phone feedback of 1 Dec)
Owner feedback: UI not optimal; check font sizes everywhere; do not group games by type; Dots and Boxes computer turn flickered (0.1 s) and computer vs player lines were unclear; review every page; too much unnecessary data; do not say ads come only after a level.

| Card | What it did | Lead fixes at merge |
|---|---|---|
| UX0 | Audit of every page: `docs/reports/audit-ui.md` (13 major, 31 minor) | — |
| UX1 | Removed the "ads only between levels" claims and the Welcome ads page | — |
| UX2 | Home: one fixed-order game list, no type groups (`HOME_GAME_IDS`) | Test skips ids not yet registered (wordsearch, hangman) |
| UX3 | Computer turn: 700 ms thinking pause, move highlight 1 s, clear turn bar | Pause moved outside the mutex; misleading legend removed |
| UX3B | Computer move highlight on every board; Dots and Boxes line owners | Save format bumped to version 3; version 2 saves load with neutral lines (test `codecReadsVersionTwoSavesWithoutLineOwners`) |
| UX4 | One type scale (`ui/theme/Type.kt` roles, `boardGlyphStyle`) | — |
| UX6A | Welcome and Home layout | — |
| UX6B | Calendar, Statistics, Settings | — |
| UX6C | Game page, Result, Level failed | — |
| UX6D | Board sizing and navigation (Reversi, Sea Battle, Shikaku, Sliding) | — |
| UX6E | Solo games: symbols, hints, rules | Number Merge merge conflict |
| UX6F | Solo games: board cues and play status | Pet Crowns region aids OFF by default (owner); Minesweeper symbols repaired (mojibake) |
| UX6H | Board games: turns and state | Missing imports in a chess test |
| UX6I | Card games: trick and seat information | — |
| UX6J | Card games: play controls and piles | Crazy Eights import conflict |
| UX5A | Home: "New" for unstarted games; streak chip hidden at 0 days, "1 day"/"N days" | `pluralStringResource`; JUnit 5 test |
| UX5B | No "N of M cells filled" under boards; Result hides "Best" when the personal-best banner shows | Mistakes count alone when there is no puzzle status |

Tests run on `main` after the last merges: the targeted package tests for each branch, then `:engine:test --tests "*engine.dotsboxes.*"` and `:app:testDebugUnitTest --tests "*games.*" --tests "*.play.*" --tests "*result*" --tests "*home*"`. All passed.
**Gate passed on `main` at `9b3b8aa` (2 Dec):** full `:app:testDebugUnitTest` (639 tests, 0 failed) and `:app:lintDebug`, 6 min 46 s. **Not yet run:** `./gradlew check`.

The owner installed `main` at `5c9441c` on the phone on 1 Dec evening (before UX5A and UX5B).

---

## 4. Owner decisions (all recorded in files)

- `docs/reports/owner-decisions-1dec.md`: answers for H12, the UX5 list, and every "Decision? yes" row in `docs/reports/ux6-batches.md` (Enlarge mode for Reversi, Sea Battle, Shikaku; fix all coach wording; one-line gesture hint on the first level; daily chips only on Home; calendar legend and stats renames; settings fixes; Dominoes tap-the-chain-end).
- Earlier decisions in `docs/TASKS.md` (UX pass section): Home in a fixed order; computer turn = pause + highlight + turn bar; remove only the "between levels" ad claims (keep "Watch an ad" buttons and "Remove ads").
- Phone test 2 feedback (1 Dec evening): `docs/reports/owner-feedback-1dec-phone2.md`.

---

## 5. In progress / ready to start (in this order)

### 5.1 State on `main` (2 Dec, ~17:00)
- UX8 batch merged (see `docs/reports/decisions-2dec-afternoon.md` for every lead decision; the owner can reverse any).
- Owner phone pass at 15:25 gave 16 items. Bug fixes merged and green (full app tests + lint + androidTest compile, 16:45):
  **FIX1** no "Guided intro" name, intro guidance shown as a hint card, no Skip button. **FIX2** Home opens fully drawn (no spinner or flicker; 1.5 s safety timeout; last Home kept while a return reloads). **FIX3** dragged cards leave their pile (Spider, Klondike, FreeCell) and fly back on an illegal drop. **FIX4** Block Escape flick slides the block to the end (one undo step); Arrows slide flicker fixed. **FIX5** Solitaire crash (`Cell(-1)` for the stock pile's hint index).
- A debug APK of that state was built on PC 1 (16:51) but **not installed**. Install only when the owner asks.
- Worktrees FIX1-5 removed. Old branches task/AIC, AIL, AIS, WSA remain (owner to decide).

### 5.2 FIX6-FIX9 merged (2 Dec, ~17:45). First gate: unit tests and androidTest compile passed, lint failed (audio API 26); fixed. Re-run `:app:testDebugUnitTest :app:lintDebug :app:compileDebugAndroidTestKotlin` on PC 2 first to confirm.
FIX6 Home tiles even, art fills the tile, "New" badge on the art. FIX7 press feedback (0.96 scale + light haptic) in shared components. FIX8 play bottom bar at most 64 dp (48 dp above 1.3x font scale), messages overlay the board edge. FIX9 sound and music settings plus an audio service (effects on, music off by default; silent until `res/raw` files exist).
Lead fixes at merge: press feedback now follows the Haptics and Reduce motion settings (provided in `MainActivity`); no square tint on rounded Material buttons, cards and chips (they keep their own ripple); audio lookup is a safe cast; audio focus has an API 24-25 fallback (lint NewApi).
No phone build since 16:51. The next build should wait for FIX10.
Next: **FIX10** text-overflow review of every screen (owner: "overflows are still present everywhere"). Its brief is not written yet; write it on PC 2 against current `main`.

### 5.2a Layout and audio follow-up for PC 2

- Play status, save errors and zoom instructions now use space outside the board. Hint-unavailable and hint-allowance notices clear after three seconds.
- Landscape now uses the game-specific square or flexible board sizing. Check Solitaire, Spider, FreeCell and Yatzy alongside a square board such as Sudoku.
- Shared press-feedback controls trigger a tap cue. Accepted player moves in solo games and matches trigger a placement cue, with a distinct cue for a Number Merge swipe that merges tiles. Both solo play flows play undo audio after a successful undo.
- The audio service clears focus on permanent loss, stays paused through transient loss, and preserves ducked volume while the player adjusts settings.

PC 1 ran `git diff --check`. Gradle and device verification are pending. On PC 2, start with:

```powershell
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:lintDebug :app:compileDebugAndroidTestKotlin
```

During the next phone pass, check a small portrait screen with enlarged text and zoom active, then rotate a tall board. Verify that zoom instructions and save notices leave the board visible and that hint notices expire. When the audio assets are available, check accepted moves, Number Merge swipes with and without a merge, undo, and focus loss while adjusting volume. Sample both the API 24–25 and API 26+ paths if devices are available.

### 5.2b Six review fixes awaiting verification on PC 2

1. **Spades save restore.** The decoder validates the completed trick in the old leader's order and uses the winner for the next turn. Reopen after a nonfinal trick won by a follower. Also reload a Continue checkpoint taken at that boundary. The Spades engine save format is unchanged.
2. **Hearts Expert passing.** The sampler ignores the previous deal's retained trick until play begins in the new deal. Run the Expert pass test with an old lead suit present among the freshly dealt hidden cards.
3. **Match save during backgrounding.** A move save and the corresponding in-memory update finish together through lifecycle cancellation. The next match load waits for any in-flight move commit. Check that backgrounding at the write boundary preserves the computer move.
4. **Continue during Activity recreation.** The process-scoped navigator holds the request until the play route consumes it. Recreate the Activity after returning to play and before the transaction is written. The play route should still complete Continue with the original ID.
5. **Match completion counting.** A new terminal match save records completion eligibility. DataStore records the attempt and advances the interstitial counter atomically. Recreate the Activity during a final move, then reopen the same result before and after an interstitial. It should count once. Version 1 saves remain readable and retain their previous counting behavior.
6. **Enlarge mode.** Reversi and Sea Battle now offer zoom and pan. Hard/Expert Shikaku uses the shared pannable board. On a narrow phone, pan to a far edge, play a legal move there, and return to Fit. In Sea Battle, check both grids. In Shikaku, select a clue and tap cells in Enlarge mode.

PC 1 ran `git diff --check`. Gradle and device checks are pending. Run the targeted regressions first on PC 2, then use the app test and lint command in section 5.2a.

```powershell
.\gradlew.bat --no-daemon :engine:test --tests "*spades.SpadesEngineTest" --tests "*hearts.HeartsAiTest"
.\gradlew.bat --no-daemon :app:testDebugUnitTest --tests "*MatchGameModuleTest" --tests "*MatchContinueCheckpointTest" --tests "*AppNavigatorTest" --tests "*AllowanceLedgerTest" --tests "*PlayerDataRepositoryTest" --tests "*PlayScreenLayoutTest"
```

### 5.3 Owner phone feedback still open (2 Dec, 15:30)
| # | Owner item | Plan |
|---|---|---|
| 2 | Text overflows everywhere | FIX10 |
| 3, 4, 6 | Home tile spacing, tap feedback, music settings | FIX6, FIX7, FIX9 |
| 5 | Icons look like repurposed character glyphs; get real assets | Art decision (5.4) + PC 2 asset work (5.5) |
| 7 | Chess: black vs white hard to tell apart, pieces look poor | New piece set: our own sticker style, or a permissive set (research section 3) |
| 8 | Bottom bars too big; owner "thinking of adding a banner ad section" | FIX8 slims the bar. **Open question**: AGENTS.md hard rule 1 forbids ads during a puzzle. Ask the owner whether banners go only on Home and game pages, or the rule changes. Add no banner to the play screen without that answer. |
| 10 | Colour Sort needs pour, drop and fill animation (others too) | Showcase game (research section 5, phase 2) |
| 14 | Nuts and Bolts needs a 3D look and movement | Pseudo-3D (research 2.5) |
| 16 | Number Merge looks like a 1996 handheld game | Sticker kit + motion |

### 5.4 Fidelity research; owner decisions needed
Report: `docs/reports/fidelity-parity-research.md`. Verdict: **no rewrite, no engine.** The reference app is flat 2D "sticker" art (thick outline, darker bottom lip, soft shadow, bright fills, heavy rounded font) and is static at rest. The gap is art direction, motion, feedback and sound. Plan: foundation (sticker drawing kit, press feedback, motion spec, audio, display font), then Colour Sort as the showcase, then per-game parity.
Ask the owner (not answered yet):
1. Art: draw our own sticker art in code, or start from CC0 packs (Kenney) and recolour? Are CC BY assets OK (they need a Credits screen)?
2. Sound: effects on by default, music off by default, APK budget about +6 to 10 MB?
3. Scope: Compose only, with Colour Sort as the gating showcase? Optional libraries Lottie and the baseline-profile plugin: yes or no?

### 5.5 PC 2 tasks (downloads are allowed on PC 2, not on PC 1)
After the owner answers 5.4:
- Download candidates. Check each file's licence again on import and keep `docs/assets-licences.md` (source URL + licence per file): Kenney UI, board game, playing cards and particle packs, and Kenney audio packs (CC0); one display font from Google Fonts (Lilita One, Fredoka or Baloo 2; SIL OFL); chess pieces only from permissive sets (lichess `chessnut` Apache 2.0 or `rhosgfx` CC0, or draw our own; never the CC BY-NC-SA or GPL sets); icons from Material Symbols Rounded Filled (Apache 2.0) or Phosphor (MIT).
- Put assets in `app/src/main/res`: vector drawables preferred, WebP for raster, audio as OGG in `res/raw` named to match `SoundCue` (`sfx_tap`, `sfx_place`, ..., `music_main`).
- No new Gradle library without the owner's yes (AGENTS.md rule 5).
- The PC 2 environment is not documented here: set up JDK 17, the Android SDK, the Codex path and the worktree and log folders, then adjust the paths in `docs/handover/scripts/codex-card-run.sh` (they are PC 1 paths).

Codex runner: `docs/handover/scripts/codex-card-run.sh ID "test filter"` with the brief in `../witgrid-wt/_logs/ID.extra.md`. Keep the Kotlin flag quoted (`"-Pkotlin.compiler.execution.strategy=in-process"`). Do not pass the repo `.git` as `--add-dir`. Three or four runs in parallel work. Codex output always needs a lead review: on 2 Dec it left a compile error (UX8C), a too-strict rule (UX5C), a missed screen (Back for games vs the computer), a frozen Home snapshot (FIX2) and a lint error (UX8B).
Fixed flaky test: the settings DataStore tests now clean their temp folders best-effort (Windows held temp files).

---

## 6. Other open work (outside the UX pass)

| Card | State |
|---|---|
| WSC, HMC | Register Word Search and Secret Word (marked "review" in TASKS, but no branch exists: check before starting). Checklist in `docs/handover/HANDOVER.md`, step 3. |
| VB1 | Faster bank validation. Branch `origin/task/VB1`, not merged; compile, time and test. |
| DT1 | Device smoke tests. Branch `origin/task/DT1`, not merged; compile with `:app:compileDebugAndroidTestKotlin`. |
| AID | Dominoes Expert AI speed. No code yet. |
| audit-expansion | `docs/reports/audit-expansion.md` findings: most are now covered by UX6 batches. |
| Human cards | H0.1, H1, H4, H5, H6, H7, H9, H10, H11 (accounts, hand tests, release) wait for the owner. M6, M7, S3 wait for H4. |

---

## 7. Chat export: the 1 Dec 2026 session in short

- Owner moved the lead role to PC 1 and asked for one progress page (done: `docs/PROGRESS.md`).
- Ran engine tests and the AI branches; merged AIH, AIL, AIC, AIS, WSA, HMA after fixes.
- Set up adb to the phone without triggering SentinelOne; installed builds when asked.
- Owner gave 7 feedback points from the phone; asked the 3 decisions (fixed order, pause + highlight, remove only "between levels" ad claims).
- Codex audits produced `audit-ui.md`; UX5 and UX6 lists prepared from it.
- Codex built UX1–UX4, UX3B, UX6A–UX6J; the lead reviewed, fixed and merged them.
- Owner: "don't keep aids on by default, merge the batches when tests pass, I'll see everything at the end."
- During a Teams call and later when the PC slowed down, all Gradle and Codex jobs were stopped; the owner wants light load while working.
- Evening: owner answered all open decisions (section 4), installed the build, and reported phone test 2 (UX7A, UX7B).
- Late: Codex built UX5A and UX5B; merged after lead fixes.
- Full transcript (PC 1 only, not in git): `C:\Users\Admin\.claude\projects\c--Users-Admin-Downloads-Downloads-non-work-all-in-one\4da9169e-c654-48bb-93ee-096d13b374dc.jsonl`.
