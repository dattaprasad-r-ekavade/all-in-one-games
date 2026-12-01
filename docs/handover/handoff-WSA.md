Word Search now has its board, game module, strings, and JVM tests. The lead still has to compile, register the game, and commit.

The board drags or taps from the first letter to the last. The line snaps to the nearest direction that pack allows and stays on the grid. A miss clears with no penalty. A found word keeps its line, an underline, and end dots, and the word is crossed out in the list. The list wraps when the screen is tall enough and otherwise scrolls in one row, so a 14 by 14 grid can still use the width on a 320 dp phone. Letters scale down to the cell. TalkBack reads each cell as its letter, row, column, and found state, and each listed word as found or not found.

## Handoff: WSA
Status: done
Changed: `app/src/main/kotlin/com/datathecodie/witgrid/games/wordsearch/**`, `app/src/test/kotlin/com/datathecodie/witgrid/games/wordsearch/**`, `app/src/main/res/values/strings_wordsearch.xml`
Commands run: `./gradlew :app:testDebugUnitTest --tests com.datathecodie.witgrid.games.wordsearch.*` -> not run (lead compiles); `./gradlew :app:testDebugUnitTest` -> not run (lead batch gate); `./gradlew check` -> not run (lead batch gate)
Decisions: Plan 17.5 does not name an ad interval, so `interstitialRule` is 2, the same as the other Family B solo lanes. Category is LOGIC, as this card requires. The board draws square grids only, which is what every pack generates. A wrong line is not sent to the engine, so a miss cannot throw or cost a life.
Open questions: The play host still forces a square for this game, and hint highlighting does not yet map `Select` onto cells. Both sit outside this card's files, so the lead's registration pass needs to add the module, the name and rules maps, and those two host hooks. A tall board slot would let the word list wrap under a full-width grid.
