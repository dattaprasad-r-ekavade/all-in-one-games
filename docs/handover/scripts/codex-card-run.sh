#!/usr/bin/env bash
# One Codex build of a task card on its own branch, with a JDK. usage: card-run.sh ID "test filter"
set -u
ID=$1; FILTER=$2
WTROOT=/c/Backup-Admin/Downloads/Downloads/non-work/witgrid-wt; WT=$WTROOT/$ID; LOG=$WTROOT/_logs
REPO=/c/Backup-Admin/Downloads/Downloads/non-work/all-in-one
CODEX=/c/Users/Admin/.cursor/extensions/openai.chatgpt-26.1120.50957-win32-x64/bin/windows-x86_64/codex.exe
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"
export ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
export PATH="$JAVA_HOME/bin:$PATH"
export GRADLE_USER_HOME="C:/Users/Admin/.gradle"
cat > "$LOG/$ID.prompt.md" <<P
You are a build agent on the Witgrid project. Do task $ID from docs/TASKS.md (section "UX pass - owner feedback (1 Dec 2026)"), and only that task. Your brief is at the end of this prompt.
Read AGENTS.md first and obey it, then the whole UX pass section (owner feedback, owner decisions, rules for every UX card) and your card.
Change only the files your brief says you own.

This PC has JDK 17 and the Android SDK. Gradle 9.9.1 and every dependency are in GRADLE_USER_HOME (already set in your environment). You may run ONLY these commands, one at a time, from the worktree root:
  ./gradlew --offline --no-daemon "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "$FILTER"
  ./gradlew --offline --no-daemon "-Pkotlin.compiler.execution.strategy=in-process" :app:compileDebugKotlin
Never download anything. If Gradle cannot start in your sandbox, do not retry more than twice; finish the code by careful reading and say so.
The lead runs the full app tests and lint after you.
Do NOT run git add or git commit (the sandbox cannot write git's lock file); the lead commits.
Your final message must start with one line 'COMMIT: <short summary, imperative, under 70 characters>', then the handoff note from AGENTS.md section 7.

$(cat "$LOG/$ID.extra.md")
P
echo "$(date '+%H:%M') start $ID" >> "$LOG/ux.progress"
"$CODEX" exec -m gpt-6-luna -c "model_reasoning_effort=high" -s workspace-write \
  -C "$(cygpath -w "$WT")" --add-dir "C:/Users/Admin/.gradle" \
  -o "$(cygpath -w "$LOG/$ID.md")" - < "$LOG/$ID.prompt.md" > "$LOG/$ID.log" 2>&1
git -C "$WT" reset -q
rm -rf "$WT"/*.GRADLE "$WT"/SERS* 2>/dev/null
git -C "$WT" add -A -- app engine docs
if [ -n "$(git -C "$WT" diff --cached --name-only)" ]; then
  summary=$(grep -m1 -E '^COMMIT: ' "$LOG/$ID.md" | sed 's/^COMMIT: //; s/[[:space:]]*$//'); [ -z "$summary" ] && summary="build card"
  git -C "$WT" commit -q -F - <<M
$ID: $summary

Built on PC 1 with Codex gpt-6-luna.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
M
  echo "$(date '+%H:%M') done $ID: $(git -C "$WT" log -1 --format=%s)" >> "$LOG/ux.progress"
else
  echo "$(date '+%H:%M') $ID made no changes" >> "$LOG/ux.progress"
fi
