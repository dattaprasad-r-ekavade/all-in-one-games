# Dots and Boxes AI report

The engine uses the shared alpha-beta search with the four `AiStrength.forPack` budgets. Its
position score counts boxes already owned and uses the lengths of connected runs of two-sided
boxes when no safe edge remains. Move ordering checks box captures before lines that create new
three-sided boxes. The tie-break seed is the match seed xor the turn count, so a saved match keeps
the same search choice.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 70 | 30 | 0 |
| Hard vs Medium | 84 | 16 | 0 |
| Expert vs Hard | 96 | 1 | 3 |

Slowest Expert move: 72 ms.

Result: Pass. Each pair uses the stronger pack's board size.
