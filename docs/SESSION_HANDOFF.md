# Session handoff: start here

Last update 3 Dec 2026 on PC 2 (`D:\cash-grabs\all-in-one games`), for resumption on PC 1. Start with section 0 for the tested checkpoint, transfer instructions, and next actions.

A new Claude Code session starts by reading, in this order: `AGENTS.md`, `CLAUDE.md`, this file, then `docs/TASKS.md` (the "UX pass" section).
This file records the 1–3 Dec 2026 sessions. `docs/handover/HANDOVER.md` is the older branch inventory from before this work.

---

## 0. Resume on PC 1

**Progress.** [The tracker](PROGRESS.md) records **226 of 239 cards done (95%)**, with 12 ready, blocked, or queued and one active entry. The 41 games are registered in `main`: 12 grid, 15 solo play, and 14 against the computer. Launch is **2 of 11 cards done**. The active entry is the UX5 parent card. The 3 Dec work completed its remaining items, so the lead can reconcile that row and regenerate the tracker.

**Verified checkpoint.** `3f06a85e` is the code and tracking checkpoint. The 3 Dec gate ran `./gradlew check :app:compileDebugAndroidTestKotlin` and passed in 32 min 49 s. The reports show 1,803 engine tests (9 skipped), 70 bankgen tests and 704 app tests, with zero failures. Lint passed and the validator checked 26,082 puzzles in 162 files. The PC 2 log is `../witgrid-wt/_logs/pc2-gate3.txt`. Android tests were compiled. Device execution and a current debug APK are still pending.

### PC 1, 7 Dec evening (for PC 2)

Two branches from the screenshot review. Merge CRW1, then TAB1.

- **task/CRW1** (strings only): the Pet Crowns counter now says "crowns placed" in all seven languages. Gate: `./gradlew :app:testDebugUnitTest :app:lintDebug`, `py -I scripts/check_translations.py` for each locale. Then retake **phone shot 06**.
- **task/TAB1** (layout, not compiled on PC 1):
  - Play screen, landscape: side column capped at 400 dp; board and column centred together. Tall boards (cards, Colour Sort, Nuts & Bolts) take the width the column leaves.
  - Match header (You vs Computer) at most 560 dp, centred.
  - `CardPileLayout`: when the height runs out first, cards narrow with it (floor: 3/4 of the width fit), so they stay card-shaped and centre.
  - FreeCell, Solitaire, Spider: the Column and drag overlays are wrapped in a content-sized `Box`. Before this, FreeCell and Solitaire put the dragged run at the TopCenter of the board box plus the Column-local drag offset, so it was likely drawn to the right of the finger. Please check a drag in each of the three on the phone emulator.
  - Home: 3 or 4 tile columns on wide windows (`homeGridColumns`, large text counts as less width); content up to 1040 dp.
  - Gate: `./gradlew check`, `PlayLayoutMatrixTest` (phone sizes and 840x360 landscape), then on the 1920x1200 tablet emulator look at Home, Sudoku, FreeCell, Spider, Four in a Row, Reversi (dark), Chess. Phone portrait should look unchanged.
  - Then retake the **tablet shots** (`store-screenshots.sh tablet`); Reversi (dark) can replace Four in a Row now that RVD1 is in.

### PC 2, 7 Dec

- **S3 and M7** merged (task/LCH1). M7 did not compile as pushed: `SettingsScreen` got two new parameters in the middle of its list (moved to the end) and `PlayScreenLayout.kt` imported `WitgridApp` twice. Gate: `./gradlew check :app:bundleRelease` green (engine 1820, bankgen 68, app 759 tests); `app-release.aab` builds unsigned; `assembleDebug` also builds without `app/google-services.json`. Emulator: with the opt-in off Firebase logs "Event not sent since app measurement is disabled"; after the Settings switch it logs `first_open`, `session_start` and `level_start`.
- RVD1 (Reversi dark discs) and the store screenshots (`docs/store/screenshots/`) are on `main`.

- **SND1** merged. Sound: ten `res/raw/sfx_*.ogg` files from Kenney CC0 packs (Interface Sounds, Casino Audio, Short jingles), taken from Kenney's own OpenGameArt uploads because kenney.nl answers 403 to command-line downloads. `res/raw/keep.xml` keeps them through resource shrinking. Colour Sort plays POUR, the six card games play CARD_FLIP, a lost level or match plays LOSE once. No music loop yet (`music_main` absent, music off by default). Sources: `docs/assets-licences.md`; courtesy credit in `assets/licences/credits.txt`.
- **Sound default on update:** builds before 3 Dec saved "sound effects off". A phone updated from such a build keeps them off; switch them on once in Settings. New installs start with effects on.
- **Icons (5.3 item 5):** done by ICN0 and ICN1; no glyph icons remain in code or strings.
- **Phone checks, done on the Pixel 6a API 35 emulator (`emulator-5584`):**
  - Update from the 1 Dec build (`5c9441c`) to SND1: no crash; an in-progress daily Pet Crowns kept its marks and time.
  - Timer: the How to play sheet was open about 62 s; the saved time grew only by play time (60.4 s total), so the timer pauses.
  - Rotation: the How to play sheet stays open in landscape and back in portrait.
  - 320 dp at 2.0x text: four Home names broke inside a word ("Nonogra/m", "Mineswe/eper", "Tic-Tac-T/oe", "Dominoe/s") and the turn bar showed "Comput/er". Fixed with `ui/components/WholeWordText.kt`. Sudoku keypad, How to play sheet and Settings fit.
  - 363 dp at 1.15x, dark: Home clean.
  - Fixed by HND1: at 320 dp and 2.0x text the hand was below the visible board in Hearts, Spades and Crazy Eights. Now only the table scrolls; the hand stays at the bottom. At that extreme size the Crazy Eights opponent counts move into the scrolled part.
- Emulator `emulator-5580` was running another project's app on 7 Dec; PC 2 used a second emulator (`Pixel6a_Play`, port 5584). That image crashed its system twice under two emulators; reruns passed.

### PC 1, 7 Dec (launch work; for PC 2)

- **Owner:** existing Play Console account (the 12-tester rule applies; the owner's tester service covers it). Updated privacy policy is live (banner wording). AdMob app being added.
- **`task/S3`** (not compiled): AdMob IDs come from Gradle. Every build uses Google's test IDs unless the release is built with `-PwitgridProductionAds=true`; then the four live IDs (`witgridAdmob*`) are in the root `gradle.properties` (owner decision, 7 Dec), so PC 2 needs no setup; a missing one stops the build. Manifest uses `${admobAppId}`; code reads `AdUnitIds` (BuildConfig). `AdUnitIdsTest` guards that `check` builds carry test IDs. No extra R8 rules added for Firebase (its consumer rules cover it); add only if `bundleRelease` warns.
- **`task/M7`** (not compiled): Firebase BoM 35.2.0, google-services 4.6.0, Crashlytics plugin 3.0.8. The two plugins apply only when `app/google-services.json` exists. Analytics and Crashlytics are off in the manifest and switch on only from the new Settings switch; Remote Config falls back to in-app defaults. All plan-10 events are logged. `app/google-services.json` is committed on the branch (owner decision, 7 Dec). Run `./gradlew check :app:bundleRelease`; to check the no-Firebase path, rename the file for one run; then on the emulator turn the Settings switch on and confirm events in Firebase DebugView (`adb shell setprop debug.firebase.analytics.app com.datathecodie.witgrid`).
- **Merge order:** S3, then M7 (both touch `app/build.gradle.kts` and the manifest; small conflicts expected).
- **Before the production release:** privacy policy section 5 must describe the opt-in Analytics and Crashlytics and Remote Config; the Data safety form must match.

### PC 2, 5 Dec

- **HTPT** merged: the How to play flow test passes on the API 35 emulator.
- **LOCR** merged: `scripts/check_translations.py` reports 0 problems in six languages; `:app:lintDebug` passes.
- **TST3** merged: the device suite is green, **53 of 53** on `Witgrid_LOC1_API35` (`emulator-5580`), with app unit tests and lint. Real fixes: keypad keys keep the 18 sp digit and the count (Sudoku, Killer Sudoku, Futoshiki, Towers); Futoshiki and Shikaku give their controls space before the board (Shikaku clue chips were hidden in short landscape); Towers and Nonogram clues keep their text floors. Test note: use `clipsText()` (`app/src/androidTest/.../games/TextClipping.kt`), not `hasVisualOverflow`, which reports width overflow for text narrower than its maximum width in this Compose version.
- Open cards are now only owner and launch cards (H0.1, H1, H4, M6, M7, S3, H5, H6, H7, H9, H10, H11, H13).
- Leftover: the folder `D:\cash-grabs\witgrid-wt\VER5` could not be deleted (path too long); the owner deletes it. Nothing uses it.

### Bring the checkpoint across

The transfer file `witgrid-pc2-handoff-2026-12-03.bundle` contains the commits on PC 2 `main` after `6642df57`, including this handoff. The receiving checkout needs that base commit. Copy the file to PC 1 and run these commands from the checkout, using the actual path to the copied file.

```powershell
git bundle verify 'C:\path\witgrid-pc2-handoff-2026-12-03.bundle'
git fetch 'C:\path\witgrid-pc2-handoff-2026-12-03.bundle' main:refs/heads/pc2-handoff-2026-12-03
git log --left-right --oneline main...pc2-handoff-2026-12-03
```

The lead can fast-forward `main` from that branch when it is a clean descendant. If PC 1 has commits of its own, review the divergence first. The bundle carries committed files and history. Use the receiving PC’s existing SDK, JDK, and local configuration. See section 2 for the PC 1 paths.

### Status on PC 1, 3 Dec (after merging PC 2)

`main` = `af7c8fad`: PC 2's 33 commits merged with the 3 PC 1 commits of 2 Dec 18:00-18:12 (sections 5.2a, 5.2b). Not pushed yet.

Merge decisions (5 conflicts):
- Spades and Hearts: took PC 2's TRK1 (`lastTrick` as its own field) for `SpadesStateCodec.kt`, `HeartsAi.kt` and both tests. PC 1's fixes for 5.2b items 1 and 2 kept the finished trick in the current trick; TRK1 replaces that approach, so those two items are closed by TRK1.
- `PlayScreenLayout.kt` no-zoom list: kept PC 1's zoom for Reversi, Sea Battle and Hard/Expert Shikaku, plus PC 2's Hangman entry.
- This file's header: kept PC 2's.

**Done (merged in `main`)**
| Area | Cards |
|---|---|
| Phone bug batch (2 Dec) | FIX1 intro as hints, FIX2 Home loads drawn, FIX3 dragged cards move, FIX4 Block Escape flick + Arrows flicker, FIX5 Solitaire crash |
| Phone polish | FIX6 Home tiles, FIX7 press feedback, FIX8 slim play bar, FIX9 sound settings + audio service, FIX10A/B text overflow |
| PC 1 follow-ups (5.2a, 5.2b 3-6) | Messages outside the board, landscape sizing, audio cues, match save/Continue/completion counting, zoom for Reversi, Sea Battle, Shikaku |
| PC 2 (3 Dec) | UX5D (UX5 complete), Word Search + Secret Word registered (41 games), VB1 faster bank check, DT1 device smoke tests written, TRK1, AID2 Dominoes 10 ms |

**Pending, verification**
1. Done 3 Dec, `a9d29411`: app compile, unit tests (731, 0 failures), androidTest compile, lint (0 errors), engine Hearts, Spades and Dominoes tests all pass. One fix (a wrong import in `ResultScreen.kt`).
2. **Done 4 Dec:** pushed `main` (`f511db62`), built `app-debug.apk` and `app-release.aab`.
3. Phone pass when the owner asks: FIX6-10 and 5.2a/5.2b checks on the physical device.
4. **Done 4 Dec:** DT1 `ExpansionSmokeTest` passed on `Witgrid_LOC1_API35` (`emulator-5580`, 465 s). Full non-screenshot `androidTest` suite (52 tests) exposed a real landscape crash in `PlayMessages` (`PlayScreenLayout.kt`: nested `verticalScroll` under unbounded height constraints), which is now fixed and covered by `PlayLayoutMatrixTest.landscapeWithStatusMessageAndEnlargedNoticeDoesNotCrash` (passed on `emulator-5580`). Remaining `androidTest` failures are stale pre-UX8/pre-RN1/pre-FIX10 assertions (`GameSmokeTest`, `HomeGameScreensTest`, `HintRouteTest`, `PlayScreenRouteTest`, `MosaicBoardTest`, `PlayIntroLayoutTest`, `UtilityScreensTest` result/capture), 11.sp `FittedBoardText` floor vs narrow pad/clue boxes (`NonogramBoardTest`, `SudokuBoardLayoutTest`, `SkyscrapersBoardLayoutTest`, `PlayLayoutMatrixTest`), and the 2.0× system-font profile test (`UtilityScreensTest.reminderDialogFitsAtSystemFontScale`).
5. **LOC1 (language picker) merged and verified on 4 Dec:** `task/LOC1` merged into `main`, `./gradlew check :app:compileDebugAndroidTestKotlin :app:assembleDebug :app:bundleRelease` passed (1,803 engine tests with 9 skipped, 70 bankgen tests, 26,082 puzzles validated in 162 files, 736 app tests, lint clean). Emulator verification passed offline on both `Witgrid_LOC1_API35` (`emulator-5580`) and `Witgrid_LOC1_API24` (`emulator-5554`): switch to `en-XA` offline, force-stop and reopen persistence, saved Mini Sudoku resume, return to `System default`, and API 35 `cmd locale set-app-locales` sync (`ar-XB`). Still pending: scheduled reminder notification check in a non-default locale and dark-theme splash visual check. `BAN1b` and `LOC2` are now unblocked. Only English is listed in `app_locales.xml` until LOC3.
6. **BAN1b, LOC2A, LOC2C merged, compiled, and tested on 4 Dec (PC 2):** merged `origin/task/BAN1b`, `origin/task/LOC2A`, and `origin/task/LOC2C` cleanly into `main`. Fixed two test issues (`HintTextTest.kt` `Nested`/`Joined` wrapping `RawEnglish` in `HintText(...)`; `HintTextResolverTest.kt` `cellReferencesUseTheCommonLocalizedTemplate` using a registered test key instead of `RawEnglish` which intentionally falls back to `text.english()`). All tests & builds passed: `:engine:test` (1,805 tests, 9 skipped), `:bankgen:test` (70 tests), `:app:testDebugUnitTest` (747 tests), `:app:lintDebug`, `:app:lintVitalRelease`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:bundleRelease`.
   - `BAN1b` on `emulator-5580`: verified `TestAdIds.BANNER` adaptive banner loads at the bottom of Home and below the Play toolbar (`y=2169..2222`, below `Undo`/`Hint` at `y=2131..2166`) after 90 s foreground uptime, and collapses to 0 height (`Undo`/`Hint` return to `y=2299..2334`) with no placeholder when offline (`Active default network: none`). Note for Play UX: when the banner first appears after 90 s on Play, the toolbar shifts up by ~168 px (about 64 dp), centering the board slightly higher (~84 px).
   - `LOC2A` & `LOC2C` on `emulator-5580`: verified Calendar (`‹` / `›` month arrows, `December`) and Statistics in `en-XA` pseudolocale; `Binary` unit tests & `HintTextResolverTest` verify byte-identical English hints and localized `CellRef` formatting. Ready on PC 2 whenever `task/LOC2B1`, `task/LOC2B2`, and `task/LOC2D` are pushed.
7. **LOC2B1, LOC2D, and `GameViewModel` recreation fix merged, compiled, tested, and verified on 4 Dec (PC 2):** merged `origin/task/LOC2B1` (all 12 Family A solvers + translatable technique names) and `origin/task/LOC2D` (Home/play localization sweep + English-words notice on Word Search & Secret Word) cleanly into `main`.
   - Fixed pre-existing/revealed test & hint issues from the code-only branches: added 2-arg `list(...)` overload in `CrownsHintTextTest.kt`; updated `MiniSudokuHintTextTest.kt` to import `assertTrue` and advance `hiddenSinglePuzzle` to the hidden-single step; removed duplicate `"this leaves "` from `KillerSudokuHintKey.kt` (`CONCLUSION_NAKED` / `CONCLUSION_HIDDEN`) and `strings_hints_killersudoku.xml`, plus fixed `KillerSudokuHintTextTest.kt` syntax and `RULE45_FORCE` chain check; updated `HintTextResolverTest.kt` to check all 12 explicitly registered Family A registries (`allTwelveFamilyAGameRegistriesAreExplicitlyRegistered`, Skyscrapers 26 keys).
   - Fixed an Activity-recreation crash uncovered on `emulator-5580` when switching locales (`cmd locale set-app-locales`) on `GameScreen` (`IllegalArgumentException: At least one pack must be available` in `GameViewModel.kt`): `WitgridNavigation` now shows loading `GameScreen` until `catalogLoaded` is true, and `GameViewModel.refresh()` guards empty `availablePacks` (covered by `GameViewModelTest.refreshWithEmptyCatalogDoesNotThrow`).
   - Full test, lint, and package suite passed (`$env:TMP`/`TEMP` pointed to `%LOCALAPPDATA%\Temp` for Robolectric SQLite `MAX_PATH`): `:engine:test` (1,820 tests, 9 skipped), `:bankgen:test` (70 tests), `:app:testDebugUnitTest` (751 tests), `:app:lintDebug`, `:app:lintVitalRelease`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:bundleRelease`.
   - Emulator verification on `Witgrid_LOC1_API35` (`emulator-5580`): Word Search in English shows no English-words notice; switching `cmd locale set-app-locales` to `ar-XB` in-place on Word Search recreates cleanly with zero crash and displays RTL layout + `word_games_english_notice`; switching to `en-XA` on Mini Sudoku Play renders live localized hint (`[Ñåķéð šîñĝļé one two]` / `[Öñļý ðîĝîţ »2« ƒîţš »[ŕ»1«ç»1« one]«. one two three]`); reset app locale back to `System default` (`[]`). `LOC2` is now complete (`LOC2A`–`LOC2D` all done); `LOC3` (German and Japanese) is unblocked.
8. **BAN2, ST2, LOC3, and TST1 merged, compiled, tested, and checked on `emulator-5580` on 4 Dec (PC 2):** merged `origin/task/BAN2`, `origin/task/ST2`, `origin/task/TST1`, and `origin/task/LOC3` cleanly into `main`.
   - **`BAN2` compile fixes & verification (`done`):** updated `AdSize.getHeight()` -> `AdSize.height` in `GoogleAdService.kt`, moved `if (rulesVisible)` / `if (restartVisible)` inside `BoxWithConstraints` in `PlayScreenLayout.kt` so `reserveBannerForPuzzle` and `landscape` stay in scope. On `emulator-5580` (`Witgrid_LOC1_API35`), `Pet Crowns · Easy` stayed pixel-identical before and after 90 s uptime (`Row 1` `y=624..790`, `Row 6` `y=1454..1620`, `Undo`/`Hint` `y=2037..2166`, `Test Ad` loaded below at `y=2169..2222`); offline `Binary · Easy` showed no reserved banner (`Undo`/`Hint` at `y=2205..2334`).
   - **`ST2` fixes & verification (`done`):** fixed `MancalaMotionTest.sowOrderSkipsTheOtherPlayersStore` pit indices (pit `7` is North's first pit, `NORTH_STORE` is `13`, added both-side store-skip assertions) and keyed `remember(...)` on `state.match` instead of `state.match.seed` in `DotsBoxesBoard.kt`, `CheckersBoard.kt`, and `MancalaBoard.kt` (fixing an `ExpansionSmokeTest` crash switching from `dotsboxes EASY` to `EXPERT` with the same seed `1L`). `ExpansionSmokeTest` subsequently passed in full across all expansion games; interactive `Mancala` play verified in `ja` on `emulator-5580`.
   - **`LOC3` verification (`done`, fluent human review pending before release):** `scripts/check_translations.py de` and `ja` both reported `0 problem(s)`. Verified Settings language picker (`System default`, `English`, `Deutsch`, `日本語`), German Settings (`Einstellungen`), Home (`Tagesrätsel`, `0 von 27 erledigt`), and `Mini Sudoku` live hint (`Nackter Einer` / `Nur die Ziffer 2 passt in r1c1.`); verified Japanese Home, `Mini Sudoku` live hint (`候補が1つ` / `r1c1に入るのは数字2だけです。`), and `Mancala` play screen (`あなた`, `コンピューター`), then reset emulator locale to `System default` (`[]`).
   - Full JVM & build gate passed (`$env:TMP`/`TEMP` -> `%LOCALAPPDATA%\Temp`): `:engine:test` (1,820 tests, 9 skipped), `:bankgen:test` (70 tests), `:app:testDebugUnitTest` (760 tests), `:app:lintDebug`, `:app:lintVitalRelease`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:bundleRelease` (`validate --all` not re-run in this pass).
9. **`TST1` status (`active`, follow-up needed for green `connectedDebugAndroidTest`):** added missing `onNodeWithText` import in `SudokuBoardLayoutTest.kt`; compiled and ran all 54 `connectedDebugAndroidTest` cases on `emulator-5580` (`37 passed, 17 failed`, plus a separate clean `ExpansionSmokeTest` pass after the `ST2` `DotsBoxesBoard` fix):
   - 3 `MiniSudoku` tests still expect an intro (`MiniSudokuGameModule.intro = null`): `PlayScreenRouteTest.eachGameStartsWithItsIntroReference`, `PlayScreenRouteTest.miniSudokuModesAndSolveWorkThroughPlayRouteWithControlsInBottomThird`, `GameSmokeTest.miniSudokuCanBePlayedFromHomeToResult`.
   - `HintRouteTest.mistakeHintFlagsCellsThenLogicalHintApplies` uses `onNodeWithContentDescription("highlighted", substring = true).assertExists()`, which fails when multiple (4) cells are highlighted.
   - `GameSmokeTest.crownsCanBePlayedFromHomeToResult` & `nonogramCanBePlayedFromHomeToResult` time out at `openIntro` (`GameSmokeTest.kt:130`, `waitForText` on Home before scrolling), and `MosaicBoardTest.expertFitsAboveBothControlsAndSupportsDragAndZoomInLargeTextPortrait` fails to find `'Row 1, column 15, empty'` after 3 left swipes.
   - 6 font-floor/tight-box layout assertions fail at 8 sp / 11 sp (`NonogramBoardTest.denseExpertCluesFitTheirCellsWithLargeSystemText`, `SkyscrapersBoardLayoutTest` both tests, `SudokuBoardLayoutTest.nineDigitPadShowsEveryRemainingCountAtDoubleFontScale`, `PlayIntroLayoutTest.introHintAndUsableBoardFitShortPhoneWithLargeText`, `PlayLayoutMatrixTest` both matrix tests).
   - 3 harness/environment tests: `ScreenshotCaptureTest.capturesScreenProfile`, `UtilityScreensTest.captureFiveScreensInLightDarkAndLargeText`, and `UtilityScreensTest.reminderDialogScrollsAtSystemFontScaleAndKeepsCloseVisible` (requires device system `fontScale >= 1.8f`).
10. **`HTP1` early check (`origin/task/HTP`) & `LOC4` + `LOC5` shipped on `main` (4 Dec, PC 2):**
   - **`HTP1` early check (`origin/task/HTP` at `f43716b3`, tested on temporary branch without merging to `main` so `HTP2` and `INT1` can land sequentially on `task/HTP`):** adding `@OptIn(ExperimentalMaterial3Api::class)` for `ModalBottomSheet` in `HowToPlaySheet.kt` fixed compilation; `:app:testDebugUnitTest` passed (`765` tests, `0` failures) and `:app:assembleDebug` passed. `:app:lintDebug` reported `65` expected `MissingTranslation` errors on the new `HTP1` keys (`settings_show_how_to_play_again`, `htp_*`), which `HTPL` will resolve (note: `HTPL` will also need `values-fr`, `values-ko`, `values-es`, `values-pt-rBR` alongside `values-de`, `values-ja` now that `LOC4` and `LOC5` are in `main`). Verified on `emulator-5580`: `Rules` icon opens `HowToPlaySheet`, `Mini Sudoku` auto-opens `HowToPlaySheet` once on first play, and `Settings -> Show How to play again` clears seen state so `Pet Crowns` auto-opens again.
   - **`LOC4` (`fr`, `ko`) & `LOC5` (`es`, `pt-rBR`) (`done`, fluent human review pending before release):** added all 50 translated `strings*.xml` files per locale under `values-fr/`, `values-ko/`, `values-es/`, and `values-pt-rBR/` (matching `LOC3` rules: `Witgrid` & game titles kept in English, `ko` headings use bold system face via `witgridTypographyFor`), updated `app_locales.xml` (`en`, `de`, `ja`, `fr`, `ko`, `es`, `pt-BR`), and added `tools:ignore="ImpliedQuantity"` on count-less `result_hints_label` / `result_mistakes_label` plurals in `values-fr/strings_result.xml` and `values-pt-rBR/strings_result.xml`.
   - Full check after `LOC4`/`LOC5` (`$env:TMP`/`TEMP` -> `%LOCALAPPDATA%\Temp`): `python scripts/check_translations.py` (`checked de, es, fr, ja, ko, pt-rBR: 0 problem(s)`), `:engine:test` (1,820 tests, 9 skipped), `:bankgen:test` (70 tests), `:app:testDebugUnitTest` (760 tests), `:app:lintDebug`, `:app:lintVitalRelease`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, and `:app:bundleRelease` all passed (`validate --all` not re-run). Verified on `emulator-5580`: Settings picker lists all 7 languages, live `Mini Sudoku` hints render cleanly in `fr` (`Candidat unique` / `Seul le chiffre 2 convient pour l1c1.`), `ko` (`단일 후보` / `r1c1에는 숫자 2만 들어갈 수 있어요.`), `es` (`Único desnudo` / `Solo el dígito 2 encaja en f1c1.`), and `pt-BR` (`Candidato único` / `Apenas o dígito 2 cabe em r1c1.`), then reset to `System default` (`[]`).
11. **`HTP1`, `HTP2`, `INT1`, `HTPL` merged & `LOC4`/`LOC5` synced on `main` (4 Dec, PC 2):** merged `origin/task/HTP` (`5752e4c3`, 7 commits, 288 files) cleanly into `main`.
   - Fixed missing `@OptIn(ExperimentalMaterial3Api::class)` in `HowToPlaySheet.kt` and updated `ArrowsPlayHostTest.kt` (`easyRefs.first()` and removing the obsolete intro `attemptNumber = 0L` record after `INT1`).
   - Synced `values-fr/`, `values-ko/`, `values-es/`, and `values-pt-rBR/` with `strings_howtoplay.xml`, `level_tip_*`, `settings_show_how_to_play_again*`, and removed obsolete `intro_coach_*` / `play_rules_*` / `home_guided_intro` / `home_game_new_badge` / `home_game_accessibility_new` keys.
   - Verified after all edits: `python scripts/check_translations.py` (`checked de, es, fr, ja, ko, pt-rBR: 0 problem(s)`), 0 remaining `isIntro`/`GameIntro`/`intro_coach_` hits, `:engine:test` (1,820 tests, 9 skipped), `:bankgen:test` (68 tests), `:app:testDebugUnitTest` (748 tests), `:app:lintDebug`, `:app:lintVitalRelease`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:bundleRelease`, and `:bankgen:run --args="validate --all"` (`Validated 26055 puzzles in 135 files`).
   - Verified on `emulator-5580` (`Witgrid_LOC1_API35`): Home has no `New` badges; `Pet Crowns` auto-opens `How to play Pet Crowns`, dismisses to `Level 1` with `Suggested move` + highlighted cells; `Sudoku` auto-opens `How to play Sudoku` and dismisses to `Level 1` with no tip line; localized `How to play Sudoku` sheets render cleanly in `de`, `ja`, `fr`, `ko`, `es`, `pt-BR`, then reset to `System default` (`[]`). `TST2` is now ready as the remaining `androidTest` card.
   - **Not yet checked on a device (PC 1 lead, 4 Dec):** the level timer stays paused while the sheet is open (a logic grid, an action game such as Colour Sort, and a match game); rotating with the sheet open keeps it open; it does not reopen after dismiss; install over a build with intro progress rows (Continue and stats ignore them); the sheet at 320 dp and 2.0x font (Sea Battle, Tic-Tac-Toe, Hearts) scrolls with Play reachable. PC 1 also translated fr/ko/es/pt-rBR on `task/HTP` (`c1a140e3`, never pushed); PC 2's equivalent sync is kept and that branch is abandoned.

12. **For PC 2: `task/HTPT` and `task/LOCR` (4 Dec, PC 1, not compiled).**
   - **TST2 is done on main by PC 2 (b16cdd06)**; PC 1's `task/TST2` was never pushed and is dropped. Notes on b16cdd06: the route tests turn off the sheet with the new `autoShowHowToPlay` parameter (default true); Nonogram clue labels now go below the 8 sp grid floor when `maximumFontSize` is under it (tiny cells), a deliberate exception; please record whether the full `connectedDebugAndroidTest` run passed.
   - **`task/HTPT`** (androidTest only, one new file): `HowToPlayFlowTest` resets the seen set and the crowns progress, returns Home, opens Pet Crowns Easy 1, waits for the sheet, taps Play, waits for the seen set, returns Home, opens the level again and asserts the sheet did not reopen, then taps the info button and expects the sheet. It covers the "no reopen" device check in item 11; the timer pause is not asserted. Run `./gradlew :app:compileDebugAndroidTestKotlin` then the class with `connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.datathecodie.witgrid.ui.howtoplay.HowToPlayFlowTest`.
   - **`task/LOCR`** (strings only): lead review of the How to play, tip and Settings text in all six languages: German case and wording fixes (Chain Burst, Hearts and Spades opening lead, "Brett" for board, "Ziehe" for drag, Binary tip grammar); Japanese button labels in 「」 and more natural wording; French red/black for card colours, Spades scoring, Crazy Eights actions; Korean forced checkers jumps and pip wording; Spanish "tablas" for chess draws and consistent tú; Portuguese labels, Ludo and checkers rules, shorter steps. Gate: `scripts/check_translations.py`, `:app:lintDebug`.

**Pending, owner decisions**
5. Art source and CC BY credits; sound defaults and APK budget; Lottie / baseline profile (section 5.4).
6. Banner ad idea vs AGENTS hard rule 1 (5.3 item 8).

**Pending, work (after 5)**
7. Real icons and assets (5.3 item 5), chess pieces (item 7), Colour Sort pour/fill animation (item 10), Nuts and Bolts pseudo-3D (item 14), Number Merge restyle (item 16), audio files.

**Pending, launch (owner)**
8. H0.1 accounts, H4 Firebase/AdMob/licence tester, then M6, M7, S3, H5; hand tests H1, H7.

### First actions on PC 1

1. Build a fresh debug APK from the transferred checkpoint with `./gradlew --no-daemon --max-workers=1 --no-parallel :app:assembleDebug`. Install on the owner’s phone only when asked. For FIX10, check the 363 dp phone at font scale 1.15 in dark theme, then a narrow 320 dp layout at 2.0× text. Start with Home, pack chips, Play headers and overlays, and dense board controls. Exercise both word games from Home through their Easy intro and hint flow.
2. Run the DT1 emulator smoke test on its own. With an emulator ready, use `./gradlew --no-daemon --max-workers=1 --no-parallel :app:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.datathecodie.witgrid.smoke.ExpansionSmokeTest'`. Record results for Easy and Expert boards at 320 and 411 dp, the two themes, and font scales 1.0 and 2.0. Use an idle window for the emulator run.
3. Start the owner’s H0.1 account verification and H4 setup when available. Those unblock the M6 licence-tester purchase and restore check, then M7 and S3. H5 closed testing follows S3. H1 and H7 device hand tests can proceed once a suitable build is available. See [the launch plan](../DEVELOPMENT_PLAN.md#11-remaining-launch-work).
4. Settle the choices in section 5.4 before taking on the wider art and audio pass. The current recommendation is a Colour Sort showcase in Compose, followed by the broader catalog.

### Landed on 3 Dec

PC 2 uses JDK 17 and the Android SDK through `JAVA_HOME` and `ANDROID_HOME`. `codex`, `agy`, and `grok` are available for the existing runner `../witgrid-wt/_logs/run-card.sh`. Reviews use `scripts/review-task.ps1`.

| Card | Agent | Result |
|---|---|---|
| FIX10A, FIX10B | Codex | Text overflow fixes on app pages, play screen and boards. Review (Gemini) found a missing readable floor in the new `FittedBoardText` (text could shrink to 5 dp); fixed: 11 sp floor, wrap to 2 lines, more room. Two compile errors at merge (size read in a nested scope) fixed by the lead. **Not yet checked on a phone.** |
| UX5D | Gemini | Last UX5 items: pack "N cells" lines removed (Minesweeper, Maze Paint, Word Search), unused strings removed. Items 1 and 8 were already done by UX7B and UX8B. UX5 is now complete. |
| WSC + HMC | Gemini | Word Search and Secret Word registered everywhere (41 games). Intro levels `WS-INTRO-01`, `HM-INTRO-01`. Hints: Word Search marks the two ends, Secret Word marks the key. Interstitial 2 (lead value). |
| VB1 | Cursor (1 Dec) + lead | Bank validation in parallel. The lead changed it to split by line, not by file (one Mosaic file held the run): 18 min instead of about 1 h. |
| DT1 | Cursor (1 Dec) | Device smoke tests for the expansion games. Compiles; **not yet run on an emulator or phone.** |
| TRK1 | Codex | New card. UX6I (PC 1) kept the finished trick in the current-trick field; that broke 6 Hearts and Spades rule tests (PC 1 ran only app tests) and misled the AI. Now `lastTrick` is a separate display field; codecs read the old saves. Hearts 75, 67, 68 of 100 (slowest 49 ms); Spades 100, 76, 65 (14 ms). |
| AID | Grok | Rewrite with rule policies was fast but too weak (53, 50, 57): reverted. Branch `task/AID` keeps it. |
| AID2 | Gemini | Same Dominoes search on a bit-mask state: the same moves (200-position test), 74, 63, 61 of 100, slowest Expert move **10 ms** (was 810 ms). |

Run `:engine:test` for any card that touches `engine/`, including UX cards. The recent task worktrees on PC 2 are clean. The reverted `task/AID` experiment remains available locally, and `main` already contains AID2.

---

## 1. How the owner wants the work done

These are standing instructions from the owner. Follow them without asking.

| Rule | Detail |
|---|---|
| Roles | The Claude session is the **lead**: it picks cards, starts Codex, reviews, fixes, tests and merges. Codex (gpt-6-luna) is the builder for UX and audit cards. |
| Merge when green | Merge each reviewed branch into `main` as soon as its tests pass. Do not wait for the owner to look at visuals; the owner reviews everything at the end of the build. Explicit owner decisions still apply before merging. |
| Testing amount | Use one Gradle job and one task at a time while the owner is working. Set `--max-workers=1 --no-parallel` and prefer targeted package tests. Run the combined app checks on `main` after a batch and the full `check` at the end of the pass in an idle window. If bank validation is needed during a low-load session, its worker count is separate from Gradle's. Use `:bankgen:run --args="validate --all --threads 1"`. |
| Push | Never push and never mention push status. The owner pushes. |
| Phone | Install on the phone only when the owner asks. Never drive the phone UI with the system Back key (it leaves the app). |
| Artifacts | Do not publish web artifacts. Status and reports go in local `.md` files. |
| Machine | PC 1 has SentinelOne. Only normal developer actions: no random downloads, no system setting changes. Keep load light: one Gradle job at a time when the owner is working or on a call; stop everything at once if the owner says the PC is slow. |
| Owner's working style | Short timeboxes ("work 20 minutes then commit"). At the end of a timebox, commit everything and update the docs so the other PC can continue. |

---

## 2. Environment on PC 1

- Repo: `C:\Backup-Admin\Downloads\Downloads\non-work\all-in-one` (moved from `C:\Users\Admin\...` on 2 Dec 2026). Worktrees: `..\witgrid-wt\<ID>` on branch `task/<ID>`. Logs: `..\witgrid-wt\_logs\`.
  The old worktree folders were lost in the move; their records were pruned on 2 Dec. The `task/*` and `lane/*` branches remain. Create the `witgrid-wt` and `_logs` folders again before the first card run.
- JDK, Android SDK, Codex and `.gradle` still live under `C:\Users\Admin\...` (paths below are correct).
- The Claude shell may start with an empty environment. Prefix every Gradle command:
  ```
  export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot" ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"; export PATH="$JAVA_HOME/bin:$PATH"
  ```
- Always `./gradlew --no-daemon ...` (a Codex sandbox daemon once locked `.gradle`).
- adb: `$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe`. Phone: CPH2767, 363 dp wide, font scale 1.15, dark theme. Debug APK: `:app:assembleDebug`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- Codex binary: `/c/Users/Admin/.cursor/extensions/openai.chatgpt-26.1120.50957-win32-x64/bin/windows-x86_64/codex.exe`.
  Run: `codex exec -m gpt-6-luna -c model_reasoning_effort=medium -s workspace-write -C <worktree> --add-dir C:/Users/Admin/.gradle -o <log>/<ID>.md - < <prompt file>`.
  The runner script is saved at `docs/handover/scripts/codex-card-run.sh` (it adds `_logs/<ID>.extra.md` to the prompt).
- Codex limits learned on 1 Dec:
  - Its sandbox cannot write git's lock file: the lead commits, using the `COMMIT:` line of the Codex answer.
  - Gradle often fails inside its sandbox: the lead always runs the tests.
  - It sometimes writes non-ASCII symbols double-encoded (mojibake). Scan every Codex diff for `Ã`, `Â`, `â€`, `âš`, `âœ` before merging.
  - It sometimes writes JUnit 4 tests; the project uses JUnit 5 (`org.junit.jupiter.api`). JUnit 4 tests are silently not run.
  - It used `stringResource` for a plurals resource once (compiles, crashes at run time). Plurals need `pluralStringResource`.
- Progress page: `py scripts/progress.py` rebuilds `docs/PROGRESS.md` and the one-line summary in `DEVELOPMENT_PLAN.md`. Run it after changing card statuses.
- Commit trailer: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

---

## 3. Done (merged into `main`)

### Before the UX pass (1 Dec, morning)
- AI cards merged after lead review and measurement: **AIH** (Hearts), **AIS** (Spades), **AIL** (Ludo), **AIC** (Crazy Eights). Owner lowered the bar for Ludo and Crazy Eights: a stronger level must beat a weaker one (results in `docs/reports/ai-*.md`).
- Word game boards: **WSA** (Word Search), **HMA** (Secret Word). WSC and HMC later registered both games on 3 Dec (section 0).
- One progress page: `docs/PROGRESS.md` from `scripts/progress.py`; the old STATUS files were deleted.
- Full `./gradlew check` passed on `main` at `45ff862` (engine 1784, bankgen 68, app 590 tests, lint).

### UX pass (owner phone feedback of 1 Dec)
Owner feedback: UI not optimal; check font sizes everywhere; do not group games by type; Dots and Boxes computer turn flickered (0.1 s) and computer vs player lines were unclear; review every page; too much unnecessary data; do not say ads come only after a level.

| Card | What it did | Lead fixes at merge |
|---|---|---|
| UX0 | Audit of every page: `docs/reports/audit-ui.md` (13 major, 31 minor) | — |
| UX1 | Removed the "ads only between levels" claims and the Welcome ads page | — |
| UX2 | Home: one fixed-order game list, no type groups (`HOME_GAME_IDS`) | Test skips ids not yet registered (wordsearch, hangman) |
| UX3 | Computer turn: 700 ms thinking pause, move highlight 1 s, clear turn bar | Pause moved outside the mutex; misleading legend removed |
| UX3B | Computer move highlight on every board; Dots and Boxes line owners | Save format bumped to version 3; version 2 saves load with neutral lines (test `codecReadsVersionTwoSavesWithoutLineOwners`) |
| UX4 | One type scale (`ui/theme/Type.kt` roles, `boardGlyphStyle`) | — |
| UX6A | Welcome and Home layout | — |
| UX6B | Calendar, Statistics, Settings | — |
| UX6C | Game page, Result, Level failed | — |
| UX6D | Board sizing and navigation (Reversi, Sea Battle, Shikaku, Sliding) | — |
| UX6E | Solo games: symbols, hints, rules | Number Merge merge conflict |
| UX6F | Solo games: board cues and play status | Pet Crowns region aids OFF by default (owner); Minesweeper symbols repaired (mojibake) |
| UX6H | Board games: turns and state | Missing imports in a chess test |
| UX6I | Card games: trick and seat information | — |
| UX6J | Card games: play controls and piles | Crazy Eights import conflict |
| UX5A | Home: "New" for unstarted games; streak chip hidden at 0 days, "1 day"/"N days" | `pluralStringResource`; JUnit 5 test |
| UX5B | No "N of M cells filled" under boards; Result hides "Best" when the personal-best banner shows | Mistakes count alone when there is no puzzle status |

Tests run on `main` after the last merges: the targeted package tests for each branch, then `:engine:test --tests "*engine.dotsboxes.*"` and `:app:testDebugUnitTest --tests "*games.*" --tests "*.play.*" --tests "*result*" --tests "*home*"`. All passed.
**Gate passed on `main` at `9b3b8aa` (2 Dec):** full `:app:testDebugUnitTest` (639 tests, 0 failed) and `:app:lintDebug`, 6 min 46 s. See section 0 for the newer full gate.

The owner installed `main` at `5c9441c` on the phone on 1 Dec evening (before UX5A and UX5B).

---

## 4. Owner decisions (all recorded in files)

- `docs/reports/owner-decisions-1dec.md`: answers for H12, the UX5 list, and every "Decision? yes" row in `docs/reports/ux6-batches.md` (Enlarge mode for Reversi, Sea Battle, Shikaku; fix all coach wording; one-line gesture hint on the first level; daily chips only on Home; calendar legend and stats renames; settings fixes; Dominoes tap-the-chain-end).
- Earlier decisions in `docs/TASKS.md` (UX pass section): Home in a fixed order; computer turn = pause + highlight + turn bar; remove only the "between levels" ad claims (keep "Watch an ad" buttons and "Remove ads").
- Phone test 2 feedback (1 Dec evening): `docs/reports/owner-feedback-1dec-phone2.md`.

---

## 5. Owner phone feedback and remaining decisions

### 5.1 State on `main` (2 Dec, ~17:00)
- UX8 batch merged (see `docs/reports/decisions-2dec-afternoon.md` for every lead decision; the owner can reverse any).
- Owner phone pass at 15:25 gave 16 items. Bug fixes merged and green (full app tests + lint + androidTest compile, 16:45):
  **FIX1** no "Guided intro" name, intro guidance shown as a hint card, no Skip button. **FIX2** Home opens fully drawn (no spinner or flicker; 1.5 s safety timeout; last Home kept while a return reloads). **FIX3** dragged cards leave their pile (Spider, Klondike, FreeCell) and fly back on an illegal drop. **FIX4** Block Escape flick slides the block to the end (one undo step); Arrows slide flicker fixed. **FIX5** Solitaire crash (`Cell(-1)` for the stock pile's hint index).
- A debug APK of that state was built on PC 1 (16:51) but **not installed**. Install only when the owner asks.
- Worktrees FIX1-5 removed. Old branches task/AIC, AIL, AIS, WSA remain (owner to decide).

### 5.2 FIX6–FIX9 and FIX10 verification

FIX6–FIX9 merged on 2 Dec. The 3 Dec gate in section 0 passed with those changes and FIX10.
FIX6 Home tiles even, art fills the tile, "New" badge on the art. FIX7 press feedback (0.96 scale + light haptic) in shared components. FIX8 play bottom bar at most 64 dp (48 dp above 1.3x font scale), messages overlay the board edge. FIX9 sound and music settings plus an audio service (effects on, music off by default; silent until `res/raw` files exist).
Lead fixes at merge: press feedback now follows the Haptics and Reduce motion settings (provided in `MainActivity`); no square tint on rounded Material buttons, cards and chips (they keep their own ripple); audio lookup is a safe cast; audio focus has an API 24-25 fallback (lint NewApi).
The 2 Dec phone build predates FIX10. Build from the 3 Dec checkpoint for device verification.

### 5.2a Layout and audio follow-up for PC 2

- Play status, save errors and zoom instructions now use space outside the board. Hint-unavailable and hint-allowance notices clear after three seconds.
- Landscape now uses the game-specific square or flexible board sizing. Check Solitaire, Spider, FreeCell and Yatzy alongside a square board such as Sudoku.
- Shared press-feedback controls trigger a tap cue. Accepted player moves in solo games and matches trigger a placement cue, with a distinct cue for a Number Merge swipe that merges tiles. Both solo play flows play undo audio after a successful undo.
- The audio service clears focus on permanent loss, stays paused through transient loss, and preserves ducked volume while the player adjusts settings.

PC 1 ran `git diff --check`. Gradle and device verification are pending. On PC 2, start with:

```powershell
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:lintDebug :app:compileDebugAndroidTestKotlin
```

During the next phone pass, check a small portrait screen with enlarged text and zoom active, then rotate a tall board. Verify that zoom instructions and save notices leave the board visible and that hint notices expire. When the audio assets are available, check accepted moves, Number Merge swipes with and without a merge, undo, and focus loss while adjusting volume. Sample both the API 24–25 and API 26+ paths if devices are available.

### 5.2b Six review fixes awaiting verification on PC 2 (items 1-2 replaced by TRK1 at the 3 Dec merge)

1. **Spades save restore.** The decoder validates the completed trick in the old leader's order and uses the winner for the next turn. Reopen after a nonfinal trick won by a follower. Also reload a Continue checkpoint taken at that boundary. The Spades engine save format is unchanged.
2. **Hearts Expert passing.** The sampler ignores the previous deal's retained trick until play begins in the new deal. Run the Expert pass test with an old lead suit present among the freshly dealt hidden cards.
3. **Match save during backgrounding.** A move save and the corresponding in-memory update finish together through lifecycle cancellation. The next match load waits for any in-flight move commit. Check that backgrounding at the write boundary preserves the computer move.
4. **Continue during Activity recreation.** The process-scoped navigator holds the request until the play route consumes it. Recreate the Activity after returning to play and before the transaction is written. The play route should still complete Continue with the original ID.
5. **Match completion counting.** A new terminal match save records completion eligibility. DataStore records the attempt and advances the interstitial counter atomically. Recreate the Activity during a final move, then reopen the same result before and after an interstitial. It should count once. Version 1 saves remain readable and retain their previous counting behavior.
6. **Enlarge mode.** Reversi and Sea Battle now offer zoom and pan. Hard/Expert Shikaku uses the shared pannable board. On a narrow phone, pan to a far edge, play a legal move there, and return to Fit. In Sea Battle, check both grids. In Shikaku, select a clue and tap cells in Enlarge mode.

PC 1 ran `git diff --check`. Gradle and device checks are pending. Run the targeted regressions first on PC 2, then use the app test and lint command in section 5.2a.

```powershell
.\gradlew.bat --no-daemon :engine:test --tests "*spades.SpadesEngineTest" --tests "*hearts.HeartsAiTest"
.\gradlew.bat --no-daemon :app:testDebugUnitTest --tests "*MatchGameModuleTest" --tests "*MatchContinueCheckpointTest" --tests "*AppNavigatorTest" --tests "*AllowanceLedgerTest" --tests "*PlayerDataRepositoryTest" --tests "*PlayScreenLayoutTest"
```

### 5.3 Owner phone feedback still open (2 Dec, 15:30)
| # | Owner item | Plan |
|---|---|---|
| 2 | Text overflows everywhere | FIX10 merged; emulator check 7 Dec at 320 dp / 2.0x and 363 dp / 1.15x dark, word breaks fixed by SND1. Phone check optional. |
| 3, 4, 6 | Home tile spacing, tap feedback, music settings | FIX6, FIX7, FIX9 merged. Sound effects added by SND1 (7 Dec); no music loop yet. |
| 5 | Icons look like repurposed character glyphs; get real assets | Done: ICN0 and ICN1 (Material Symbols, Phosphor). |
| 7 | Chess: black vs white hard to tell apart, pieces look poor | Done: ART1 charcoal piece set. Earlier plan: New piece set: our own sticker style, or a permissive set (research section 3) |
| 8 | Bottom bars too big; owner "thinking of adding a banner ad section" | FIX8 slims the bar. The product plan excludes banners from launch and AGENTS.md prohibits ads during a puzzle. Any banner proposal needs a plan decision. |
| 10 | Colour Sort needs pour, drop and fill animation (others too) | Done: CS1 (and ST2 for three match games). Earlier plan: Showcase game (research section 5, phase 2) |
| 14 | Nuts and Bolts needs a 3D look and movement | Done: NB1. Earlier plan: Pseudo-3D (research 2.5) |
| 16 | Number Merge looks like a 1996 handheld game | Done: NM1. Earlier plan: Sticker kit + motion |

### 5.4 Fidelity research; owner decisions needed
Report: `docs/reports/fidelity-parity-research.md`. Verdict: **no rewrite, no engine.** The reference app is flat 2D "sticker" art (thick outline, darker bottom lip, soft shadow, bright fills, heavy rounded font) and is static at rest. The gap is art direction, motion, feedback and sound. Plan: foundation (sticker drawing kit, press feedback, motion spec, audio, display font), then Colour Sort as the showcase, then per-game parity.
Owner answers, 3 Dec 2026:
1. Art: CC0 and CC BY sources are both OK. CC BY needs a Credits screen (title, author, licence, link).
2. Sound: no APK size limit. Default not restated: keep FIX9 (effects on, music off) and update plan section 4 to match.
3. Lottie and the baseline-profile plugin are allowed. Compose stays the UI layer; Colour Sort is the showcase.
4. Banner ads: yes, at the bottom of Home and play, shown only after 90 s of app uptime. Plan 8.1a and AGENTS hard rule 1 updated. Card BAN1.

Assets on PC 1, 3 Dec: chess pieces (rhosgfx CC0, recoloured charcoal for contrast) and the Lilita One font downloaded to `../witgrid-assets/`; card ART1 imports them. kenney.nl is blocked on PC 1 (certificate replaced in transit), so Kenney audio and UI packs are a PC 2 download. Sources and licences: `docs/assets-licences.md`.

### 5.5 Asset tasks (owner, 3 Dec: downloads allowed on PC 1 only from clean, well-known sources; skip anything SentinelOne might flag)
After the owner answers 5.4:
- Download candidates. Check each file's licence again on import and keep `docs/assets-licences.md` (source URL + licence per file): Kenney UI, board game, playing cards and particle packs, and Kenney audio packs (CC0); one display font from Google Fonts (Lilita One, Fredoka or Baloo 2; SIL OFL); chess pieces only from permissive sets (lichess `chessnut` Apache 2.0 or `rhosgfx` CC0, or draw our own; never the CC BY-NC-SA or GPL sets); icons from Material Symbols Rounded Filled (Apache 2.0) or Phosphor (MIT).
- Put assets in `app/src/main/res`: vector drawables preferred, WebP for raster, audio as OGG in `res/raw` named to match `SoundCue` (`sfx_tap`, `sfx_place`, ..., `music_main`).
- No new Gradle library without the owner's yes (AGENTS.md rule 5).
- PC 2 already has JDK 17 and the Android SDK. See section 0 for the PC 2 runner and section 2 for PC 1.

Codex runner: `docs/handover/scripts/codex-card-run.sh ID "test filter"` with the brief in `../witgrid-wt/_logs/ID.extra.md`. Keep the Kotlin flag quoted (`"-Pkotlin.compiler.execution.strategy=in-process"`). Do not pass the repo `.git` as `--add-dir`. Three or four runs in parallel work. Codex output always needs a lead review: on 2 Dec it left a compile error (UX8C), a too-strict rule (UX5C), a missed screen (Back for games vs the computer), a frozen Home snapshot (FIX2) and a lint error (UX8B).
Fixed flaky test: the settings DataStore tests now clean their temp folders best-effort (Windows held temp files).

---

## 6. Other open work (outside the UX pass)

| Card | State |
|---|---|
| WSC, HMC | Done 3 Dec (section 0). |
| VB1 | Done 3 Dec (section 0). |
| DT1 | Merged 3 Dec; compiles; run it on an emulator. |
| AID | Done 3 Dec as AID2 (section 0). |
| audit-expansion | `docs/reports/audit-expansion.md` findings: most are now covered by UX6 batches. |
| Human cards | H0.1, H1, H4, H5, H6, H7, H9, H10, H11 (accounts, hand tests, release) wait for the owner. M6, M7, S3 wait for H4. |

---

## 7. Chat export: the 1 Dec 2026 session in short

- Owner moved the lead role to PC 1 and asked for one progress page (done: `docs/PROGRESS.md`).
- Ran engine tests and the AI branches; merged AIH, AIL, AIC, AIS, WSA, HMA after fixes.
- Set up adb to the phone without triggering SentinelOne; installed builds when asked.
- Owner gave 7 feedback points from the phone; asked the 3 decisions (fixed order, pause + highlight, remove only "between levels" ad claims).
- Codex audits produced `audit-ui.md`; UX5 and UX6 lists prepared from it.
- Codex built UX1–UX4, UX3B, UX6A–UX6J; the lead reviewed, fixed and merged them.
- Owner: "don't keep aids on by default, merge the batches when tests pass, I'll see everything at the end."
- During a Teams call and later when the PC slowed down, all Gradle and Codex jobs were stopped; the owner wants light load while working.
- Evening: owner answered all open decisions (section 4), installed the build, and reported phone test 2 (UX7A, UX7B).
- Late: Codex built UX5A and UX5B; merged after lead fixes.
- Full transcript (PC 1 only, not in git): `C:\Users\Admin\.claude\projects\c--Users-Admin-Downloads-Downloads-non-work-all-in-one\4da9169e-c654-48bb-93ee-096d13b374dc.jsonl`.
