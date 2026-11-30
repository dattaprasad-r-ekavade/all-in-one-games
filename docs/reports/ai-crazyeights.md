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

The 100-match harness is in
`engine/src/test/kotlin/com/datathecodie/witgrid/engine/crazyeights/CrazyEightsAiTest.kt`. It
compares adjacent strengths with two seats per strength, alternates the seats, and prints each
strength team's win count and the slowest Expert move time. A match that is still ongoing when
the harness stops is a failure. The rates below are not measured yet; R9 records them.

| Comparison | Stronger wins / 100 | Slowest move |
|---|---:|---:|
| Medium vs Easy | Not measured | Not measured |
| Hard vs Medium | Not measured | Not measured |
| Expert vs Hard | Not measured | Not measured |

This report has no measured rates or timings yet. R9 runs the harness and fills the table, including
the slowest Expert move printed by the test.
