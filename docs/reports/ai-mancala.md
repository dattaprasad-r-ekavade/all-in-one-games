# Mancala AI report

Mancala uses the shared deterministic alpha-beta search. The game evaluation values a store seed four times as much as a seed still in a pit. Move ordering prioritises extra turns and immediate material gains. Search weakening uses the shared next-best-candidate policy, with a seed derived from the match seed, board contents, and side to move.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 98 | 2 | 0 |
| Hard vs Medium | 88 | 11 | 1 |
| Expert vs Hard | 84 | 14 | 2 |

Slowest Expert move: 6 ms.

Result: Pass.
