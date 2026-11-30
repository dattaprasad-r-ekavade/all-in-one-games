# Hearts AI

## Harness

`HeartsAiHarnessTest` compares adjacent strengths across 100 full four-seat matches per pair. Two
seats use the stronger setting and two use the weaker setting, alternating seats across games. It
prints the stronger seats' win rate and the slowest single move call. The test is opt-in because it
runs 300 complete matches:

```powershell
$env:WITGRID_HEARTS_AI_HARNESS = "1"
.\gradlew.bat :engine:test --tests "com.datathecodie.witgrid.engine.hearts.HeartsAiHarnessTest"
```

## Harness results

Not measured in this worktree. The requested machine constraint forbids running Gradle or tests, so
the 100-game strength comparisons and slowest-move timing remain pending for the owner's build PC.

| Comparison | Higher-strength wins out of 100 | Slowest move |
|---|---:|---:|
| Medium vs Easy | Pending | Pending |
| Hard vs Medium | Pending | Pending |
| Expert vs Hard | Pending | Pending |

The target is more than 60 wins in each 100-game comparison and a slowest move below 1 second on
the harness PC.

## Implementation notes

- Each move uses a deterministic seed from the match seed, action count, acting seat, scores, that seat's hand and the public trick.
- Hidden hands are canonicalized before shuffling while preserving the acting seat's cards, and every other seat's private pass selection is resampled from its sampled hand.
- Playouts stop at a nonterminal hand boundary and evaluate the settled round scores without inspecting any undealt next-round deal.
- Passing search considers eight deterministic high-risk candidate passes so each strength can sample complete pass sequences within its node budget.
