# Sea Battle AI

The opponent and Expert hint use a deterministic hunt-and-target heat map. For each ship length,
the engine counts placements that avoid known misses; placements that include a revealed hit also
add target weight to their unshot cells. The selected shot is always legal. Pack difficulty uses the
shared AI strength presets to choose among the best-ranked cells, with Expert always taking the
highest count. Random choice is seeded from the match seed and current shot set.

The engine records hit feedback separately from shots so the computer and human hint can reason
from revealed information without consulting the hidden fleet. The save codec includes that
feedback.

## Harness

`SeaBattleEngineTest.strongerPacksBeatThePreviousPackAcrossOneHundredSeededMatches` runs each
adjacent strength pair through the standard 100-match harness (seed `52001`) and requires the
stronger pack to win more than 60 matches. The test also exercises the seeded seat swap.

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 90 | 10 | 0 |
| Hard vs Medium | 70 | 30 | 0 |
| Expert vs Hard | 73 | 27 | 0 |

Slowest Expert move: 1 ms.

Result: Pass.
