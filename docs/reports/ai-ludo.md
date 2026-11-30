# Ludo AI harness

The harness compares adjacent strengths in 100 four-seat matches. Two seats use the stronger
strength and two use the weaker strength; their seats alternate between even and odd match seeds.
A match is limited to 1,000 applied actions. Easy versus Medium runs normally; the full ladder
requires `WITGRID_SLOW_TESTS`. The test prints stronger-seat wins, weaker-seat wins, and draws.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 74 | 24 | 2 |
| Hard vs Medium | 74 | 26 | 0 |
| Expert vs Hard | 54 | 42 | 4 |

Slowest Expert move: not measured.

Result: **Fail:** Expert wins 54 of 100 against Hard; more than 60 is necessary.
