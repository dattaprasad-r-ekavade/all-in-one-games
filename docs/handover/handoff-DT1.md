Device smoke coverage for the expansion games is in `app/src/androidTest`, and the existing instrumented tests now follow the current play screen and registry sizes. This mode only allows file edits, so nothing was compiled or committed.

`ExpansionSmokeTest` walks `GameRegistry`, `PlayRegistry`, and `MatchRegistry`. Each Easy and Expert board is opened at 320 dp and 411 dp, in light and dark, at font scales 1.0 and 2.0. The test checks that the board slot is on screen with a non-zero size. Levels come from `generate` or `newMatch`, not from the shared bank caches. For Family B solo games, `hintAction` is applied until the level ends or 20 moves pass, and that board is shown again. There are no fixed sleeps.

`PlayScreenLayout` no longer takes `onCheck`, so those calls were removed. The hint route now opens the mistake hint directly from a wrong entry. The play-layout shot count follows the current size of `GameRegistry`.

## Handoff: DT1
Status: done
Changed: `app/src/androidTest/kotlin/com/datathecodie/witgrid/smoke/ExpansionSmokeTest.kt`, `app/src/androidTest/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayLayoutMatrixTest.kt`, `app/src/androidTest/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayIntroLayoutTest.kt`, `app/src/androidTest/kotlin/com/datathecodie/witgrid/ui/screens/play/HintRouteTest.kt`, `app/src/androidTest/kotlin/com/datathecodie/witgrid/games/BoardVisualsTest.kt`, `app/src/androidTest/kotlin/com/datathecodie/witgrid/games/mosaic/MosaicBoardTest.kt`, `app/src/androidTest/kotlin/com/datathecodie/witgrid/screenshots/ScreenshotCaptureTest.kt`
Commands run: `:app:compileDebugAndroidTestKotlin` -> not run (lead batch gate)
Decisions: Family B solo games are `PlayRegistry`, because `hintAction` is on `PlayEngine`. `GameRegistry` boards are opened from `generate` with no hint line. `MatchRegistry` uses `newMatch`. The portrait height is 800 dp so 320 dp and 411 dp stay portrait and the board slot can stay non-zero at font scale 2. The same seed, 1, is used for every generated level and match.
Open questions: none
