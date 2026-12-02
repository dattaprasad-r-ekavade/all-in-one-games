## Review: HMA

Verdict: fix first

Blockers:

1. [HangmanBoardLayout.kt:20](/D:/cash-grabs/witgrid-wt/HMA/app/src/main/kotlin/com/datathecodie/witgrid/games/hangman/HangmanBoardLayout.kt:20) fixes the keyboard at six columns. At a 240 dp board width, which the small-phone landscape layout can reach, keys are only 36.7 dp wide. Five columns fit at 44.8 dp per key with the same gaps. Wrap the keyboard to fewer columns to meet the card’s 44 dp requirement where space permits.

Suggestions:

- [HangmanBoardTest.kt:91](/D:/cash-grabs/witgrid-wt/HMA/app/src/test/kotlin/com/datathecodie/witgrid/games/hangman/HangmanBoardTest.kt:91) covers 320 dp and 288 dp widths. Add a narrower case that verifies both wrapping and the minimum key size.
- [HangmanBoardTest.kt:21](/D:/cash-grabs/witgrid-wt/HMA/app/src/test/kotlin/com/datathecodie/witgrid/games/hangman/HangmanBoardTest.kt:21) uses a word with distinct letters. Use a repeated-letter word and assert that one guess fills both slots and disables that key while the level is still active.