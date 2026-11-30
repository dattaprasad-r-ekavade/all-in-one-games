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

`DominoesAiTest.mediumBeatsEasyInOneHundredHarnessGames` compares Easy and Medium over 100 games
with seed 61 in the normal test run. The full ladder is guarded by `WITGRID_SLOW_TESTS` and compares
each adjacent strength pair over 100 games. Both report their win, loss, and draw counts and fail if
the stronger tier wins 60 or fewer games.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | Not measured | Not measured | Not measured |
| Hard vs Medium | Not measured | Not measured | Not measured |
| Expert vs Hard | Not measured | Not measured | Not measured |

Slowest Expert move: **to be measured**.

This worktree has no JDK, so the harness and timing were not run here. Run the full ladder with
`WITGRID_SLOW_TESTS` set on the harness PC and replace the pending values with the printed results.
