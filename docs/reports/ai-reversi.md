# Reversi AI report

## Search

The computer uses F3 iterative-deepening alpha-beta at all four `Pack` strengths. The Reversi
evaluation uses an 8x8 square-weight table, legal-move mobility, corner ownership, and disc
difference weighted toward the end of a match. Move ordering prioritizes valuable squares. The
seed passed to F3 is mixed from the match seed, strength, side to move, and every
board cell, so weaker-move selection is repeatable for a saved position.

The hint returns the same action as an Expert computer move on a human turn. A forced pass is
available as both a move and a hint.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 82 | 15 | 3 |
| Hard vs Medium | 80 | 15 | 5 |
| Expert vs Hard | 93 | 6 | 1 |

Slowest Expert move: 104 ms.

Result: Pass.

Do not claim that Reversi Expert never loses a won position; the task notes exclude Reversi from
that claim because a win may lie beyond the node budget.
