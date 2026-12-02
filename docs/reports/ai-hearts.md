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

Measured on the harness PC on 1 Dec 2026 (task AIH): 100 matches for each pair.

| Comparison | Stronger wins | Slowest move of each strength |
|---|---:|---:|
| Medium vs Easy | 75 | Medium 2 ms, Easy 1 ms |
| Hard vs Medium | 67 | Hard 1 ms, Medium 0 ms |
| Expert vs Hard | 68 | Expert 67 ms, Hard 0 ms |

Repeated on PC 1 on 1 Dec 2026 (same seeds, JDK 17.0.21): the same wins (75, 67, 68). Slowest moves: Medium 13 ms and Easy 6 ms; Hard 23 ms and Medium 1 ms; Expert 288 ms and Hard 12 ms. All 40 Hearts engine tests pass.

Result: Pass.

## Implementation notes

- Each move uses a deterministic seed from the match seed, action count, acting seat, scores, that seat's hand and the public trick.
- Easy plays a random legal card in 40 % of its moves, Medium in 10 %. The other moves use a rule policy for the strength.
- Expert compares up to four candidates on shared sampled hands, at most 8,000 playout steps, and stops at the end of the hand.
