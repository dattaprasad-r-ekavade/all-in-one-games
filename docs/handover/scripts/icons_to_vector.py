"""Convert single-colour icon SVGs (Material Symbols, Phosphor) to Android vector drawables.

usage: py -I icons_to_vector.py <out_dir> <source.svg>=<drawable_name> ...
Fill is black; Compose `Icon` tints it. Material Symbols use viewBox "0 -960 960 960",
so the paths are shifted down by a group translate.
"""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SVG_NS = "{http://www.w3.org/2000/svg}"


def convert(source: Path, note: str) -> str:
    root = ET.parse(source).getroot()
    view_box = root.get("viewBox") or f"0 0 {root.get('width')} {root.get('height')}"
    min_x, min_y, width, height = (float(v) for v in view_box.split())
    paths = [e.get("d") for e in root.iter(SVG_NS + "path")]
    if not paths:
        raise ValueError(f"{source}: no path")
    for element in root.iter():
        tag = element.tag.replace(SVG_NS, "")
        if tag not in ("svg", "path", "g", "title"):
            raise ValueError(f"{source}: unsupported element {tag}")
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        f"<!-- {note}; see docs/assets-licences.md. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        f'    android:viewportWidth="{width:g}"',
        f'    android:viewportHeight="{height:g}">',
        f'    <group android:translateX="{-min_x + 0:g}" android:translateY="{-min_y:g}">',
    ]
    lines += [f'        <path android:fillColor="#FF000000" android:pathData="{d}" />' for d in paths]
    lines += ["    </group>", "</vector>"]
    return "\n".join(lines) + "\n"


def main(out_dir: str, pairs):
    for pair in pairs:
        source, name = pair.split("=")
        note = "Phosphor Icons (MIT)" if "phosphor" in source else "Material Symbols Rounded, filled (Apache 2.0)"
        Path(out_dir, f"{name}.xml").write_text(convert(Path(source), note), encoding="utf-8", newline="\n")
        print(name)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
