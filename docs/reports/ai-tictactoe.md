# Tic-Tac-Toe AI report

## Search

All packs use F3 alpha-beta with the shared Easy through Expert node budgets. Move ordering favors cells nearer the centre; the evaluator scores unblocked win-length windows and centre occupancy. The Expert hint calls the same search used for an Expert move.

The search seed mixes the match seed, board dimensions, side to move, and each cell. Replaying the same match position therefore reproduces a weakened move, while different positions get different streams.

The node budget bounds search work on the 5x5 and 7x7 boards. Expert can still miss a forced result when it falls beyond that budget; the AI does not claim perfect play on those boards.

## Harness

The package test compares each adjacent pack pair over 100 games using the shared `compareStrengths` harness and requires the stronger pack to win more than 60 games in Medium against Easy and in Hard against Medium. For Expert against Hard the owner decided on 30 Nov 2026: Expert wins more games than Hard, and never loses on 3x3 (checked against every human line). The seed is 42; each pair swaps seats and uses the stronger pack's board size.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 93 | 4 | 3 |
| Hard vs Medium | 78 | 21 | 1 |
| Expert vs Hard | 52 | 1 | 47 |

Slowest Expert move: 37 ms.

Result: Pass. Expert against Hard uses the owner rule of 30 Nov 2026 (more wins than losses).
