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
