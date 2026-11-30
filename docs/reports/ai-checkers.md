# Checkers AI report

The Checkers x2 AI uses the shared iterative-deepening alpha-beta search with deterministic
move ordering and a position-derived seed. Its evaluation scores material, man advancement,
and central control. Hints use the same Expert search as the computer move hook.

## Strength comparison

Harness status: to be measured. The gated harness test runs 100 games for each adjacent strength pair, using
`compareStrengths(CheckersEngine, stronger, weaker, games = 100, seed = 42)`. The lead review
note for Family C says not to claim that Expert never loses a won position for Checkers.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | Not measured | Not measured | Not measured |
| Hard vs Medium | Not measured | Not measured | Not measured |
| Expert vs Hard | Not measured | Not measured | Not measured |

## Move time

Slowest Expert move: not measured. This environment has no JDK, so the owner must run the
harness on the harness PC and record the comparison rates and slowest Expert move time here.
