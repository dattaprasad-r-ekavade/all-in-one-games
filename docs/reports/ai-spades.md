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

Latest completed harness run on 1 Dec 2026, 100 matches per pair, using the round 3 bag liability estimate and Expert candidate retention. The run stopped with the first failing assertion after printing all pair measurements. The later direct Expert bag protection change was made after this run and is unmeasured.

| Comparison | Stronger wins | Win rate | Slowest stronger move | Slowest weaker move |
|---|---:|---:|---:|---:|
| Medium over Easy | 100/100 | 100.0% | 21 ms | 5 ms |
| Hard over Medium | 59/100 | 59.0% | 27 ms | 0 ms |
| Expert over Hard | 58/100 | 58.0% | 53 ms | 15 ms |

Slowest move by strength in this run: Easy 5 ms, Medium 21 ms, Hard 27 ms, Expert 53 ms.

Result: **Fail — Hard over Medium (59/100) and Expert over Hard (58/100)**. The Expert bag-avoidance assertion also failed in that run. Gradle needed a second invocation with the existing cache path because the inherited `GRADLE_USER_HOME` pointed to a non-existent location; no additional harness run was available after the final policy change.