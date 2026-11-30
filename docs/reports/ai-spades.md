# Spades AI report

The Spades computer uses determinised Monte Carlo search for bids and card play. Each sample keeps
the acting seat's hand, completed public plays, and the current trick fixed, then deals unseen cards
among the other seats. Rollouts stop at the remaining-action cap and estimate the final partnership
score. The search seed comes from the saved match seed and action count.

## Harness

`SpadesAiHarnessTest` compares adjacent strengths over 100 complete matches per pair. It alternates
which partnership receives the stronger setting. It prints the stronger partnership's win rate and
the slowest single move call. Draws do not count as wins. The test is opt-in because it runs 300 full
matches:

```powershell
$env:WITGRID_SPADES_AI_HARNESS = "1"
.\gradlew.bat :engine:test --tests "com.datathecodie.witgrid.engine.spades.SpadesAiHarnessTest"
```

## Results

Not measured in this worktree: the task environment explicitly has no JDK and prohibits running
Gradle or tests. Run the opt-in harness on the owner's build PC and replace the pending cells with
its printed results before merging.

| Stronger pack | Weaker pack | Stronger wins | Slowest move |
|---|---|---:|---:|
| Medium | Easy | Pending owner run | Pending owner run |
| Hard | Medium | Pending owner run | Pending owner run |
| Expert | Hard | Pending owner run | Pending owner run |

The target is more than 60 wins in each 100-game comparison and a slowest move below 1 second on
the harness PC.
