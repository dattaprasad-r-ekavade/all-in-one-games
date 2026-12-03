COMMIT: none (review only)

1. **bug** — [BannerPolicy.kt:14](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVB/app/src/main/kotlin/com/datathecodie/witgrid/domain/monetisation/BannerPolicy.kt:14): The new policy, uptime clock, config keys, and test banner ID are not referenced by any banner host in `app/src/main`. Consequently, no Home or play banner uses the 90-second delay or Premium check. Add a banner host to those screens and wire it to `BannerPolicy`, `WitgridApp.foregroundUptime`, the config values, and `TestAdIds.BANNER`.

2. **bug** — [WinBurst.kt:24](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVB/app/src/main/kotlin/com/datathecodie/witgrid/ui/effects/WinBurst.kt:24): Rotating the device recreates the composition and resets `progress` to `1f`; `LaunchedEffect` then starts the burst again for the same result. Persist a “burst consumed” flag with `rememberSaveable`, keyed by result identity, and only start the animation once for that result.

3. **perf** — [WinBurst.kt:42](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVB/app/src/main/kotlin/com/datathecodie/witgrid/ui/effects/WinBurst.kt:42): `drawBurst` allocates a color array on every animation frame and calls `stickerColorsFor` for each rectangular particle on every frame. Remember the palette and its outline colors outside the draw lambda, keyed by `accent`, then reuse them while drawing.

4. **nit** — [lilita-one-OFL.txt:1](/C:/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt/REVB/app/src/main/assets/licences/lilita-one-OFL.txt:1): `git diff --check` reports trailing whitespace here and at line 22. Remove the trailing spaces.

- chess: no problems
- font: 1
- credits: no problems
- banner: 1
- icons: no problems
- kit: no problems
- burst: 2

## Handoff: REVB
Status: done
Changed: none
Commands run: scoped `git diff`, source searches, XML parsing, and `git diff --check` -> review completed; no build tools run
Decisions: report only actionable findings within the requested scope
Open questions: none