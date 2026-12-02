# Handover: UX pass, PC 1, 1 Dec 2026 (18:20)

## Merged on main today
UX1, UX2, UX3, UX3B, UX4, UX6A, UX6B, UX6C, UX6D, UX6E, UX6F, UX6H, UX6I, UX6J.

Merge fixes made by the lead:
- UX3B: Dots and Boxes saves are now version 3 (line owners). Version 2 saves (builds of 1 Dec) load with neutral lines. Test: `codecReadsVersionTwoSavesWithoutLineOwners`.
- UX6E: Number Merge tile keeps the UX4 glyph text and the UX6E repeat marks.
- UX6F: Minesweeper flag and mine symbols were double-encoded by Codex; repaired. Pet Crowns region aids are OFF by default (owner decision).
- UX6H: missing imports in `ChessBoardStateTest`.
- UX6J: import conflict in `CrazyEightsBoard.kt`.
- UX3B + UX6H: Ludo token keeps the UX6H layout with the UX3B computer-move highlight.

## Tests run
Per-branch targeted tests, then on main after the last merges: `:engine:test --tests "*engine.dotsboxes.*"` and `:app:testDebugUnitTest --tests "*games.*" --tests "*.play.*"` -> pass.
NOT run yet on main: the full `:app:testDebugUnitTest`, `:app:lintDebug`, and `./gradlew check`. Run the full app tests + lint first.

## Next
1. Full app tests + lint on main.
2. UX6G (ready): Codex brief in `docs/reports/ux6g-codex-notes.md` (batch from `docs/reports/ux6-batches.md`).
3. Owner decisions are made: see `docs/reports/owner-decisions-1dec.md`. UX5 is ready; the "Decision? yes" rows need a follow-up batch.
4. Other open cards: WSC, HMC, AID, VB1, DT1.

Note: Codex writes non-ASCII symbols badly at times. Before merging a Codex branch, scan its diff for mojibake (`Ã`, `Â`, `â€`, `âš`, `âœ`).
5. Phone test 2 feedback: `docs/reports/owner-feedback-1dec-phone2.md` (cards UX7A, UX7B). UX7A first.
6. UX5: items 2, 3 (UX5A) and 9-12 (UX5B) are merged; items 1 and 4-8 are left.
