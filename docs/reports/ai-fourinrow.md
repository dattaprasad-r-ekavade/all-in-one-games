# Four in a Row AI report

## Method

The engine uses F3 alpha-beta iterative deepening and the shared Easy, Medium, Hard, and Expert node budgets. Search move ordering prefers the centre columns. The integer position estimate rewards uncontested runs of one to three pieces and centre control, and penalizes the same opportunities for the opponent. Terminal outcomes are handled by alpha-beta.

The AI seed is `match.seed xor occupiedCellCount`, so repeating a position gives the same weakened move choice and later positions use a different seed.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 98 | 2 | 0 |
| Hard vs Medium | 75 | 24 | 1 |
| Expert vs Hard | 85 | 11 | 4 |

Slowest Expert move: 5 ms.

Result: Pass.
