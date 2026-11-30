# Reversi AI report

## Search

The computer uses F3 iterative-deepening alpha-beta at all four `Pack` strengths. The Reversi
evaluation uses an 8x8 square-weight table, legal-move mobility, corner ownership, and disc
difference weighted toward the end of a match. Move ordering prioritizes valuable squares. The
seed passed to F3 is mixed from the match seed, strength, side to move, and every
board cell, so weaker-move selection is repeatable for a saved position.

The hint returns the same action as an Expert computer move on a human turn. A forced pass is
available as both a move and a hint.

## Harness measurements

`ReversiAiHarnessTest` compares each adjacent pair for 100 games and records the slowest Expert
move when `WITGRID_REVERSI_AI_HARNESS=1`. R9 owns running that harness and recording its output.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | Pending | Pending | Pending |
| Hard vs Medium | Pending | Pending | Pending |
| Expert vs Hard | Pending | Pending | Pending |

Slowest Expert move: pending R9 harness run.

Do not claim that Reversi Expert never loses a won position; the task notes exclude Reversi from
that claim because a win may lie beyond the node budget.
