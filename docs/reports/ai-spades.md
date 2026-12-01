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

Latest successful harness run on 1 Dec 2026, 100 matches per pair. These measurements include the
Hard reduced-budget play search, but predate the later six-sample Hard bid search. That final bidding
tweak could not be measured because Gradle then failed to acquire the worktree file-hash lock.

| Comparison | Stronger wins | Win rate | Slowest stronger move | Slowest weaker move |
|---|---:|---:|---:|---:|
| Medium over Easy | 100/100 | 100.0% | 39 ms | 14 ms |
| Hard over Medium | 60/100 | 60.0% | 73 ms | 0 ms |
| Expert over Hard | 65/100 | 65.0% | 74 ms | 42 ms |

Slowest move by strength in this run: Easy 14 ms, Medium 39 ms, Hard 73 ms, Expert 74 ms. The
harness fails because Hard must win more than 60/100, not exactly 60/100. The final Hard bidding
refinement is unmeasured. The same test command also reported a failure in the existing Expert
bag-avoidance assertion (`expertLooksPastTheCurrentTrickToAvoidATenBagPenalty`), which expected the
Expert to play the heart king but observed the diamond ace.

Result: **Fail — Hard over Medium** (60/100; must exceed 60/100). Final changes need a successful
harness run before they can be considered passing.
