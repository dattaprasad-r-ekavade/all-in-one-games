# Session handoff: start here

Last update: 2 Dec 2026, PC 1. `main` at `9aec6ee` plus this file. Repo paths updated after the move to `C:\Backup-Admin`.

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

Done 2 Dec (all merged on `main`; full app tests + lint passed on main after UX7B, UX7A, UX6G; UX8B full app tests passed before its merge):
- **UX7B** no Welcome pages, app opens on Home. **UX7A** calm Dots and Boxes (steady computer-move ring, colour per side, no overlap). **UX6G** ownership marks (shape + colour) for Four in a Row, Mancala, Chain Burst; Dots and Boxes ignores ambiguous taps. **UX8B** game page: difficulty chips + one Play button at the bottom, resumes the level in progress.
- Not yet seen on the phone (owner said "not yet" to installing). Install when the owner asks.

Next:
1. **UX8A** Home tile grid + one compact daily row (owner decided). Codex brief to write from `ux8-simplify-plan.md` sections 4–6.
2. **UX8C** play screen: header back / restart / centre difficulty + level; Undo bottom-left, Hint bottom-right with badge; timer hidden by default (per-game flag); Back after a level goes to Home (owner decided); for games vs the computer a score pill "You n · Computer n" in the side colours replaces the status/score/legend lines (plan section 7). Touches `PlayScreenLayout` (all games): run it alone, full app tests after.
3. **UX8D** Result screen: one big Next. Capture the reference result screen first.
4. Dots and Boxes follow-up: empty lines as a pale wide track (plan section 7).
5. **UX5** items 1, 4–8 (some are now covered by UX7B/UX8B: Welcome text, "Next: level 1", pack "N cells"); re-check the list before carding.
6. **UX6 decision follow-up** (no card yet): see `ux6-batches.md` + `owner-decisions-1dec.md`.
7. Reference captures still missing (plan section 8 lists them): about 10 minutes with the phone.

Codex runner: `docs/handover/scripts/codex-card-run.sh ID "test filter"` with the brief in `../witgrid-wt/_logs/ID.extra.md`. Do not pass the repo `.git` as `--add-dir` (breaks the Windows sandbox); Kotlin compiles in-process. Three runs in parallel work.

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
