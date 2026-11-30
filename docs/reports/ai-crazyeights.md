# Crazy Eights AI report

The engine uses determinised Monte Carlo search at the four configured strengths. Each simulation
keeps the acting player's hand and the public discard visible, then deals the remaining unknown
cards across the other hands and stock. Playouts are capped at 96 actions and score a weighted gap
between the acting player's hand size and the average and nearest opponent hand sizes. The search
seed is the match seed XOR the move count, so the same saved position returns the same recommendation.

The 100-match harness is in
`engine/src/test/kotlin/com/datathecodie/witgrid/engine/crazyeights/CrazyEightsAiTest.kt`. It
compares adjacent strengths with two seats per strength, alternates the seats, and prints each
strength team's win count and the slowest AI move time.

| Comparison | Stronger wins / 100 | Slowest move |
|---|---:|---:|
| Medium vs Easy | Not measured | Not measured |
| Hard vs Medium | Not measured | Not measured |
| Expert vs Hard | Not measured | Not measured |

This report has no measured rates or timings yet. The task environment has no JDK and explicitly
prohibits running Gradle, Java, Kotlin, or tests. Run `./gradlew :engine:test` on the harness PC and
replace this note with its printed results before closing the performance review.
