# Chain Burst AI

## Search

The opponent uses the shared iterative-deepening alpha-beta search with the four shared node
budgets and weaker-move rates. Move ordering puts immediate explosions and developed cells first.
The integer evaluation rewards controlled cells, held orbs, and cells one orb from critical mass;
terminal wins and losses are scored by the shared search. The seed combines the match seed and
the current move count, so a saved position makes the same choice on every device.

Hints call the same engine hook at Expert strength. Engine tests cover legal and repeatable choices
for every pack and verify the hint matches the Expert action.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 97 | 3 | 0 |
| Hard vs Medium | 85 | 15 | 0 |
| Expert vs Hard | 97 | 3 | 0 |

Slowest Expert move: 24 ms.

Result: Pass.
