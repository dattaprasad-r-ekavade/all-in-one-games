// Write docs/STATUS.md from cards.csv and lanes.csv (made by status-data.mjs).
// usage: node scripts/status-md.mjs <data dir> <out file>
import fs from "node:fs";
import path from "node:path";

const [DIR, OUT] = process.argv.slice(2);
const read = (f) => {
  const [head, ...rows] = fs.readFileSync(path.join(DIR, f), "utf8").trim().split("\n");
  const cols = head.split(",");
  return rows.map((r) => { const cells = r.match(/("([^"]|"")*"|[^,]*)(,|$)/g).map((c) => c.replace(/,$/, "").replace(/^"|"$/g, "").replace(/""/g, '"'));
    return Object.fromEntries(cols.map((c, i) => [c, cells[i]])); });
};
const cards = read("cards.csv");
const lanes = read("lanes.csv");
const STAGES = ["Done", "Built, in review", "In progress", "Not started"];
const count = (rows, s) => rows.filter((r) => r.stage === s).length;
const W = 24;
const bar = (rows) => {
  const t = rows.length, d = count(rows, "Done"), r = count(rows, "Built, in review") + count(rows, "In progress");
  const full = Math.round(W * d / t), part = Math.min(W - full, Math.round(W * (d + r) / t) - full);
  return "█".repeat(full) + "▒".repeat(part) + "░".repeat(W - full - part);
};
const line = (label, rows) => {
  const d = count(rows, "Done"), r = count(rows, "Built, in review") + count(rows, "In progress");
  return `${label.padEnd(30)} ${bar(rows)}  ${String(d).padStart(3)} done  ${String(r).padStart(3)} built/active  of ${rows.length}`;
};
const areas = [...new Set(cards.map((c) => c.area))];
const games = [...new Set(cards.filter((c) => c.game).map((c) => c.game))];
const glyph = { "Done": "●", "Built, in review": "◐", "In progress": "◐", "Not started": "○" };
const total = cards.length, done = count(cards, "Done"), review = count(cards, "Built, in review") + count(cards, "In progress");
const fixedLanes = lanes.filter((l) => l.fix_status.startsWith("Fixed") || l.fix_status === "No fixes needed").length;
const findings = lanes.reduce((s, l) => s + Number(l.review_findings), 0);
const today = new Date().toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });

const md = `# Witgrid build status

Generated ${today} from \`docs/TASKS.md\` and the lane logs in \`../witgrid-wt/_logs/\`. Regenerate it rather than editing by hand.

**${done} of ${total} task cards are done and ${review} more are built and waiting for review and tests.** The built cards sit on unmerged \`lane/<ID>\` branches. They were written on a PC with no JDK, so none of them has been compiled yet. ${fixedLanes} of ${lanes.length} lanes have had their static-review fixes applied (${findings} findings in total).

## All cards

\`\`\`mermaid
pie showData
    title Task cards by stage (${total})
${STAGES.map((s) => `    "${s}" : ${count(cards, s)}`).filter((l) => !l.endsWith(": 0")).join("\n")}
\`\`\`

## By area

█ done   ▒ built, in review or in progress   ░ not started

\`\`\`text
${line("All tasks", cards)}

${areas.map((a) => line(a, cards.filter((c) => c.area === a))).join("\n")}
\`\`\`

## By game

● done   ◐ built, in review   ○ not started. One mark per card, in card order (engine cards, board, bank, intro and config).

\`\`\`text
${games.map((g) => `${g.padEnd(18)} ${cards.filter((c) => c.game === g).map((c) => glyph[c.stage]).join(" ")}`).join("\n")}
\`\`\`

## Review and fixes by lane

Each lane is one branch with its spec tests merged. Findings are the items a static reviewer sent to the fix pass.

\`\`\`mermaid
xychart-beta
    title "Review findings per lane"
    x-axis [${lanes.map((l) => `"${l.lane}"`).join(", ")}]
    y-axis "Findings" 0 --> ${Math.max(...lanes.map((l) => Number(l.review_findings))) + 1}
    bar [${lanes.map((l) => l.review_findings).join(", ")}]
\`\`\`

| Lane | Game | Wave | Family | Branch | Findings | Fix |
|---|---|---|---|---|---:|---|
${lanes.map((l) => `| ${l.lane} | ${l.game} | ${l.wave} | ${l.family} | \`${l.branch}\` | ${l.review_findings} | ${l.fix_status} |`).join("\n")}

## Not built in this run

- Bank cards (xB) and intro, Continue and config cards (xC): they need \`bankgen\` and a full \`./gradlew check\`.
- Word Search and Secret Word: waiting on H8 (word list and licence).
- MIF and CSF: active on the other PC.
- Human cards: ${cards.filter((c) => c.owner === "Human" && c.stage !== "Done").map((c) => c.card).join(", ")}.
`;
fs.writeFileSync(OUT, md);
console.log(`wrote ${OUT}: ${done} done, ${review} built, ${fixedLanes}/${lanes.length} lanes fixed`);
