"""Checks app translations against the English source resources.

Usage: python scripts/check_translations.py [locale ...]   (default: every values-xx folder found)

For each translated file it checks: the XML parses; every translatable English entry exists and no
extra or untranslatable entry was added; format placeholders match exactly; apostrophes are escaped;
plural quantities fit the language; and no banned trademark name appears (AGENTS.md rule 4).
Exit code 1 when any check fails. Standard library only.
"""
import glob
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdfxXcb%]")
PLURAL_QUANTITIES = {"de": {"one", "other"}, "ja": {"other"}, "fr": {"one", "many", "other"},
                     "ko": {"other"}, "es": {"one", "many", "other"}, "pt-rBR": {"one", "many", "other"}}
REQUIRED_PLURALS = {"de": {"one", "other"}, "ja": {"other"}, "fr": {"one", "other"},
                    "ko": {"other"}, "es": {"one", "other"}, "pt-rBR": {"one", "other"}}
BANNED = ["Queens", "Tango", "LinkedIn", "NYT", "Takuzu", "Binairo", "Picross", "KenKen", "Tetris",
          "Block Blast", "2048", "Flow Free", "Rush Hour", "Wordle", "Meowdoku", "Petdoku", "UNO",
          "Yahtzee", "Connect Four", "Connect 4", "Battleship", "Othello", "Unblock Me", "Amaze",
          "Ludo King", "Scrabble", "Boggle", "Vier gewinnt", "Mensch ärgere", "Kniffel",
          "オセロ", "ナンプレ", "ピクロス", "ぷよぷよ"]
BANNED_WORD = {"Zip", "UNO"}


def placeholders(text):
    return sorted(p for p in PLACEHOLDER.findall(text) if p != "%%")


def text_of(element):
    return "".join(element.itertext())


def raw_values(path):
    """Raw inner XML of each <string> and plural <item>, for escaping checks."""
    raw = open(path, encoding="utf-8").read()
    values = {}
    for name, body in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', raw, re.S):
        values[name] = body
    for name, body in re.findall(r'<plurals name="([^"]+)"[^>]*>(.*?)</plurals>', raw, re.S):
        for quantity, item in re.findall(r'<item quantity="([^"]+)">(.*?)</item>', body, re.S):
            values[f"{name}#{quantity}"] = item
    return values


def entries(path):
    tree = ET.parse(path)
    result = {}
    for element in tree.getroot():
        name = element.get("name")
        if name is None:
            continue
        translatable = element.get("translatable", "true") != "false"
        if element.tag == "string":
            result[name] = ("string", translatable, text_of(element))
        elif element.tag == "plurals":
            items = {item.get("quantity"): text_of(item) for item in element.findall("item")}
            result[name] = ("plurals", translatable, items)
        elif element.tag == "string-array":
            result[name] = ("array", translatable, [text_of(item) for item in element.findall("item")])
    return result


def check_locale(locale):
    problems = []
    folder = os.path.join(RES, f"values-{locale}")
    language = locale.split("-")[0]
    for source in sorted(glob.glob(os.path.join(RES, "values", "strings*.xml"))):
        name = os.path.basename(source)
        english = entries(source)
        wanted = {key for key, value in english.items() if value[1]}
        target = os.path.join(folder, name)
        if not os.path.exists(target):
            if wanted:
                problems.append(f"{locale}/{name}: missing file ({len(wanted)} entries)")
            continue
        try:
            translated = entries(target)
        except ET.ParseError as error:
            problems.append(f"{locale}/{name}: XML error {error}")
            continue
        for key in sorted(wanted - translated.keys()):
            problems.append(f"{locale}/{name}: missing {key}")
        for key in sorted(translated.keys() - wanted):
            reason = "not translatable" if key in english else "not in English"
            problems.append(f"{locale}/{name}: extra {key} ({reason})")
        for key in sorted(wanted & translated.keys()):
            kind, _, source_value = english[key]
            _, _, target_value = translated[key]
            if kind == "string":
                if placeholders(source_value) != placeholders(target_value):
                    problems.append(f"{locale}/{name}: placeholders differ in {key}: "
                                    f"{placeholders(source_value)} vs {placeholders(target_value)}")
                if not target_value.strip():
                    problems.append(f"{locale}/{name}: empty {key}")
            elif kind == "plurals":
                quantities = set(target_value)
                allowed = PLURAL_QUANTITIES.get(locale, {"zero", "one", "two", "few", "many", "other"})
                required = REQUIRED_PLURALS.get(locale, {"other"})
                if not required <= quantities or not quantities <= allowed:
                    problems.append(f"{locale}/{name}: plural quantities of {key} are {sorted(quantities)}, "
                                    f"need {sorted(required)} within {sorted(allowed)}")
                english_placeholders = placeholders(source_value.get("other", ""))
                for quantity, value in target_value.items():
                    if placeholders(value) != english_placeholders:
                        problems.append(f"{locale}/{name}: plural {key}[{quantity}] placeholders "
                                        f"{placeholders(value)} vs {english_placeholders}")
            elif kind == "array" and len(source_value) != len(target_value):
                problems.append(f"{locale}/{name}: array {key} has {len(target_value)} items, English {len(source_value)}")
        for key, body in raw_values(target).items():
            quoted = body.startswith('"') and body.endswith('"')
            if not quoted and re.search(r"(?<!\\)'", body):
                problems.append(f"{locale}/{name}: unescaped apostrophe in {key}")
            # Multi-line values (indented on their own lines) are collapsed by aapt, like the English ones.
            if not quoted and "\n" not in body and body != body.strip() and body.strip():
                problems.append(f"{locale}/{name}: leading or trailing space not quoted in {key}")
            plain = re.sub(r"<[^>]+>", "", body)
            for word in BANNED:
                if word in BANNED_WORD:
                    if re.search(rf"\b{re.escape(word)}\b", plain):
                        problems.append(f"{locale}/{name}: banned name '{word}' in {key}")
                elif word in plain and language != "en":
                    problems.append(f"{locale}/{name}: banned name '{word}' in {key}")
    return problems


def main():
    locales = sys.argv[1:] or sorted(
        os.path.basename(path)[len("values-"):]
        for path in glob.glob(os.path.join(RES, "values-*"))
        if re.fullmatch(r"values-[a-z]{2}(-r[A-Z]{2})?", os.path.basename(path))
    )
    problems = []
    for locale in locales:
        problems += check_locale(locale)
    for problem in problems:
        print(problem)
    print(f"checked {', '.join(locales) or 'no locales'}: {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
