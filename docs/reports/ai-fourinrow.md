# Four in a Row AI report

## Method

The engine uses F3 alpha-beta iterative deepening and the shared Easy, Medium, Hard, and Expert node budgets. Search move ordering prefers the centre columns. The integer position estimate rewards uncontested runs of one to three pieces and centre control, and penalizes the same opportunities for the opponent. Terminal outcomes are handled by alpha-beta.

The AI seed is `match.seed xor occupiedCellCount`, so repeating a position gives the same weakened move choice and later positions use a different seed.

## Strength harness

The test `FourInRowAiTest.everyStrengthBeatsTheStrengthBelowInOneHundredHarnessGames` compares each adjacent strength over 100 games with seats swapped by the shared harness. The required pass threshold is more than 60 wins out of 100 for the stronger strength.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | Not measured | Not measured | Not measured |
| Hard vs Medium | Not measured | Not measured | Not measured |
| Expert vs Hard | Not measured | Not measured | Not measured |

## Slowest move

Not measured. The owner must run the engine tests on the harness PC and record the slowest Expert move time here. The target is under one second with the configured node budget.

## Verification

`./gradlew :engine:test` was not run because this machine has no JDK, as required by the task instructions. The owner should replace the unmeasured entries with the harness output and slowest Expert move time after running the tests.
