Secret Word now has a board and the game files in this worktree. The lead still compiles, registers the game, and commits.

The board shows one blank for each letter, a candle row that burns one step for each wrong letter, and an A to Z key grid. Used keys differ by shape as well as colour: a rounded square, a circle, or a diamond with a cross. A loss leaves unguessed letters blank so Continue can still be used. Continue adds one unburned candle and one more wrong guess. TalkBack reads each blank or letter, and each keyΓÇÖs state.

Plan 17.5 does not name an ad interval. The module uses every second level, the same interval as the other solo games.

## Handoff: HMA
Status: done
Changed: `app/src/main/kotlin/com/datathecodie/witgrid/games/hangman/**`, `app/src/test/kotlin/com/datathecodie/witgrid/games/hangman/**`, `app/src/main/res/values/strings_hangman.xml`
Commands run: `.\gradlew.bat :app:testDebugUnitTest --tests 'com.datathecodie.witgrid.games.hangman.*' --no-daemon -q` -> not run (file-edit mode; lead compiles); `./gradlew :app:testDebugUnitTest` -> not run (lead batch gate); `./gradlew check` -> not run (lead batch gate)
Decisions: Interstitial interval is 2, because plan 17.5 has no ads column and the other Family B solo games use every second level. Hint cells are A = 0 through Z = 25. Candles and keys snap to the new step in both motion settings, so there is no burn animation to shorten. The display name is Secret Word. A store and trademark search was not run in this mode.
Open questions: The lead still registers the module, name and rules maps, Home motif, result thumbnail, and `LocalHangmanBoardOptions`. `hangman` is not in `gamesWithTallBoard`, so the play host may place the board in a square. The board scrolls inside that square. Confirm the ad interval of 2 if that should be every level instead.
