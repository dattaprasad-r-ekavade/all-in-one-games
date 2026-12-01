Expert was tied with Hard because both strengths were scoring the same short random playouts. Ludo now picks tokens with a direct policy, and each strength prices the board differently.

The old search cut a playout off after 80 steps, and a Ludo match is much longer than that, so almost every sample stopped on the same progress estimate. Extra playouts did not change the ranking. Hard already played a near-best token 80% of the time, and many rolls leave only one legal token, so that gap showed up as 54 wins for Expert in the 100-match run.

`LudoPolicy` scores only the tokens on the board and the roll already showing. It does not read the match seed, so a future die cannot change the move. Easy brings a token out and pushes the rearmost one, and it still finishes, enters home, and captures a token near home. Medium races and captures. Hard keeps a safe square and pays a flat price for a landing an opponent can reach. Expert's price grows with the progress that landing would lose, and it stays above a full track step, so Expert will not march a leader onto a square one opponent can hit when another token has a calm square.

The ladder test plays all three pairs, prints each pair plus the slowest move of each strength, and then applies the same "more than 60 wins" checks. Hand-made positions cover capture, threat count, the safe square, the leader step, leaving the yard, and a changed match seed.

## Handoff: AIL
Status: done
Changed: `engine/src/main/kotlin/com/datathecodie/witgrid/engine/ludo/LudoAi.kt`, `engine/src/main/kotlin/com/datathecodie/witgrid/engine/ludo/LudoPolicy.kt`, `engine/src/test/kotlin/com/datathecodie/witgrid/engine/ludo/LudoAiTest.kt`, `engine/src/test/kotlin/com/datathecodie/witgrid/engine/ludo/LudoPolicyTest.kt`
Commands run: `.\gradlew.bat :engine:test --tests com.datathecodie.witgrid.engine.ludo.* --no-daemon -q` -> not run (file-edit mode; lead compiles and measures)
Decisions: Replaced shared Monte Carlo with a Ludo-only score. No weaker-move coin flip, because on this ranking the second token is often the safer one, and playing it at random would pull Hard toward Expert. Strength is which terms are included. Expert's threat price is above the largest one-roll track gain; Hard's flat price is 500, under that long step and above a short one. Easy's yard bonus beats a capture below progress 36 and loses to a capture at 36 or more.
Open questions: none
