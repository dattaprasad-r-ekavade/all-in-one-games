# Dots and Boxes AI report

The engine uses the shared alpha-beta search with the four `AiStrength.forPack` budgets. Its
position score counts boxes already owned and uses the lengths of connected runs of two-sided
boxes when no safe edge remains. Move ordering checks box captures before lines that create new
three-sided boxes. The tie-break seed is the match seed xor the turn count, so a saved match keeps
the same search choice.

## Harness results

Not measured on the DB2 machine because it has no JDK and this task explicitly forbids running
build or test commands. The owner should run the 100-game `compareStrengths` harness for each
adjacent pack pair and record the first-strength win rate below. Each comparison should use a
fixed board size for both strengths; the harness `setupStrength` parameter controls that size.

| Stronger vs weaker | Board size | Stronger wins / 100 | Result |
|---|---:|---:|---|
| Medium vs Easy | pending | pending | pending |
| Hard vs Medium | pending | pending | pending |
| Expert vs Hard | pending | pending | pending |

Slowest Expert move on the harness PC: pending measurement.
