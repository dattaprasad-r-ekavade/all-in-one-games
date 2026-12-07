# Play Store graphics

Status: shot list for the closed-test listing, 7 Dec 2026. The owner approves the final set (H5).

## What Play needs

| Asset | Size | Have | Required |
|---|---|---|---|
| App icon | 512×512 PNG | `art/play-icon-512.png` (draft) | Yes |
| Feature graphic | 1024×500 PNG or JPEG | `art/feature-graphic.png` (7 Dec; source `art/source/feature-graphic.html`, rendered with headless Edge) | Yes |
| Phone screenshots | 2 to 8; 1080×1920 here | `screenshots/phone/01.png` to `08.png` (7 Dec, PC 2) | Yes, at least 2; take 8 |
| 10-inch tablet screenshots | up to 8; 1920×1200 here | `screenshots/tablet/01.png` to `04.png` (7 Dec, PC 2) | No, but needed to be shown well on tablets; take 4 |
| 7-inch tablet screenshots | up to 8 | optional | No |

## How to capture (PC 2)

1. Install the closed-test or debug build on the emulator. Test ads look like real ads in a screenshot, so capture with ads out of view: do every shot in the **first 90 seconds** after opening the app (no banner yet), or turn on Premium with a licence-test purchase first.
2. Run `bash docs/handover/scripts/store-screenshots.sh phone`. It sets the screen to 1080×1920, sets a clean status bar (09:30, full battery and signal, no notifications), and saves each shot when you press Enter. It restores the screen when you finish.
3. For tablets, run it again with `tablet`. It sets 1920×1200 landscape.
4. Copy the PNG files into `docs/store/screenshots/phone/` and `docs/store/screenshots/tablet/`, and commit them.

Tips: put each board in an interesting middle state, not empty and not solved. Avoid real names in any text. Use English for the main listing; the same shots can be retaken per language later (H13).

## Captured set (7 Dec, PC 2, Pixel 6a API 35 emulator, debug build at `55c7c030`)

Phone: 01 Home, 02 Killer Sudoku (Medium, half filled, notes, a selected cell), 03 Colour Sort (one tube lifted), 04 Solitaire (mid-game), 05 Chess against the computer (middle game), 06 Pet Crowns first level with the tip, 07 Nuts & Bolts (dark), 08 daily calendar (dark). Tablet: 01 Home, 02 Sudoku, 03 FreeCell, 04 Four in a Row (dark).

- No ads are visible: every shot was taken within 90 s of opening the app. Status bar in demo mode (09:30).
- Shot 08 shows a **staged demo streak**: completions for 1 to 6 Dec and a 6-day streak were written into the emulator's app data, because an emulator on a Play image cannot change its date.
- Tablet 04 uses Four in a Row, not Reversi: in dark theme the Reversi black discs were not visible when the set was taken (fixed by RVD1 the same day; Reversi can be used in a later set).
- On a 10-inch tablet, Home and the card boards use only part of the width. The shots show the app as it is today.

## Phone shot list (in this order; the first 3 matter most)

| # | Screen | State | Theme |
|---|---|---|---|
| 1 | Home | Top of the game grid with Today's puzzles card | Light |
| 2 | Killer Sudoku | Half filled, one cell selected, notes visible | Light |
| 3 | Colour Sort | Mid-level, one tube selected or pouring | Light |
| 4 | Solitaire | Mid-game, several columns built | Light |
| 5 | Chess | Against the computer, middle game | Light |
| 6 | Pet Crowns or Nonogram | First level with the tip and highlighted cells, or a hint shown | Light |
| 7 | Nuts & Bolts or Number Link | Mid-level | Dark |
| 8 | Daily calendar | Streak of several days, some days completed | Dark |

## Tablet shot list (landscape)

| # | Screen | Theme |
|---|---|---|
| 1 | Home | Light |
| 2 | Sudoku mid-game | Light |
| 3 | FreeCell or Spider Solitaire mid-game | Light |
| 4 | Reversi or Four in a Row against the computer | Dark |

## Captions (optional)

Plain screenshots are allowed. If the owner wants a caption band above each phone shot, the lead can add one after the plain set is approved. Suggested captions, no game count (plan section 4):

1. Logic, card and board games. All offline.
2. Every logic puzzle has one solution, no guessing.
3. Calm sorting puzzles.
4. Classic solitaire, deals you can win.
5. Play chess and more against the computer.
6. Hints show the next logical step.
7. Light and dark themes.
8. A daily puzzle and your streak.
