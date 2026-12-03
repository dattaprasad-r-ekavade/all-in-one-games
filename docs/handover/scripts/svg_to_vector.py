"""Convert the simple chess SVGs (path, circle, rect, solid fills, rotate) to Android vector drawables."""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

SVG_NS = "{http://www.w3.org/2000/svg}"
NAMES = {"K": "king", "Q": "queen", "R": "rook", "B": "bishop", "N": "knight", "P": "pawn"}


def class_fills(root):
    fills = {}
    for style in root.iter(SVG_NS + "style"):
        for name, colour in re.findall(r"\.([\w-]+)\{fill:(#[0-9a-fA-F]{3,6})\}", style.text or ""):
            fills[name] = colour
    return fills


def fill_of(element, fills):
    match = re.search(r"fill:(#[0-9a-fA-F]{3,6})", element.get("style", ""))
    if match:
        return match.group(1)
    for name in element.get("class", "").split():
        if name in fills:
            return fills[name]
    return element.get("fill", "#000000")


def num(value):
    return float(value)


def fmt(value):
    text = f"{value:.3f}".rstrip("0").rstrip(".")
    return text if text else "0"


def circle_path(element):
    cx, cy, r = num(element.get("cx")), num(element.get("cy")), num(element.get("r"))
    return (f"M{fmt(cx - r)},{fmt(cy)} a{fmt(r)},{fmt(r)} 0 1,0 {fmt(2 * r)},0 "
            f"a{fmt(r)},{fmt(r)} 0 1,0 {fmt(-2 * r)},0 Z")


def rect_path(element):
    x, y = num(element.get("x", "0")), num(element.get("y", "0"))
    w, h = num(element.get("width")), num(element.get("height"))
    rx = num(element.get("rx", element.get("ry", "0")))
    ry = num(element.get("ry", element.get("rx", "0")))
    rx, ry = min(rx, w / 2), min(ry, h / 2)
    if rx == 0 and ry == 0:
        return f"M{fmt(x)},{fmt(y)} h{fmt(w)} v{fmt(h)} h{fmt(-w)} Z"
    return (f"M{fmt(x + rx)},{fmt(y)} h{fmt(w - 2 * rx)} a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(rx)},{fmt(ry)} "
            f"v{fmt(h - 2 * ry)} a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(-rx)},{fmt(ry)} "
            f"h{fmt(-(w - 2 * rx))} a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(-rx)},{fmt(-ry)} "
            f"v{fmt(-(h - 2 * ry))} a{fmt(rx)},{fmt(ry)} 0 0,1 {fmt(rx)},{fmt(-ry)} Z")


def shape(element, fills, indent):
    tag = element.tag.replace(SVG_NS, "")
    if tag == "path":
        data = element.get("d")
    elif tag == "circle":
        data = circle_path(element)
    elif tag == "rect":
        data = rect_path(element)
    else:
        return []
    line = f'{indent}<path android:fillColor="{fill_of(element, fills)}" android:pathData="{data}" />'
    transform = element.get("transform")
    if not transform:
        return [line]
    match = re.fullmatch(r"rotate\(([-\d.]+) ([-\d.]+) ([-\d.]+)\)", transform.strip())
    if not match:
        raise ValueError(f"unsupported transform {transform}")
    angle, px, py = match.groups()
    return [f'{indent}<group android:rotation="{angle}" android:pivotX="{px}" android:pivotY="{py}">',
            "    " + line, f"{indent}</group>"]


def convert(source: Path) -> str:
    root = ET.parse(source).getroot()
    fills = class_fills(root)
    _, _, width, height = root.get("viewBox").split()
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- Generated from lichess rhosgfx pieces (CC0 1.0, RhosGFX); see docs/assets-licences.md. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{width}dp"',
        f'    android:height="{height}dp"',
        f'    android:viewportWidth="{width}"',
        f'    android:viewportHeight="{height}">',
    ]
    for element in root.iter():
        lines += shape(element, fills, "    ")
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def main(source_dir: str, out_dir: str):
    out = Path(out_dir)
    for source in sorted(Path(source_dir).glob("*.svg")):
        colour = "white" if source.stem[0] == "w" else "black"
        name = f"chess_piece_{colour}_{NAMES[source.stem[1]]}.xml"
        (out / name).write_text(convert(source), encoding="utf-8", newline="\n")
        print(name)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
