## Brief: FIX8 - Slim play bottom bar: board gets the space

Owner: "please be mindful of screen real estate, bottom banners are too big and take over a lot of space." Read docs/reports/ux8-simplify-plan.md and PlayScreenLayout.kt (UX8C corner controls: Undo bottom-left, Hint bottom-right, mode tools in the middle, labels under icons).

1. Bottom bar total height at most 64 dp at font scale 1.0 (today it is taller: 56 dp buttons + label + padding + divider). Use 48 dp touch targets with 24 dp icons, label 11 sp directly under the icon (drop the label at font scale > 1.3; contentDescription stays). No divider line above the bar; no extra vertical padding.
2. The status/message area above the bar (`PlayMessages`, fixed min height 40 dp) must take 0 height when there is no message, but must not make the board jump when a message appears: overlay messages on the bottom edge of the board area (a translucent card) instead of pushing layout.
3. Check the per-game `gameControls` rows (e.g. number pads in sudoku-like games) still fit and are not clipped at 360x640 dp.
4. Do NOT add any ad view or ad slot to the play screen (AGENTS.md hard rule 1: no ad during a puzzle).

Owns: app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/play/PlayScreenLayout.kt, ui/screens/play/PlayIcons.kt, tests under ui/screens/play/**.
Tests: a layout-height function for the bar (font scale 1.0 and 1.5) if you extract one; keep play tests green.
