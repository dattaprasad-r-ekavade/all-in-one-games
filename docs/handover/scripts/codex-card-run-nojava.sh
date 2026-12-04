#!/usr/bin/env bash
# One Codex build of a task card on its own branch, CODE ONLY: no JDK, no Gradle (PC 1 by owner choice).
# usage: codex-card-run-nojava.sh ID [WORKTREE]   (brief in ../witgrid-wt/_logs/ID.extra.md; worktree ../witgrid-wt/WORKTREE, default ID, must exist)
set -u
ID=$1
WTROOT=/c/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt; WT=$WTROOT/${2:-$ID}; LOG=$WTROOT/_logs
CODEX=/c/Users/Admin/.cursor/extensions/openai.chatgpt-26.1120.50957-win32-x64/bin/windows-x86_64/codex.exe
unset JAVA_HOME
cat > "$LOG/$ID.prompt.md" <<P
You are a build agent on the Witgrid project. Do task $ID, and only that task. Your brief is at the end of this prompt and is the full spec.
Read AGENTS.md first and obey it. Change only the files your brief says you own.

CODE ONLY. This PC must not run Java: never run gradlew, gradle, java, kotlinc, adb or any build tool, and never download anything.
Write code that compiles by careful reading: check every import, every API you call (read its source in this repo, or check the library version in gradle/libs.versions.toml), every named argument and every resource id you use.
Add or update unit tests for the plain-Kotlin parts. The lead compiles and runs the tests later.
Do NOT run git add or git commit (the sandbox cannot write git's lock file); the lead commits.
Your final message must start with one line 'COMMIT: <short summary, imperative, under 70 characters>', then the handoff note from AGENTS.md section 7.

$(cat "$LOG/$ID.extra.md")
P
echo "$(date '+%H:%M') start $ID (code only)" >> "$LOG/ux.progress"
"$CODEX" exec -m gpt-6-luna -c "model_reasoning_effort=high" -s workspace-write \
  -C "$(cygpath -w "$WT")" \
  -o "$(cygpath -w "$LOG/$ID.md")" - < "$LOG/$ID.prompt.md" > "$LOG/$ID.log" 2>&1
git -C "$WT" reset -q
git -C "$WT" add -A -- app engine docs
if [ -n "$(git -C "$WT" diff --cached --name-only)" ]; then
  summary=$(grep -m1 -E '^COMMIT: ' "$LOG/$ID.md" | sed 's/^COMMIT: //; s/[[:space:]]*$//'); [ -z "$summary" ] && summary="build card"
  git -C "$WT" commit -q -F - <<M
$ID: $summary

Built on PC 1 with Codex gpt-6-luna, code only (not compiled).

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
M
  echo "$(date '+%H:%M') done $ID: $(git -C "$WT" log -1 --format=%s)" >> "$LOG/ux.progress"
else
  echo "$(date '+%H:%M') $ID made no changes" >> "$LOG/ux.progress"
fi
