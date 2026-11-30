# Mancala AI report

Mancala uses the shared deterministic alpha-beta search. The game evaluation values a store seed four times as much as a seed still in a pit. Move ordering prioritises extra turns and immediate material gains. Search weakening uses the shared next-best-candidate policy, with a seed derived from the match seed, board contents, and side to move.

## Strength harness

The package test `MancalaAiTest.eachStrengthBeatsTheOneBelowInOneHundredHarnessMatches` runs 100 seeded matches for each adjacent pair of strengths and requires the stronger side to win more than 60. The build agent has no JDK, so the harness has not run and its measured rates are not available yet.

| Pair (stronger vs weaker) | Stronger wins / 100 | Weaker wins / 100 | Draws / 100 |
|---|---:|---:|---:|
| Medium vs Easy | Pending host run | Pending host run | Pending host run |
| Hard vs Medium | Pending host run | Pending host run | Pending host run |
| Expert vs Hard | Pending host run | Pending host run | Pending host run |

## Move time

Slowest Expert move time on the harness PC: pending host measurement. The search is bounded by the Expert node budget; record the slowest observed move while running the engine tests on the harness PC.
