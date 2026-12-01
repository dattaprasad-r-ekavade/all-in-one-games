Crazy Eights no longer picks moves with random playouts. Each strength now has its own shedding policy, and the harness records all three matchups before it asserts.

Medium was beating Easy only 52 times out of 100 because both packs used the same Monte Carlo search. Random playouts in a shedding game mostly sample legal cards, and the hand-size estimate does not make a longer search pick better plays. The harness stopped on that pair, so Hard and Expert never ran.

The new ladder in `CrazyEightsPolicy` uses only the acting hand, the discard, and public hand sizes:

- **Easy** stays on the active suit and keeps wilds.
- **Medium** switches into its longest suit, and plays the Easy card 30% of the time when that card is worse.
- **Hard** also refuses to give a one-card seat the turn, and plays the Medium card 15% of the time when that card is worse.
- **Expert** also blocks a two-card seat, names a depleted suit against a short seat, and keeps a rank that can change suit later.

A one-card win is always taken. Swapping hidden cards or the stock order does not change the move. `determinise` and `applySimulated` are unchanged for the existing tests. The strength harness prints all three pairs, including the slowest move of each strength, and only then asserts more than 60 wins.

Win rates were not measured here.

## Handoff: AIC
Status: done
Changed: `engine/src/main/kotlin/com/datathecodie/witgrid/engine/crazyeights/CrazyEightsAi.kt`, `engine/src/main/kotlin/com/datathecodie/witgrid/engine/crazyeights/CrazyEightsPolicy.kt`, `engine/src/test/kotlin/com/datathecodie/witgrid/engine/crazyeights/CrazyEightsAiTest.kt`, `engine/src/test/kotlin/com/datathecodie/witgrid/engine/crazyeights/CrazyEightsPolicyTest.kt`
Commands run: `.\gradlew.bat :engine:test --tests 'com.datathecodie.witgrid.engine.crazyeights.*' --no-daemon -q` -> not run (file-edit mode; lead compiles and commits)
Decisions: Replaced shared random playouts with a game-local policy. Easy has no opponent reading. Medium adds suit control and a 30% fallback to Easy. Hard adds a one-card block and a 15% fallback to Medium. Expert adds a two-card block, discard denial, and bridge keeping, with no fallback. Hand sizes are treated as public; card identities and stock order are not. The harness still requires more than 60 wins out of 100. Weak-move percents were not tuned against a harness run.
Open questions: none
