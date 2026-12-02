# Owner phone test 2, 1 Dec 2026 (evening build, main at 5c9441c)

The owner installed the build with UX1–UX4 and UX6A–UX6J merged and reported:

| # | Page | Issue (owner's words, tidied) | Card |
|---|---|---|---|
| 1 | Dots and Boxes | The UI blinks too much. | UX7A |
| 2 | Dots and Boxes | The computer's move is still not clear. | UX7A |
| 3 | Dots and Boxes | UI placement still overlaps. | UX7A |
| 4 | First start (Welcome and first popups) | Too much to read for a first-time user. | UX7B |
| 5 | Home | "Easy guided intro" under game icons: show "New" instead. | UX5 item 3 (already approved) |

## Notes for whoever picks this up
- Blinking: suspects are the 1000 ms computer-move highlight (UX3/UX3B), the thinking pause, and any recomposition of the turn bar or score row on each move. Check whether several computer lines in a row (box completions give extra turns) each flash separately. Aim: one calm highlight per computer line that stays until the human moves, no flashing of other UI.
- Computer move clarity: the line owner marks from UX3B are not enough on the phone. Consider a persistent last-computer-move mark (thicker line or dot at its midpoint) plus the owner colour/pattern, and a turn bar that does not jump.
- Overlap: capture on the phone (CPH2767, 363 dp wide, font scale 1.15, dark theme) before fixing. Check the score row, turn bar and board on 4x4, 5x5 and 6x6.
- First start: cut the Welcome pages and first-run popups to the minimum (one short screen, or none), and show tips in context later. List what is shown today before changing it.
