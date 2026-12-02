"""Rebuild docs/PROGRESS.md (the one progress page) and its summary line in DEVELOPMENT_PLAN.md.

Run from the repo root:  python scripts/progress.py

Sources: the status column in docs/TASKS.md, the Result line of each docs/reports/ai-*.md,
and git (branches not merged into main). Nothing else is read, so the page is the same on every PC
that has the same commits and branches.

Each card counts one. A lane row such as "SK1–SK4" counts as four cards. Its status can be one
word for the whole lane ("done", "todo") or a list per card ("SK1 review, SK2 active (Gemini)");
cards that the list does not name count as todo.
"""
import datetime
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TASKS = ROOT / "docs" / "TASKS.md"
PLAN = ROOT / "DEVELOPMENT_PLAN.md"
PAGE = ROOT / "docs" / "PROGRESS.md"
REPORTS = ROOT / "docs" / "reports"
START = "<!-- progress:start -->"
END = "<!-- progress:end -->"

DONE = {"done"}
IN_PROGRESS = {"active", "review"}
WIDTH = 20

GAMES = {
    # Wave 1
    "NB": "Nuts & Bolts", "MI": "Minesweeper", "MP": "Maze Paint", "NM": "Number Merge",
    "SL": "Sliding Puzzle", "ME": "Memory Pairs", "BE": "Block Escape", "YA": "Yatzy",
    "SH": "Shikaku", "SP": "Spider Solitaire", "FC": "FreeCell",
    # Wave 2
    "TT": "Tic-Tac-Toe", "FR": "Four in a Row", "MA": "Mancala", "RV": "Reversi",
    "DB": "Dots and Boxes", "SB": "Sea Battle", "CK": "Checkers", "CH": "Chain Burst",
    "HE": "Hearts", "SD": "Spades", "CE": "Crazy Eights", "DO": "Dominoes", "LU": "Ludo",
    "CC": "Chess",
    # Wave 3
    "WS": "Word Search", "HM": "Secret Word",
}
AI_REPORT_GAMES = {
    "tictactoe": "Tic-Tac-Toe", "fourinrow": "Four in a Row", "mancala": "Mancala", "reversi": "Reversi",
    "dotsboxes": "Dots and Boxes", "seabattle": "Sea Battle", "checkers": "Checkers",
    "chainburst": "Chain Burst", "hearts": "Hearts", "spades": "Spades", "crazyeights": "Crazy Eights",
    "dominoes": "Dominoes", "ludo": "Ludo", "chess": "Chess",
}
LAUNCH_GAMES = 14  # the v1 launch catalog, all playable (plan section 12)
GLYPH = {"done": "●", "review": "◐", "active": "◐"}


def normalise(status):
    word = status.strip().lower().split(" ")[0] if status.strip() else "todo"
    return word if word in {"done", "active", "review", "ready", "todo", "blocked"} else "todo"


def expand(card_id, status):
    """Return [(card, status)] for one index row."""
    lane = re.fullmatch(r"([A-Z]+)(\d+)[–-]\1?(\d+)", card_id)
    if not lane:
        return [(card_id, normalise(status))]
    prefix, first, last = lane.group(1), int(lane.group(2)), int(lane.group(3))
    cards = [f"{prefix}{n}" for n in range(first, last + 1)]
    named = dict(re.findall(rf"\b({prefix}\d+)\s+(\w+)", status))
    if not named:
        return [(card, normalise(status)) for card in cards]
    return [(card, normalise(named.get(card, "todo"))) for card in cards]


def read_index():
    """Return ({group: [(card, state, human)]}, [index row cells with the group name])."""
    groups, rows, current = {}, [], None
    in_index = False
    for line in TASKS.read_text(encoding="utf-8").splitlines():
        if line.startswith("| ID | Title |"):
            in_index = True
            continue
        if not in_index:
            continue
        if not line.startswith("|"):
            break
        cells = [cell.strip() for cell in line.strip("|").split("|")]
        heading = re.fullmatch(r"\*\*(.+)\*\*", cells[0])
        if heading:
            current = heading.group(1)
            groups[current] = []
            continue
        if cells[0].startswith("---") or current is None or len(cells) < 7:
            continue
        human = cells[2] == "Human"
        expanded = expand(cells[0], cells[6])
        groups[current].extend((card, state, human) for card, state in expanded)
        rows.append({"group": short_group(current), "cells": cells[:7], "states": [s for _, s in expanded]})
    return groups, rows


def short_group(name):
    return re.sub(r" \(.*\)", "", name)


def bar(cards):
    total = len(cards)
    done = sum(1 for _, state, _ in cards if state in DONE)
    moving = sum(1 for _, state, _ in cards if state in IN_PROGRESS)
    if total == 0:
        return "", 0, 0, 0
    full = round(WIDTH * done / total)
    part = min(WIDTH - full, round(WIDTH * (done + moving) / total) - full)
    text = "█" * full + "▒" * part + "░" * (WIDTH - full - part)
    return text, done, moving, total


def line(label, cards):
    text, done, moving, total = bar(cards)
    percent = round(100 * done / total) if total else 0
    extra = f", {moving} in progress" if moving else ""
    return f"{label:<33} {text} {percent:>3} %  ({done} of {total} done{extra})"


def game_cards(cards, prefix):
    return [c for c in cards if re.match(rf"{prefix}(\d|[A-Z]$)", c[0])]


def expansion_cards(groups):
    return [card for name, cards in groups.items() if name.lower().startswith("wave") for card in cards]


def playable_games(groups):
    expansion = expansion_cards(groups)
    ready = [game for prefix, game in GAMES.items()
             if (cards := game_cards(expansion, prefix)) and all(state in DONE for _, state, _ in cards)]
    return LAUNCH_GAMES + len(ready), LAUNCH_GAMES + len(GAMES)


def bars(groups):
    every = [card for cards in groups.values() for card in cards]
    out = [line("All tasks", every), ""]
    for name, cards in groups.items():
        out.append(line(short_group(name), cards))
    ready, target = playable_games(groups)
    games_bar = [("g", "done", False)] * ready + [("g", "todo", False)] * (target - ready)
    out += ["", line("Games playable", games_bar).replace("done", "ready")]
    return out


def plan_block(groups):
    """The short summary kept in DEVELOPMENT_PLAN.md; the details live on the progress page."""
    every = [card for cards in groups.values() for card in cards]
    _, done, moving, total = bar(every)
    ready, target = playable_games(groups)
    today = datetime.date.today().strftime("%d %b %Y")
    return "\n".join([
        START,
        "## Progress",
        "",
        f"{done} of {total} task cards done, {moving} in progress; {ready} of {target} games playable "
        f"({today}). Details, open cards and unmerged branches: [docs/PROGRESS.md](docs/PROGRESS.md). "
        "Rebuild with `python scripts/progress.py`.",
        END,
    ])


def game_strips(groups):
    expansion = expansion_cards(groups)
    out = []
    for prefix, game in GAMES.items():
        cards = game_cards(expansion, prefix)
        marks = "  ".join(f"{card} {GLYPH.get(state, '○')}" for card, state, _ in cards)
        out.append(f"{game:<17} {marks}")
    return out


def open_cards(rows):
    out = ["| Area | Card | Title | Build | Needs | Status |", "|---|---|---|---|---|---|"]
    for row in rows:
        if all(state in DONE for state in row["states"]):
            continue
        card, title, tier, build, _review, needs, status = row["cells"]
        if re.fullmatch(r"`?[a-z]+`?", title):  # wave lane table rows are not cards
            continue
        builder = "Human" if tier == "Human" else build or "see lane table"
        out.append(f"| {row['group']} | {card} | {title} | {builder} | {needs} | {status} |")
    return out


def ai_results():
    out = ["| Game | Result |", "|---|---|"]
    for key, game in AI_REPORT_GAMES.items():
        report = REPORTS / f"ai-{key}.md"
        result = "no report"
        if report.exists():
            found = re.search(r"^Result:\s*(.+)$", report.read_text(encoding="utf-8"), re.M)
            result = found.group(1).strip() if found else "no result line"
        out.append(f"| {game} | {result.replace('|', '/')} |")
    return out


def git(*args):
    try:
        return subprocess.run(["git", "-C", str(ROOT), *args], capture_output=True, text=True,
                              encoding="utf-8", check=True).stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return ""


def unmerged_branches():
    """Task and lane branches with commits that main does not have, local and on origin."""
    refs = git("for-each-ref", "--format=%(refname)", "refs/heads/task", "refs/heads/lane",
               "refs/remotes/origin/task", "refs/remotes/origin/lane").splitlines()
    branches = {}
    for ref in refs:
        name = re.sub(r"^refs/(heads|remotes/origin)/", "", ref)
        where = "GitHub" if "/remotes/" in ref else "this PC"
        entry = branches.setdefault(name, {"where": set(), "ref": ref})
        entry["where"].add(where)
        if where == "GitHub":
            entry["ref"] = ref
    out = ["| Branch | Commits not on main | Last commit | Where |", "|---|---:|---|---|"]
    for name in sorted(branches):
        entry = branches[name]
        ahead = git("rev-list", "--count", f"main..{entry['ref']}")
        if not ahead or ahead == "0":
            continue
        last = git("log", "-1", "--format=%ad %s", "--date=format:%d %b %H:%M", entry["ref"])
        where = " and ".join(sorted(entry["where"]))
        out.append(f"| `{name}` | {ahead} | {last.replace('|', '/')} | {where} |")
    return out if len(out) > 2 else ["None: every task and lane branch is merged into main."]


def fix_cards():
    """Return [(card, title, builder, state)] for the review fix cards (R1A to R9)."""
    fixes = []
    for text in TASKS.read_text(encoding="utf-8").splitlines():
        cells = [cell.strip() for cell in text.strip("|").split("|")]
        if text.startswith("| ") and len(cells) >= 7 and re.fullmatch(r"RF?\d[AB]?", cells[0]):
            fixes.append((cells[0], cells[1].replace("Review fixes: ", ""), cells[3], normalise(cells[6])))
    return fixes


def fix_line(card, title, builder, state):
    steps = {"done": 3, "review": 2, "active": 1}.get(state, 0)
    stage = {"done": "merged", "review": "built: test and review", "active": "building"}.get(state, "waiting")
    filled = "█" * (4 * steps) if state == "done" else "▒" * (4 * steps)
    return f"{card:<4} {filled:░<12}  {stage:<23} {title} ({builder})"


def page(groups, rows):
    every = [card for cards in groups.values() for card in cards]
    counts = {"Done": 0, "In progress or review": 0, "Not started": 0}
    for _, state, _ in every:
        key = "Done" if state in DONE else "In progress or review" if state in IN_PROGRESS else "Not started"
        counts[key] += 1
    ready, target = playable_games(groups)
    human_open = [card for card, state, human in every if human and state not in DONE]
    fixes = fix_cards()
    merged = sum(1 for fix in fixes if fix[3] in DONE)
    today = datetime.date.today().strftime("%d %b %Y")
    return "\n".join([
        "# Witgrid progress",
        "",
        f"Updated {today}. This is the one progress page. It is built from the status column in "
        "`docs/TASKS.md`, the `Result:` line of each `docs/reports/ai-*.md`, and the git branches. "
        "Rebuild it with `python scripts/progress.py`; do not edit it by hand.",
        "",
        f"**{counts['Done']} of {len(every)} task cards are done, {counts['In progress or review']} are in "
        f"progress or review, and {ready} of {target} games are playable.**",
        "",
        "```mermaid",
        "pie showData",
        f"    title Task cards ({len(every)})",
        *[f'    "{name}" : {count}' for name, count in counts.items() if count],
        "```",
        "",
        "## By area",
        "",
        "█ done   ▒ in progress (active or in review)   ░ not started (ready, todo or blocked)",
        "",
        "```text",
        *bars(groups),
        "```",
        "",
        "A game is playable when its engine, board, bank (solo games) and registration cards are done.",
        "",
        "## By game",
        "",
        "● done   ◐ active or in review   ○ not started. Card order: engine (1 to 4), board (A), "
        "bank (B), intro and config (C).",
        "",
        "```text",
        *game_strips(groups),
        "```",
        "",
        "## Open cards",
        "",
        "Every index row in `docs/TASKS.md` that is not done.",
        "",
        *open_cards(rows),
        "",
        f"Open human tasks: {', '.join(human_open) if human_open else 'none'}.",
        "",
        "## Branches not merged into main",
        "",
        "Task and lane branches on this PC or on GitHub (as last fetched) with commits that `main` "
        "does not have. Fetch first for the latest view.",
        "",
        *unmerged_branches(),
        "",
        "## Computer opponents: strength runs",
        "",
        "From `docs/reports/ai-<game>.md`. Limit: each strength wins more than 60 of 100 games "
        "against the one below, and the slowest move is under 1 s.",
        "",
        *ai_results(),
        "",
        f"## Review fixes: {merged} of {len(fixes)} merged",
        "",
        "These cards fix the problems that the lane reviews found on 30 Nov 2026.",
        "",
        "```text",
        *[fix_line(*fix) for fix in fixes],
        "```",
        "",
    ])


def main():
    groups, rows = read_index()
    plan = PLAN.read_text(encoding="utf-8")
    block = plan_block(groups)
    if START in plan:
        plan = re.sub(re.escape(START) + ".*?" + re.escape(END), lambda _: block, plan, flags=re.S)
    else:
        anchor = "Labels used in this plan:"
        if anchor not in plan:
            sys.exit("Cannot find where to put the progress section.")
        plan = plan.replace(anchor, block + "\n\n" + anchor, 1)
    PLAN.write_text(plan, encoding="utf-8", newline="")
    PAGE.write_text(page(groups, rows), encoding="utf-8", newline="\n")
    sys.stdout.reconfigure(encoding="utf-8")  # the Windows console default cannot print the bar blocks
    print("\n".join(bars(groups)))


if __name__ == "__main__":
    main()
