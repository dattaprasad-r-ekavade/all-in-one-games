# Chess AI report

The strength harness is opt-in with `WITGRID_CHESS_AI_HARNESS=1`.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 92 | 0 | 8 |
| Hard vs Medium | 88 | 4 | 8 |
| Expert vs Hard | 100 | 0 | 0 |

Slowest move: Easy 8 ms, Medium 27 ms, Hard 10 ms, Expert 127 ms.

Result: Pass.
