## Handoff: AIS

Status: done for file edits. The lead will compile, measure, and commit.

Changed: `SpadesAi.kt`, `SpadesAiTest.kt`, and `SpadesAiHarnessTest.kt`.

Commands run:

- `.\gradlew.bat :engine:test --tests 'com.datathecodie.witgrid.engine.spades.*' --no-daemon -q` → not run (lead batch gate)
- Spades strength harness with `WITGRID_SPADES_AI_HARNESS=1` → not run (lead batch gate)

Decisions: The previous AI evaluated card choices with random playouts and used one bid estimate across all strengths. AIS gives each strength a distinct policy and lets Expert compare bounded, deterministic simulations scored at the end of the current hand. The fixture tests cover bidding, partner nil, bag penalties, hidden-card swaps, and Expert hint parity. The harness reports all three pairings before asserting the existing limits.

Open questions: The lead’s run will establish whether every adjacent strength wins more than 60 of 100 matches and every move stays under one second.