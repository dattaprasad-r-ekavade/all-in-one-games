Notes from the lead for UX6G (one batch of card UX6; the batch list is in docs/reports/ux6-batches.md, copied below):
- Fix every finding in your batch table, after checking it in the code. None in this batch waits for an owner decision.
- UX4 (font sizes) is merged on main: use the type roles in ui/theme/Type.kt and boardGlyphStyle for any text you touch; do not add .sp literals.
- UX3B is merged on main: every board has a BoardWithHighlight override that marks the computer's last move for one second, and Dots and Boxes lines now have owners (DotsBoxesState.lineOwners: 0 neutral, 1 you, 2 computer). Keep that code working; build the ownership marks on top of it.
- Ownership marks must not rely on colour alone (owner feedback: it was not clear which entries were the computer's and which the player's). Use a shape or pattern difference plus a short You / Computer legend using strings.
- Chain Burst #2: if the fix needs an engine rule change in engine/, do not change the engine; fix only the drawing (cap drawn orbs at the cell's critical mass) and describe the engine point in the handoff.
- Change only the files in your batch's Owns line. Keep user-visible text in strings xml files (the Owns line lists strings_mancala.xml; if you need strings for another game, put them in that game's strings_<game>.xml and name it in the handoff). No new libraries.
- Add or update a unit test for each behaviour you change.

### UX6G - Board games: marks and ownership

Owns: `app/src/main/kotlin/com/datathecodie/witgrid/games/fourinrow/**`; `app/src/main/kotlin/com/datathecodie/witgrid/games/mancala/**`; `app/src/main/res/values/strings_mancala.xml`; `app/src/main/kotlin/com/datathecodie/witgrid/games/dotsboxes/DotsBoxesBoardInput.kt`; `app/src/main/kotlin/com/datathecodie/witgrid/games/chainburst/**`

| # | Source (audit-ui `<Page>` #n or audit-expansion `<Game>` #n) | Severity | Finding (one line) | File:line | Fix (one line) | Decision? |
|---|---|---|---|---|---|---|
| 1 | audit-expansion Four in a Row #1 | major | Player and computer discs are identical circles distinguished only by color. | `FourInRowBoard.kt:68–80` | Use distinct marks or shapes and add a You/Computer legend. | No |
| 2 | audit-expansion Four in a Row #2 | major | TalkBack does not describe the discs in a column or say when the column is full. | `FourInRowBoard.kt:86–101` | Describe the column’s contents and full state. | No |
| 3 | audit-expansion Four in a Row #3 | minor | Empty board holes are nearly invisible in the dark theme. | `FourInRowBoard.kt:73–79` | Draw a clear, full-strength outline for each empty hole. | No |
| 4 | audit-expansion Mancala #2 | minor | North and South store labels do not tell players which store is theirs. | `MancalaBoard.kt:60–67`; `strings.xml:534–537` | Label the stores You and Computer in speech and on screen. | No |
| 5 | audit-expansion Dots and Boxes #2 | minor | Taps can snap to a neighboring line, and the resulting move cannot be undone. | `DotsBoxesBoardInput.kt:12–46` | Accept a tap only when one line is a clear nearest choice. | No |
| 6 | audit-expansion Chain Burst #1 | major | Human and computer orbs use the same circles and rely on hue alone for ownership. | `ChainBurstBoard.kt:63–75, 90–117` | Add a non-color ownership mark and improve dark-theme color contrast. | No |
| 7 | audit-expansion Chain Burst #2 | minor | A winning cascade can leave a cell displaying more orbs than its critical mass. | `ChainBurstBoard.kt:104–117`; `ChainBurstRules.kt:55` | Resolve the full cascade and draw no more than the cell’s valid orb count. | No |

