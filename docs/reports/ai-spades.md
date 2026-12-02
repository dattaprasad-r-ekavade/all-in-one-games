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

Measured on PC 1 on 1 Dec 2026 after the lead review (JDK 17.0.21, harness seeds unchanged, 100 partner matches per pair).

| Comparison | Stronger wins | Win rate | Slowest stronger move | Slowest weaker move |
|---|---:|---:|---:|---:|
| Medium over Easy | 100/100 | 100.0% | 0 ms | 0 ms |
| Hard over Medium | 76/100 | 76.0% | 35 ms | 0 ms |
| Expert over Hard | 65/100 | 65.0% | 52 ms | 44 ms |

All 47 Spades engine tests pass.

Lead review notes: the test `expertLooksPastTheCurrentTrickToAvoidATenBagPenalty` expected the wrong card (seat 1's club ace wins the trick and its last card must be the heart queen, so keeping the heart king takes the tenth bag); it now expects the heart king. The round 3 shortcut `expertBagProtection` (throw the highest card that loses the current trick) was removed: it skipped Expert's look-ahead and took that bag. Expert's search, which charges carried bags, finds the right card.

Result: Pass.
