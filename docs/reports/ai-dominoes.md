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
Terminal scores use the actual win, loss, or blocked-game result. Search seeds combine the match
seed, action count, seat, and strength.

## Harness

`DominoesAiTest.eachStrengthBeatsThePreviousStrengthInOneHundredHarnessGames` compares each
adjacent strength pair over 100 games with seed 61. It prints each pair's win, loss, and draw counts
and the slowest measured Expert move; it fails if a stronger tier wins 60 or fewer games or if an
Expert move takes at least one second.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | Not measured | Not measured | Not measured |
| Hard vs Medium | Not measured | Not measured | Not measured |
| Expert vs Hard | Not measured | Not measured | Not measured |

Slowest Expert move: **not measured**.

This worktree has no JDK, so the harness and timing were not run here. The owner should run
`./gradlew :engine:test` on the harness PC and replace the pending values with the printed results.
