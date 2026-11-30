# Chess AI report

The chess lane uses the shared iterative deepening alpha-beta search and node budgets for Easy,
Medium, Hard, and Expert. Evaluation scores material, piece activity, castling rights, check, and
the side to move using integer arithmetic. Expert hints call the same Expert search as the computer
player. Each move's search seed includes the match seed, position history, and halfmove clock.

## Harness results

The engine test `ChessAiTest.strongerPacksBeatThePreviousPackInOneHundredSeatSwappedGames`
plays 100 games for each adjacent pair of strengths, swaps the seats, and prints both win rates,
draw rates, and the slowest observed move for each strength. It checks that the stronger strength
wins more than 60 games in each comparison.

Measurements are pending. This worktree has no JDK, so the required harness could not be run here.
The owner should run `./gradlew :engine:test` and copy the three comparison lines and four slowest
move times from the test output into this section before treating the performance criterion as
verified.
