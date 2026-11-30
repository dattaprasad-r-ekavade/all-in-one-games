# Tic-Tac-Toe AI report

## Search

All packs use F3 alpha-beta with the shared Easy through Expert node budgets. Move ordering favors cells nearer the centre; the evaluator scores unblocked win-length windows and centre occupancy. The Expert hint calls the same search used for an Expert move.

The search seed mixes the match seed, board dimensions, side to move, and each cell. Replaying the same match position therefore reproduces a weakened move, while different positions get different streams.

The node budget bounds search work on the 5x5 and 7x7 boards. Expert can still miss a forced result when it falls beyond that budget; the AI does not claim perfect play on those boards.

## Harness

The package test compares each adjacent pack pair over 100 games using the shared `compareStrengths` harness and requires the stronger pack to win more than 60 games. The seed is 42; each pair swaps seats and uses the stronger pack's board size.

| Pair | Games | Stronger wins | Weaker wins | Draws | Slowest Expert move |
|---|---:|---:|---:|---:|---:|
| Medium vs Easy | 100 | Not measured | Not measured | Not measured | Not measured |
| Hard vs Medium | 100 | Not measured | Not measured | Not measured | Not measured |
| Expert vs Hard | 100 | Not measured | Not measured | Not measured | Not measured |

Measurements were not available in this worktree because the assigned machine has no JDK. The owner should run `./gradlew :engine:test` on the harness PC and replace these entries with the recorded result and slowest Expert move time.
