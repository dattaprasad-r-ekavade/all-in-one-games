# REVB: code review of the rest of today's app changes (report only)

REVIEW ONLY. Do not change any file. Your whole output is the report in your final message.

Scope: every app file changed since commit `af7c8fad` EXCEPT `games/coloursort`, `games/numbermerge`, `games/nutsbolts`. List them with `git diff --name-only af7c8fad HEAD -- app | grep -v "games/numbermerge\|games/nutsbolts\|games/coloursort"` and read each diff with `git diff af7c8fad HEAD -- <file>`. This covers: chess piece art and wood board (`games/tactics/ChessPieceArt.kt`, `ChessBoard.kt`, `TacticsBoard.kt`, vector drawables `res/drawable/chess_piece_*.xml`), display font (`ui/theme/Type.kt`, `res/font/lilita_one_regular.ttf`), credits (`SettingsScreen.kt`, `assets/licences/*`), banner timing (`domain/monetisation/BannerPolicy.kt`, `ForegroundUptimeClock.kt`, `WitgridApp.kt`, `ConfigKeys.kt`, `ads/TestAdIds.kt`), icons (`res/drawable/ic_*.xml`, `PlayIcons.kt`, Minesweeper, Crazy Eights, Home daily rows, Calendar, `BoardThumbnail.kt`, strings), sticker kit (`ui/style/*`), win burst (`ui/effects/WinBurst.kt`, `ResultScreen.kt`), press feedback wiring in `MainActivity.kt`, and the tests for all of these.

This code was written without compiling (this PC does not run Java). Look for, in this order:
1. Compile errors: wrong imports, wrong API signatures (Compose BOM 2026.09.00), composable calls outside composable context, type mismatches, references to removed symbols or deleted strings anywhere in app/src (main, test, androidTest), invalid vector drawable XML.
2. Unit tests or androidTests that would fail: trace expected values by hand; grep androidTest for text, content descriptions or tags that changed.
3. Runtime bugs: crashes, lifecycle mistakes (the uptime clock across rotation, process death, multiple activities), a burst that replays on recomposition or rotation, icons with the wrong tint in dark theme, RTL icons not mirrored, the wood chess board unreadable with highlights, coordinates or check ring on it.
4. Rule checks from AGENTS.md: test ad IDs only, no banned names, user-visible text in strings.xml, no new libraries, no ad during a puzzle except the plan 8.1a banner.
5. Performance: allocations in draw lambdas every frame, painters or text layouts created per cell per frame, needless recomposition.

Report format: a numbered list, most severe first. Each item: severity (blocker / bug / perf / nit), `file:line`, what goes wrong (a concrete scenario), and the exact fix. Then one line per area (chess, font, credits, banner, icons, kit, burst): "no problems" or the count.
Start your final message with `COMMIT: none (review only)`.
