## Review: WSA

Verdict: fix first

Blockers:

1. [WordSearchBoard.kt:206](D:/cash-grabs/witgrid-wt/WSA/app/src/main/kotlin/com/datathecodie/witgrid/games/wordsearch/WordSearchBoard.kt:206) uses the last newly visited cell as the drag endpoint. The shared gesture handler deduplicates visited cells, so dragging across `C A T X` and backing up to `T` leaves the preview and submitted selection ending on `X`. Use the current cell for preview and the release cell for commit.
2. [WordSearchBoardInput.kt:61](D:/cash-grabs/witgrid-wt/WSA/app/src/main/kotlin/com/datathecodie/witgrid/games/wordsearch/WordSearchBoardInput.kt:61) redraws each found word at the solver’s first match. In the committed Easy puzzle `WS-EASY-4f7cd279025e37d0`, selecting `CAT` at row 6, columns 4–6 crosses it off but draws the line at row 4, columns 3–5. The card requires the selected line to stay where the player found it.

Suggestions:

- Add regression tests for dragging past a word and returning to its last letter, and for finding a word at its second valid location. The existing fixture test passes endpoints directly and uses words that each occur once.
- Confirm the two-level interstitial default with the lead. Plan §17.5 gives no interval.

All changed files are within the WSA scope. I found no separate AGENTS.md §5 violations. No files were changed. The Gradle gate was left to the lead.