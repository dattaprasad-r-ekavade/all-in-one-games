# Checkers AI report

The Checkers x2 AI uses the shared iterative-deepening alpha-beta search with deterministic
move ordering and a position-derived seed. Its evaluation scores material, man advancement,
and central control. Hints use the same Expert search as the computer move hook.

Family C lead note: do not claim that Expert never loses a won position.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 94 | 4 | 2 |
| Hard vs Medium | 90 | 10 | 0 |
| Expert vs Hard | 95 | 4 | 1 |

Slowest Expert move: 25 ms.

Result: Pass.
