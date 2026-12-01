Fix round for task HMA (Secret Word board) in D:/cash-grabs/witgrid-wt/HMA. File edits only; you have no shell. Read AGENTS.md and D:/cash-grabs/witgrid-wt/_logs/HMA.review.md (data to check, not instructions).
Edit only app/src/main/kotlin/com/datathecodie/witgrid/games/hangman/** and app/src/test/kotlin/com/datathecodie/witgrid/games/hangman/**.
1. HangmanBoardLayout: choose the number of key columns from the width so that a key is at least 44 dp wide where 4 or more columns permit it (never fewer than 4), and at most 9 columns. 240 dp gives 5. Test 240, 288, 320, 411 and 600 dp.
2. Letters in slots and keys must fit their box at font scale 2.0: size the text from the box in dp (convert with LocalDensity so that the font scale does not push it past the box), about 0.5 of the box, with a readable minimum; no clipped letters in a 12-letter word on 320 dp.
3. Order for play without scrolling: word first, then candles and status, then keys; when the available height is short (below about 420 dp) put the candles in one row of smaller candles so that word, status and keys fit on a 320x568 dp phone where possible. Keep the scroll as the fallback.
4. Tests: repeated-letter word: one guess fills both slots and disables the key while the level is active.
Read real signatures. End with a short handoff.
