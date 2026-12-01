# Handover to another PC (1 Dec 2026)

Read AGENTS.md, CLAUDE.md, docs/AGENT_WORKFLOW.md and this file. All work is on GitHub: `main` and the `task/*` branches below. `main` is gated up to merge `task/XC2` (full `check` passed in 1 h 7 min). The later commits on `main` change only documents and reports.

## Branches that are not merged

| Branch | Content | State |
|---|---|---|
| task/AIH | Hearts AI | Compiles. Measured: 50, 54, 63 (Medium, Hard, Expert); slowest move 10 ms. **WIP:** `tuneCareless`, `tuneBudget`, `tuneSamples` in `HeartsAi.kt` and `HeartsTuneTest.kt` are temporary. The settings sweep was stopped and gave no result. Run it, choose values, make them private constants, delete the test, run the harness. The Cursor review found no blocker (`AIH.review.md`). |
| task/AIS | Spades AI | Not compiled, not measured. One review blocker is open: `AIS.review.md` (partner nil). |
| task/AIL | Ludo AI (policy, no search) | Not compiled, not measured, not reviewed. |
| task/AIC | Crazy Eights AI (policy, no search) | Not compiled, not measured, not reviewed. |
| task/WSA | Word Search board and game files | Not compiled. Two review blockers and two lead points are open: `WSA-fix.md` lists the fixes. No fix code exists. |
| task/HMA | Secret Word board and game files | Not compiled. A fix round for `HMA-fix.md` is in the last commit of the branch, not reviewed again. |
| task/VB1 | Parallel bank validation | Not compiled, not timed. The review points 1 to 3 are fixed (`VB1.review.md`), not reviewed again. The reviewer found no race. |
| task/DT1 | Device smoke tests | Not compiled. Compile with `:app:compileDebugAndroidTestKotlin`, then run on an emulator. |

AID (Dominoes speed) has no code: start again. Old local branches (`batch`, `scratch/W3`, `task/CSB`, `CSC`, `CTB`, `CTC`, `KLB`, `KLC`, `MOB`, `MOC`) are from November and are not pushed. They stay on the old PC only.

## Next steps

1. Create a worktree for each branch: `git worktree add ../witgrid-wt/<ID> task/<ID>`.
2. Compile, test and measure the AI branches (limit: more than 60 of 100 wins for each pair, slowest move under 1 s). Environment variables: `WITGRID_HEARTS_AI_HARNESS=1`, `WITGRID_SPADES_AI_HARNESS=1`, `WITGRID_SLOW_TESTS=1` (Ludo, Crazy Eights, Dominoes). Write the numbers into `docs/reports/ai-<id>.md`.
3. Fix Word Search and Secret Word, then register both: `GameRegistry`/`PlayRegistry`, `GameNames.kt`, `GameArt.kt`, `ContinueCopy.kt`, `ActionHints.kt` (`Select` marks the two ends or the word; `HangmanAction` marks cell A = 0 to Z = 25), `ConfigKeys`, `INTERSTITIAL_GAME_IDS`, tall board (`gamesWithTallBoard`) and zoom sets, pack labels, the `Local*BoardOptions`, the bank intro files (`WS-INTRO-01`, `HM-INTRO-01`), `RegisteredGamesTest`, the name check. The task/XC2 merge shows the pattern.
4. Merge VB1 and DT1 after their tests, then run one full gate on the joined branch.
5. Fix the audit defects: `docs/reports/audit-expansion.md` (37 major, 25 minor). No cards exist yet. The owner has not decided on them.

## Waiting for the owner

- Fix cards for the audit defects: yes or no, and which agents.
- Lower strength limit for Ludo and Crazy Eights, if their measurements stay below the limit.
- Family C ad interval: 1 match (2 for Tic-Tac-Toe and Four in a Row) is a lead value.
- Plan 17.5 gives no ad interval for Word Search and Secret Word; both agents used 2.
- The human cards: H0.1, H1, H4 to H7, H9 to H11.

## Rules that are not in other documents

- The owner pushes or asks for a push. No GitHub CI. The local `./gradlew check` is the gate. One heavy Gradle job at a time.
- Cursor: Grok models only, never `--force` or `--yolo`, starts 25 s apart. Do not start Cursor runs until the owner says so. Cursor cannot be held to its worktree: check the main folder and the other worktrees after each run. Grok CLI: one at a time, never bypassPermissions. Gemini: about three at a time.
- No Claude subagents unless the owner asks. Reviews come from another agent family than the build.
- Levels are endless: no totals, no progress bars. Yatzy hints are honest. Number Merge hints may use the next spawns. Spades to 200. Dominoes is the draw game only.
- App tests must not load the real bank through the game modules (shared caches).
- The helper scripts in `docs/handover/scripts` use the path `D:/cash-grabs/...` and belong in `../witgrid-wt/_logs/` (`run-test.sh` in `../witgrid-wt/`). Change the path on the new PC.
- `.git/info/attributes` on the old PC has `FamilyBRegistry.kt merge=union` (local, optional).
- Delete `docs/handover/` when the new PC has finished the work.
