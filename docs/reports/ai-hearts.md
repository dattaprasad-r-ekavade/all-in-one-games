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

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 90 | Not recorded | Not recorded |
| Hard vs Medium | Not run | Not run | Not run |
| Expert vs Hard | Not run | Not run | Not run |

Slowest move: 5,661 ms (Medium against Easy).

Result: **Fail:** a move took more than one second. The harness stopped there, so the other pairs have no result.

## Implementation notes

- Each move uses a deterministic seed from the match seed, action count, acting seat, scores, that seat's hand and the public trick.
- Hidden hands are canonicalized before shuffling while preserving the acting seat's cards, and every other seat's private pass selection is resampled from its sampled hand.
- Playouts stop at a nonterminal hand boundary and evaluate the settled round scores without inspecting any undealt next-round deal.
- Passing search considers eight deterministic high-risk candidate passes so each strength can sample complete pass sequences within its node budget.
