// Build cards.csv and lanes.csv for the status dashboard from docs/TASKS.md and ../witgrid-wt/_logs.
// usage: node scripts/status-data.mjs <repo root> <out dir>
import fs from "node:fs";
import path from "node:path";
import { execFileSync } from "node:child_process";

const [ROOT, OUT] = process.argv.slice(2);
const LOGS = path.join(ROOT, "..", "witgrid-wt", "_logs");
const tasks = fs.readFileSync(path.join(ROOT, "docs", "TASKS.md"), "utf8");

const normalise = (s) => {
  const w = s.trim() ? s.trim().toLowerCase().split(" ")[0] : "todo";
  return ["done", "active", "review", "ready", "todo", "blocked"].includes(w) ? w : "todo";
};
function expand(id, status) {
  const lane = id.match(/^([A-Z]+)(\d+)[–-](?:\1)?(\d+)$/);
  if (!lane) return [[id, normalise(status)]];
  const [, p, a, b] = lane; const cards = [];
  for (let n = +a; n <= +b; n++) cards.push(p + n);
  const named = {};
  for (const m of status.matchAll(new RegExp(`\\b(${p}\\d+)\\s+(\\w+)`, "g"))) named[m[1]] = m[2];
  if (!Object.keys(named).length) return cards.map((c) => [c, normalise(status)]);
  return cards.map((c) => [c, normalise(named[c] ?? "todo")]);
}
const GAMES = { NB: "Nuts & Bolts", MI: "Minesweeper", MP: "Maze Paint", NM: "Number Merge", SL: "Sliding Puzzle",
  ME: "Memory Pairs", BE: "Block Escape", YA: "Yatzy", SH: "Shikaku", SP: "Spider Solitaire", FC: "FreeCell",
  TT: "Tic-Tac-Toe", FR: "Four in a Row", MA: "Mancala", RV: "Reversi", DB: "Dots and Boxes", SB: "Sea Battle",
  CK: "Checkers", CH: "Chain Burst", HE: "Hearts", SD: "Spades", CE: "Crazy Eights", DO: "Dominoes", LU: "Ludo",
  CC: "Chess", WS: "Word Search", HM: "Secret Word" };
const FAMILY = { SH: "A", TT: "C", FR: "C", MA: "C", RV: "C", DB: "C", SB: "C", CK: "C", CH: "C", HE: "C", SD: "C", CE: "C", DO: "C", LU: "C", CC: "C" };
const stage = { done: "Done", review: "Built, in review", active: "In progress", ready: "Not started", todo: "Not started", blocked: "Not started" };

const cards = []; let area = null; let inIndex = false;
for (const raw of tasks.split("\n")) {
  const line = raw.replace(/\r$/, "");
  if (line.startsWith("| ID | Title |")) { inIndex = true; continue; }
  if (!inIndex) continue;
  if (!line.startsWith("|")) break;
  const cells = line.replace(/^\||\|$/g, "").split("|").map((c) => c.trim());
  const h = cells[0].match(/^\*\*(.+)\*\*$/);
  if (h) { area = h[1].replace(/ \(.*\)/, "").replace(" — ", ": "); continue; }
  if (cells[0].startsWith("---") || !area || cells.length < 7) continue;
  for (const [card, status] of expand(cells[0], cells[6])) {
    const pfx = card.slice(0, 2);
    const game = /^[A-Z]{2}(\d|[A-Z])$/.test(card) && GAMES[pfx] ? GAMES[pfx] : "";
    cards.push({ card, area, game, owner: cells[2] === "Human" ? "Human" : "Agent", status, stage: stage[status] });
  }
}

const git = (...args) => { try { return execFileSync("git", args, { encoding: "utf8" }).trim(); } catch { return ""; } };
const laneIds = ["AIF", ...Object.keys(GAMES).filter((k) => !["WS", "HM"].includes(k))];
const lanes = laneIds.map((id) => {
  const wt = path.join(ROOT, "..", "witgrid-wt", id);
  const branch = `lane/${id}`;
  const commits = Number(git("-C", ROOT, "rev-list", "--count", `main..${branch}`, "--no-merges")) || 0;
  const fixFile = path.join(LOGS, `${id}.fix.md`);
  const findings = fs.existsSync(fixFile) ? (fs.readFileSync(fixFile, "utf8").match(/^\d+\. /gm) || []).length : 0;
  const progress = fs.existsSync(path.join(LOGS, `${id}.progress`)) ? fs.readFileSync(path.join(LOGS, `${id}.progress`), "utf8") : "";
  const lastFix = progress.split("\n").filter((l) => l.includes(`${id}F`)).pop() || "";
  const head = git("-C", wt, "log", "-1", "--format=%s");
  let fix;
  if (!findings) fix = "No fixes needed";
  else if (head.startsWith(`${id}F:`) && /unverified|cut short/.test(head)) fix = "Fixed, run cut short";
  else if (/done/.test(lastFix) && head.startsWith(`${id}F:`) || /done/.test(lastFix) && head.startsWith("Merge branch 'lane/AIF'")) fix = "Fixed";
  else if (/start/.test(lastFix) || head.startsWith("Revert")) fix = "Fixing";
  else fix = "Fixed";
  return { lane: id, game: id === "AIF" ? "AI kit (shared)" : GAMES[id], wave: id === "AIF" ? "Foundations" : (["TT","FR","MA","RV","DB","SB","CK","CH","HE","SD","CE","DO","LU","CC"].includes(id) ? "Wave 2" : "Wave 1"),
    family: id === "AIF" ? "-" : (FAMILY[id] || "B"), branch, commits, review_findings: findings, fix_status: fix };
});

const csv = (rows) => { const cols = Object.keys(rows[0]);
  const q = (v) => { const s = String(v); return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s; };
  return [cols.join(","), ...rows.map((r) => cols.map((c) => q(r[c])).join(","))].join("\n") + "\n"; };
fs.mkdirSync(OUT, { recursive: true });
fs.writeFileSync(path.join(OUT, "cards.csv"), csv(cards));
fs.writeFileSync(path.join(OUT, "lanes.csv"), csv(lanes));
console.log(`cards: ${cards.length}, lanes: ${lanes.length}`);
console.log(lanes.map((l) => `${l.lane} ${l.commits}c ${l.review_findings}f ${l.fix_status}`).join("\n"));
