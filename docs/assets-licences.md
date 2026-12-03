# Asset sources and licences

Every third-party file in the app is listed here with its source and licence. Check the licence again when a file is imported. Allowed: CC0, CC BY (credit on the Credits screen), SIL OFL, Apache 2.0, MIT. Not allowed: any NC (non-commercial) licence, GPL, AGPL, CC BY-SA.

Staging folder on PC 1 (outside the repo): `../witgrid-assets/`. Files there are not in the app until a card imports them.

| Asset | Files | Source | Licence | Credit needed | Status |
|---|---|---|---|---|---|
| Chess pieces "rhosgfx" | 12 SVG (`chess-rhosgfx/`) | https://raw.githubusercontent.com/lichess-org/lila/master/public/piece/rhosgfx/ (licence listed in lichess `COPYING.md`) | CC0 1.0, by RhosGFX | No (courtesy credit on the Credits screen) | Downloaded 3 Dec. Chosen. |
| Chess pieces, Witgrid recolour | 12 SVG (`chess-witgrid/`) | rhosgfx with the dark set recoloured to charcoal (`#d1774b` to `#5b6170`, `#bb5938` to `#454a56`, `#9c3d29` to `#2f323a`); light set unchanged | CC0 (derived) | No | Imported 3 Dec as `res/drawable/chess_piece_*.xml` (converter: `docs/handover/scripts/svg_to_vector.py`). |
| Chess pieces "chessnut" | 12 SVG (`chess-chessnut/`) | https://raw.githubusercontent.com/lichess-org/lila/master/public/piece/chessnut/ | Apache 2.0, by Alexis Luengas (`_meta/chessnut-LICENSE.txt`) | Licence notice | Downloaded for comparison. Not used. |
| Display font Lilita One | `font/LilitaOne-Regular.ttf`, `font/OFL.txt` | https://raw.githubusercontent.com/google/fonts/main/ofl/lilitaone/ | SIL OFL 1.1 | Licence notice | Imported 3 Dec as `res/font/lilita_one_regular.ttf`; licence in `assets/licences/lilita-one-OFL.txt`. |
| Kenney UI, audio and card packs | none yet | https://kenney.nl/assets | CC0 | No | **Not downloaded on PC 1**: the TLS certificate for kenney.nl is replaced in transit on this PC (`SEC_E_UNTRUSTED_ROOT`). Download on PC 2. Never bypass certificate checks. |

All SVGs were checked for scripts and external links before use (none found).

## Icons (3 Dec)

| Asset | Files | Source | Licence | Credit needed | Status |
|---|---|---|---|---|---|
| Material Symbols Rounded, filled | 27 icons: arrow_back, calendar_month, close, info, settings, bar_chart, undo, redo, restart_alt, lightbulb, check, zoom_in, fit_screen, edit_note, ink_eraser, flag, auto_awesome, autorenew, diamond, check_circle, radio_button_unchecked, volume_up, music_note, emoji_events, star | https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/<name>/materialsymbolsrounded/<name>_fill1_24px.svg | Apache 2.0 (Google) | Licence notice | Imported as `res/drawable/ic_*.xml` (converter: `docs/handover/scripts/icons_to_vector.py`). |
| Phosphor "bomb" (fill) | `ic_mine.xml` | https://raw.githubusercontent.com/phosphor-icons/core/main/assets/fill/bomb-fill.svg | MIT (Phosphor Icons) | Licence notice | Imported 3 Dec. |
