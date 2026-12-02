## Brief: FIX6 - Home tiles: even rows, art fills the tile, "New" on the art

Owner (phone, 2 Dec): "keep gaps and spacing in home page tiles and fill up empty spaces in image and New tab. now they make the screen uneven when one row has one new and one opened app."
Today (UX8A) a tile is: square preview, name (2 lines), then an optional "New" chip below - so a tile with "New" is taller than its neighbour and rows look uneven. The preview art does not fill the tile.

1. Every tile in a row has exactly the same height regardless of "New" (use `Modifier.height(IntrinsicSize.Max)` on the row + `fillMaxHeight()` on tiles, or a fixed layout). Equal 12 dp gaps horizontally and vertically; equal outer margins (16 dp).
2. The preview art fills the full tile width edge to edge at the top (no inner white frame/padding around it), clipped to the tile's top corners; the name sits under it with 8-10 dp padding.
3. "New" becomes a small badge overlaid on the art's top-right corner (accent fill, onAccent text, labelSmall, rounded 8 dp, 6 dp inset), not a chip under the name.
4. Name: max 2 lines, `minLines = 2` kept so all tiles align; ellipsis on overflow; never clipped at font scale 1.3.
5. Daily row stays as is.

Owns: app/src/main/kotlin/com/datathecodie/witgrid/ui/screens/home/** (HomeScreen.kt GameTile/grid only, GameBoardPreview.kt sizing only), app/src/main/res/values/strings_home.xml, tests under ui/screens/home/**.
Tests: a pure function for row grouping/badge visibility if you extract one; keep existing Home tests green.
