# Asset sources and licences

Every third-party file in the app is listed here with its source and licence. Check the licence again when a file is imported. Allowed: CC0, CC BY (credit on the Credits screen), SIL OFL, Apache 2.0, MIT. Not allowed: any NC (non-commercial) licence, GPL, AGPL, CC BY-SA.

Staging folder on PC 1 (outside the repo): `../witgrid-assets/`. Files there are not in the app until a card imports them.

| Asset | Files | Source | Licence | Credit needed | Status |
|---|---|---|---|---|---|
| Chess pieces "rhosgfx" | 12 SVG (`chess-rhosgfx/`) | https://raw.githubusercontent.com/lichess-org/lila/master/public/piece/rhosgfx/ (licence listed in lichess `COPYING.md`) | CC0 1.0, by RhosGFX | No (courtesy credit on the Credits screen) | Downloaded 3 Dec. Chosen. |
| Chess pieces, Witgrid recolour | 12 SVG (`chess-witgrid/`) | rhosgfx with the dark set recoloured to charcoal (`#d1774b` to `#5b6170`, `#bb5938` to `#454a56`, `#9c3d29` to `#2f323a`); light set unchanged | CC0 (derived) | No | Imported 3 Dec as `res/drawable/chess_piece_*.xml` (converter: `docs/handover/scripts/svg_to_vector.py`). |
| Chess pieces "chessnut" | 12 SVG (`chess-chessnut/`) | https://raw.githubusercontent.com/lichess-org/lila/master/public/piece/chessnut/ | Apache 2.0, by Alexis Luengas (`_meta/chessnut-LICENSE.txt`) | Licence notice | Downloaded for comparison. Not used. |
| Display font Lilita One | `font/LilitaOne-Regular.ttf`, `font/OFL.txt` | https://raw.githubusercontent.com/google/fonts/main/ofl/lilitaone/ | SIL OFL 1.1 | Licence notice | Imported 3 Dec as `res/font/lilita_one_regular.ttf`; licence in `assets/licences/lilita-one-OFL.txt`. |
| Kenney UI and card art packs | none yet | https://kenney.nl/assets | CC0 | No | Not downloaded. kenney.nl blocks command-line downloads (HTTP 403 on PC 2) and its certificate is replaced on PC 1. Use the OpenGameArt copies below. |
| Kenney "Interface Sounds" 1.0 | `res/raw/sfx_tap` (click_004), `sfx_place` (drop_002), `sfx_invalid` (error_004), `sfx_undo` (back_002), `sfx_hint` (question_002), `sfx_merge` (pluck_002), `sfx_pour` (glass_002) | https://opengameart.org/content/interface-sounds (`kenney_interfaceSounds.zip`, uploaded by Kenney) | CC0 1.0 (`License.txt` in the zip) | No (courtesy credit in `assets/licences/credits.txt`) | Imported 7 Dec on PC 2 (SND1), files unchanged. |
| Kenney "Casino Audio" 1.1 | `res/raw/sfx_card_flip` (card-place-2) | https://opengameart.org/content/54-casino-sound-effects-cards-dice-chips (`kenney_casino-audio.zip`) | CC0 1.0 (`License.txt` in the zip) | No (courtesy credit) | Imported 7 Dec on PC 2 (SND1), file unchanged. |
| Kenney "Short jingles" | `res/raw/sfx_win` (jingles_STEEL02, rising), `sfx_lose` (jingles_STEEL01, falling) | https://opengameart.org/content/85-short-music-jingles (`jingleSounds_Kenney.zip`) | CC0 1.0 (`license.txt` in the zip) | No (courtesy credit) | Imported 7 Dec on PC 2 (SND1), files unchanged. No music loop yet: `music_main` is absent and music is off by default. |

All SVGs were checked for scripts and external links before use (none found).

## Icons (3 Dec)

| Asset | Files | Source | Licence | Credit needed | Status |
|---|---|---|---|---|---|
| Material Symbols Rounded, filled | 27 icons: arrow_back, calendar_month, close, info, settings, bar_chart, undo, redo, restart_alt, lightbulb, check, zoom_in, fit_screen, edit_note, ink_eraser, flag, auto_awesome, autorenew, diamond, check_circle, radio_button_unchecked, volume_up, music_note, emoji_events, star | https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/<name>/materialsymbolsrounded/<name>_fill1_24px.svg | Apache 2.0 (Google) | Licence notice | Imported as `res/drawable/ic_*.xml` (converter: `docs/handover/scripts/icons_to_vector.py`). |
| Phosphor "bomb" (fill) | `ic_mine.xml` | https://raw.githubusercontent.com/phosphor-icons/core/main/assets/fill/bomb-fill.svg | MIT (Phosphor Icons) | Licence notice | Imported 3 Dec. |
