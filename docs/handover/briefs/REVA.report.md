COMMIT: none (review only)

1. **bug** — [ColourSortBoard.kt](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVA/app/src/main/kotlin/com/datathecodie/witgrid/games/coloursort/ColourSortBoard.kt:113): If Continue, restart, or another state change replaces the board during a pour, the effect keeps running and applies the pending action to the new state. Key the effect to the relevant puzzle state and cancel or clear the pending pour when that state changes.
2. **bug** — [ColourSortBoard.kt](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVA/app/src/main/kotlin/com/datathecodie/witgrid/games/coloursort/ColourSortBoard.kt:113): Enabling reduce motion during a pour does not snap it to completion; `LaunchedEffect` is keyed only by `pour`, so the setting change does not restart the effect. Include `options.reduceMotion` in the keys and commit the action immediately when it becomes enabled.
3. **perf** — [NutsBoltsBoard.kt](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVA/app/src/main/kotlin/com/datathecodie/witgrid/games/nutsbolts/NutsBoltsBoard.kt:363): During each flight frame, `drawHexNut` creates `Path` objects and an Android `Paint` for every moving nut. Reuse cached paths and paint, or draw the nut marks with Compose text/layout outside the per-frame draw lambda.

Colour Sort: 2 problems  
Number Merge: no problems  
Nuts and Bolts: 1 problem

## Handoff: REVA
Status: done
Changed: none (review only)
Commands run: source and diff inspection -> pass
Decisions: Reported only actionable findings in scope
Open questions: none