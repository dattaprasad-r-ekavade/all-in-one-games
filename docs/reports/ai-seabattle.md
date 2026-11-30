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

## Measurements

Not measured in this environment: it has no JDK, and the task instructions prohibit running the
build or tests. Record the three harness win rates and the slowest `computerAction` time here when
the owner runs the engine tests on the harness PC.
