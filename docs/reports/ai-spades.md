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

Not measured in this worktree: the task environment explicitly prohibits running Gradle or tests.
Run the opt-in harness on the owner's build PC and replace the pending cells with its printed
results before closing the performance review.

| Stronger pack | Weaker pack | Stronger wins | Slowest move |
|---|---|---:|---:|
| Medium | Easy | Pending owner run | Pending owner run |
| Hard | Medium | Pending owner run | Pending owner run |
| Expert | Hard | Pending owner run | Pending owner run |

The target is more than 60 wins in each 100-game comparison and a slowest move below 1 second on
the harness PC.
