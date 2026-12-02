## Handoff: AIH

**Status:** done for the file-edit pass. Compilation, harness measurements, and the commit are with the lead.

**Changed:**

- `HeartsAi.kt` uses deterministic rule-based play and gives Expert a bounded search over sampled hands.
- `HeartsAiTest.kt` adds tactical fixtures for passing, leading, preventing a moon, and respecting a publicly revealed void.
- `HeartsAiHarnessTest.kt` reports all three strength pairings and each strength’s slowest move before applying the existing thresholds.

**Commands run:**

- `git diff --check` → pass
- `.\gradlew.bat :engine:test --tests 'com.datathecodie.witgrid.engine.hearts.*' --no-daemon -q` → not run (file-edit-only override)
- `.\gradlew.bat :engine:test --tests 'com.datathecodie.witgrid.engine.hearts.HeartsAiHarnessTest'` → not run (lead batch gate)

`git status` succeeded with a permission warning for Git’s global ignore file.

**Decisions:** The old search repeatedly generated and ranked all 286 pass triples, and engine validation regenerated them during playouts. Random continuations also missed basic Hearts tactics. Expert now compares up to four candidates on shared samples and stops at the end of the current hand.

**Open questions:** The lead’s harness will establish whether each adjacent strength exceeds 60 wins out of 100 and stays under one second per move.