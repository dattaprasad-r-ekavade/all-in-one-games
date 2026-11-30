#!/usr/bin/env bash
# Apply a reviewer's findings to one lane with Codex gpt-6-luna, then commit as "<LANE>F: ...".
# usage: scripts/lane-fix.sh LANE [EFFORT]   (findings in _logs/<LANE>.fix.md; the lane worktree must exist)
set -u
REPO=$(git rev-parse --show-toplevel)
WTROOT=$(dirname "$REPO")/witgrid-wt
LOG=$WTROOT/_logs
# Set CODEX_BIN when codex is not on PATH (for example the copy bundled with the editor extension).
CODEX=${CODEX_BIN:-codex}
LANE=$1; EFFORT=${2:-high}; WT=$WTROOT/$LANE; ID=${LANE}F
[ -f "$LOG/$LANE.fix.md" ] || { echo "no findings file"; exit 1; }

cat > "$LOG/$ID.prompt.md" <<EOF
You are a fix agent on the Witgrid project. Read AGENTS.md and obey it.
A static reviewer read this branch (built without a compiler) and listed problems. Apply every required fix in the list below,
and the suggestions marked 'should fix'. Keep each fix inside this lane's own packages (engine/.../<game>/, app/.../games/<game>/,
and their tests, including the spec/ tests). Do not edit shared code (core, cards, ai) or other games.
If a finding is wrong when you check it against the code, do not apply it; explain why in the handoff.

THIS MACHINE HAS NO JDK. Do NOT run Gradle or any build. Read the real source of everything you call and match exact names and types.
Explicit imports, no wildcards. Re-read every file you changed once for compile errors.
Do NOT run git add or git commit (the sandbox cannot write git's lock file); the lead commits.
Your final message must start with one line 'COMMIT: <short summary under 70 characters>', then a short list: each finding number -> fixed / not applied (why).

FINDINGS:
$(cat "$LOG/$LANE.fix.md")
EOF

echo "$(date '+%H:%M') start $ID" >> "$LOG/$LANE.progress"
"$CODEX" exec -m gpt-6-luna -c "model_reasoning_effort=$EFFORT" -s workspace-write \
  -C "$(cygpath -w "$WT")" --add-dir "$(cygpath -w "$REPO/.git")" \
  -o "$(cygpath -w "$LOG/$ID.md")" - < "$LOG/$ID.prompt.md" > "$LOG/$ID.log" 2>&1

git -C "$WT" reset -q   # undo any half-staged index from a sandbox commit attempt
git -C "$WT" add -A -- engine app bankgen docs
if [ -z "$(git -C "$WT" diff --cached --name-only)" ]; then
  echo "$(date '+%H:%M') $ID made no changes" >> "$LOG/$LANE.progress"; exit 1
fi
summary=$(grep -m1 -E '^COMMIT: ' "$LOG/$ID.md" 2>/dev/null | sed 's/^COMMIT: //; s/[[:space:]]*$//')
[ -z "$summary" ] && summary="apply static review fixes"
git -C "$WT" commit -q -F - <<MSG
$ID: $summary

Fixes from a static review (no JDK here; not compiled or tested yet). Built with Codex gpt-6-luna.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
MSG
echo "$(date '+%H:%M') done $ID" >> "$LOG/$LANE.progress"
echo "FIX $LANE committed: $(git -C "$WT" log -1 --format=%s)"
