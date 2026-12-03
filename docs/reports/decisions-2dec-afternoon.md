# Lead decisions, 2 Dec 2026, 13:00–14:00 (owner away; owner said: take the recommended option and go)

Each line: decision, why, where. The owner can reverse any of them.

| # | Decision | Why | Card |
|---|---|---|---|
| 1 | Merged UX7A (Dots and Boxes) without the phone check. | "Merge when green" rule; 98 targeted tests + full app tests + lint pass; the phone check can still happen on main. | UX7A |
| 2 | Game page: difficulty = the pack of the level you would continue (not the furthest level). Play resumes a level in progress with no dialog. | Reference app asks "Continue?" — an extra tap. | UX8B |
| 3 | Game page lost its per-game "Daily <game>" entry and the hint-credit row; "Watch an ad for a hint credit" is now a small text button. | One target per screen; dailies stay one tap away on Home. | UX8B |
| 4 | Home daily row: "Daily puzzles · N of M done" + a "Play" button for the next unfinished daily; tapping the row opens the full chip list in a bottom sheet (no new screen). | Owner chose "one compact row"; a sheet keeps the full list one tap away without new navigation. | UX8A |
| 5 | Home game tiles show only the name, plus "New" for never-played games; no "Next level" subtitle. | Pictures before words; no numbers the player did not ask for. | UX8A |
| 6 | Play header: small "<Game> · <Difficulty>" over a larger "Level N"; Restart moves into the header as an icon. | Reference header pattern; frees the bottom bar for Undo and Hint. | UX8C |
| 7 | Timer: removed from every game now; per-game flag `showsTimer` (default false); if a game turns it on, it is small text, not a pill. No Settings switch. | Owner: "hide them, enable only if needed". Times are still recorded. | UX8C |
| 8 | Undo bottom-left, Hint bottom-right (round icon buttons, one-word labels, count badge on Hint); Undo greyed when nothing to undo. | Thumb reach; reference pattern. | UX8C |
| 9 | Back on the play screen goes to Home (owner decision); system back does the same. Result screen back unchanged. | Owner decision 2 Dec. | UX8C |
| 10 | Result screen: one result line + one big Next at the bottom; Replay/Home as small text buttons; time, hints, mistakes behind "Details" (collapsed). Interstitial rule unchanged (only after Next). | One target per screen; keep AGENTS rule 1. | UX8D |
| 11 | UX5 items 4–6: Calendar "no repair" line and day count removed; Statistics time tiles hidden until a timed solve. Items 1, 7, 8 counted as done by UX7B/UX8B. | Owner approved the UX5 list on 1 Dec. | UX5C |
| 12 | Calendar shows "N-day streak" even with no freeze left (the Codex version hid the whole line when freezes were 0). Only the "0 freezes" part is hidden. | A real streak is the one number worth showing; zero freezes is the noise. | UX5C (lead fix) |
| 13 | Result screen drops the "Personal best" banner; best time lives in Details. Daily and level both say "Next". Back is a small text button "Back". | One target per screen; with the timer hidden, a time banner would be the only timer-like thing left. | UX8D |
| 14 | Merged UX8C with the instrumented UI tests (androidTest) left as they were: they no longer compile on `main` for older reasons (`onCheck`, `layout` refs). Unit tests are the gate. | Not caused by this work; fixing it is its own card (UX9-androidTest). | UX8C |
| 15 | Codex runner now quotes `"-Pkotlin.compiler.execution.strategy=in-process"`; PowerShell split the bare flag and every run before 13:15 could not compile. | Runs can now check their own work. | runner |
| 16 | Started UX8F (Minesweeper Dig/Flag toggle + mines-left pill) and UX8E (score pill for games vs the computer, pale Dots and Boxes tracks) after UX8C merged. | Next items in the UX8 plan (sections 7–8). | UX8E, UX8F |
| 17 | Back from a game vs the computer also goes Home (UX8C wired only grid and play games). System Back follows, because each play screen routes it through the same `onBack`. | Owner decision 9 covers every level. | lead fix |
| 18 | Fixed a lint error that UX8B had put on `main` (game page read pack names through `LocalContext`). | Lint is part of the gate. | lead fix |
| 19 | Started a Claude builder on UX9A (make the instrumented UI tests compile and match UX8) instead of deleting them. | They are the only on-device layout checks (32 screenshot sizes); needed before the next phone pass. | UX9A |

## After 14:00 (owner back)

| # | Decision | Why | Card |
|---|---|---|---|
| 20 | Score pill: "You n vs Computer n" in each side's colour under the play header, a short underline under whoever's turn it is; each side stays in place. Four in a Row shows names only (no count makes sense). The pill hides once the match ends. | Plan section 7; one place to read who is winning. | UX8E |
| 21 | The words "Your turn" / "Computer is thinking" are gone from the screen; the pill underline shows the turn and screen readers hear it. Dots and Boxes keeps "computer moved …" spoken-only (as UX7A). | Less reading; no moving text. | UX8E (lead fix) |
| 22 | Reversi's own disc-count line above the board removed (the pill shows it). Player = black discs. | No duplicate numbers. | UX8E (lead fix) |
| 23 | Minesweeper: Dig/Flag toggle in the bottom bar; long press still flags; mines-left pill (moves above the board under 440 dp width). Mode resets per puzzle. | Plan section 8; reference pattern. | UX8F |
| 24 | Settings tests now clean their temp folder best-effort; on Windows DataStore can still hold a temp file, which failed the suite at random. | Flaky gate. | lead fix |
| 25 | Phone build only after the whole batch is merged and green (owner rule). | Owner: no half-baked builds. | — |

## Phone pass 2 Dec 15:25 (bug batch)

| # | Decision | Why | Card |
|---|---|---|---|
| 26 | Intro levels: no name at all; the Play button says "Play"; the header shows only "<Game> · <Difficulty>"; coach text shows in the same card as a hint; Skip button and dimmed spotlight removed. | Owner: "never use guided intro with name, just show hints". | FIX1 |
| 27 | Startup: Home waits on its paper background (no spinner) until its data is ready, at most 1.5 s; after that it always shows live data. No splash library added (not a dependency). | Owner: "load exactly when it opens"; no new libraries. | FIX2 |
| 28 | Block Escape: a flick at or above 1000 px/s slides to the end; a slow drag moves by the dragged distance. One slide is one undo step. | Owner: one swipe moving one cell is bad UX. | FIX4 |
| 29 | Card drags: dragged cards are hidden in the source pile; illegal or cancelled drops fly back in 150 ms. Applied to Spider, Klondike and FreeCell. | Owner: the dragged card was copied, not moved. | FIX3 |
| 30 | FIX8 slims the play bar but adds no ad slot: AGENTS.md hard rule 1 (no ad during a puzzle) stands until the owner says otherwise. | Owner mentioned a future banner; the rule conflict is raised with the owner. | FIX8 |
| 31 | Fidelity: recommend no engine and no rewrite; rebuild the presentation in Compose with Colour Sort as the showcase. Waiting for owner decisions (art source, sound budget, libraries). | Research report. | research |

## Owner answers, 3 Dec

| # | Decision | Why | Card |
|---|---|---|---|
| 32 | Art from CC0 and CC BY sources is allowed; CC BY files are listed on a Credits screen and in `docs/assets-licences.md`. | Owner: "these are okay". | assets |
| 33 | No APK size limit. Sound defaults stay effects on, music off. | Owner: "no limit on APK size". | FIX9 |
| 34 | Lottie and the baseline-profile plugin may be added. | Owner: "are allowed". | assets, perf |
| 35 | Bottom banner on Home and play after 90 s of app uptime; never over the board; none for Premium. Replaces decision 30. | Owner: "we can go for banner ads ... start them in 90 seconds of app uptime". | BAN1 |
| 36 | Downloads on PC 1 only from clean, well-known sources (official sites, GitHub releases of known projects, Google Fonts); no executables or installers. | Owner: SentinelOne must not flag them. | assets |

