# Crazy Eights AI report

The engine uses determinised Monte Carlo search at the four configured strengths. Each simulation
keeps the acting player's hand and the public discard visible, then deals the remaining unknown
cards across the other hands and stock. A recycle during a playout is shuffled with that
playout's random stream. Live play still rebuilds the discard from the match seed, so a saved
game draws the same cards. Playouts are capped at 96 actions and score a weighted gap between
the acting player's hand size and the average and nearest opponent hand sizes. The search seed
is the match seed XOR the move count, so the same saved position returns the same recommendation.

A match ends when a hand is empty, when four seats pass in a row, or after 300 actions. At 300
actions the seat with the fewest cards wins. A tie for that fewest count that includes the human
is a draw. The action count is stored in save format version 2.

`CrazyEightsAiTest` compares adjacent strengths with two seats per strength and alternates the seats. A match that is still ongoing when the harness stops is a failure.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 52 | 48 | 0 |
| Hard vs Medium | Not run | Not run | Not run |
| Expert vs Hard | Not run | Not run | Not run |

Slowest Expert move: not measured (no Expert game ran).

Result: **Fail:** Medium wins 52 of 100 against Easy; more than 60 is necessary. The harness stopped there.
