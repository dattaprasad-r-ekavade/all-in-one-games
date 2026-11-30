# Spades AI report

The Spades computer uses determinised Monte Carlo search for card play and a strength-aware hand
estimator for bidding, across cumulative 200-point matches with bags. Each play sample keeps the
acting seat's hand, completed public plays, publicly revealed void suits, and the current trick
fixed, then deals unseen cards among the other seats while respecting void constraints. Rollouts
stop at a nonterminal hand boundary (evaluating settled scores and bags without inspecting the next
undealt deal) or at the remaining-action cap. The search seed comes from the saved match seed, hand
number, and action count.

## Harness

`SpadesAiHarnessTest` compares adjacent strengths over 100 complete matches per pair. It alternates
which partnership receives the stronger setting. It prints the stronger partnership's win rate and
the slowest single move call. The test is opt-in because it runs 300 full matches:

```powershell
$env:WITGRID_SPADES_AI_HARNESS = "1"
.\gradlew.bat :engine:test --tests "com.datathecodie.witgrid.engine.spades.SpadesAiHarnessTest"
```

## Results

Measured on the harness PC on 1 Dec 2026 (R9): 100 matches for each pair.

| Comparison | Stronger wins | Weaker wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | 57 | Not recorded | Not recorded |
| Hard vs Medium | Not run | Not run | Not run |
| Expert vs Hard | Not run | Not run | Not run |

Slowest move: 69 ms (Medium against Easy).

Result: **Fail:** Medium wins 57 of 100 against Easy; more than 60 is necessary. The harness stopped there.
