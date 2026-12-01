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

Latest available harness output on 1 Dec 2026, 100 matches per pair. These measurements predate
the AIS fixes below; the harness could not be rerun because the Gradle wrapper distribution was not
available offline and network access was denied.

| Comparison | Stronger wins | Win rate | Slowest stronger move | Slowest weaker move |
|---|---:|---:|---:|---:|
| Medium over Easy | 100/100 | 100.0% | 26 ms | 8 ms |
| Hard over Medium | 46/100 | 46.0% | 5 ms | 5 ms |
| Expert over Hard | 76/100 | 76.0% | 60 ms | 0 ms |

Slowest move by strength: Easy 8 ms, Medium 26 ms, Hard 5 ms, Expert 60 ms.

Result: **Fail — Hard over Medium** (46/100; must exceed 60/100). Updated measurements are pending a
successful harness run.
