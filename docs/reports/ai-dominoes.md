# Dominoes AI

## Search

Dominoes uses determinised Monte Carlo search. Each search round keeps the acting player's hand
and the visible chain, then shuffles all unseen double-six tiles into the opponent's hand and the
boneyard. Every root action in a round shares that determinisation and the same random stream for
later playout choices. The search uses the shared node budgets and weakening rates:

| Strength | Node budget | Weaker move chance |
|---|---:|---:|
| Easy | 32 | 95% |
| Medium | 128 | 50% |
| Hard | 512 | 20% |
| Expert | 4096 | 0% |

Playouts stop at the remaining-tile action bound. A capped or budget-cut playout is scored from
the acting player's perspective using pip count, tiles remaining, and playable-tile mobility.
Terminal scores use the win, the loss, or the pip result when the boneyard is empty and neither
seat can place. This launch build is the draw game only; it does not offer a separate block
variant. Any double outranks any mixed tile when choosing the opening lead. Search seeds combine
the match seed, action count, seat, and strength. A sampled position uses the acting seat as the
turn, so a pass by the other seat does not make the sample invalid.

## Harness

`DominoesAiTest` runs Medium against Easy in each test run. `WITGRID_SLOW_TESTS` enables all pairs. A match that is still ongoing at the move limit is a failure.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 74 | 26 | 0 |
| Hard vs Medium | 63 | 37 | 0 |
| Expert vs Hard | 61 | 38 | 1 |

Slowest Expert move: 810 ms with no other heavy job on the PC (1,096 ms in an earlier run beside other jobs).

Result: Pass, with little margin: Expert against Hard is one win above the limit, and the slowest move is close to one second. Measure the move time on a phone.
