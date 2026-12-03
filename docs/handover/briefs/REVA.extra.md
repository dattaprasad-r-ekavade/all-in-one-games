# REVA: code review of the three game restyles (report only)

REVIEW ONLY. Do not change any file. Your whole output is the report in your final message.

Scope: the app code changed since commit `af7c8fad` in
`app/src/main/kotlin/com/datathecodie/witgrid/games/coloursort/**`, `games/numbermerge/**`, `games/nutsbolts/**`, and their tests under `app/src/test/kotlin/.../games/<same>/`. See it with `git diff af7c8fad HEAD -- <path>`. Also read `ui/style/Sticker.kt`, `ui/style/Motion.kt` (the shared kit they use).

This code was written without compiling (this PC does not run Java). Look for, in this order:
1. Compile errors: wrong imports, wrong API signatures (Compose BOM 2026.09.00), composable calls outside composable context, suspend calls outside coroutines, type mismatches (Int/Float/Long, Dp/Float), missing `when` branches, references to removed symbols anywhere in app/src (main, test, androidTest).
2. Unit tests that would fail: trace expected values by hand against the implementation.
3. Runtime bugs: animation state that never resets, races between a running animation and new input or a new engine state (undo, restart, Continue, level change while animating), stale `remember` keys, crashes (index out of range, division by zero on empty boards, NaN sizes), reduce motion not jumping to the end state, taps lost or doubled, the board drawn wrong for a frame.
4. Accessibility and theme regressions: content descriptions or colour-blind marks (hatch patterns, numbers) removed, text contrast below 3:1 on any fill in light or dark theme.
5. Performance: allocations inside draw lambdas every frame (Path, Brush, TextLayoutResult, lists), recomposition every animation frame of large subtrees, animations that keep running when idle.

Report format: a numbered list, most severe first. Each item: severity (blocker / bug / perf / nit), `file:line`, what goes wrong (a concrete scenario), and the exact fix. Then one line per game: "no problems" or the count. Do not pad: if a category has nothing, skip it.
Start your final message with `COMMIT: none (review only)`.
