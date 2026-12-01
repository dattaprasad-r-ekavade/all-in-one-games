# usage: run-card.sh <agent> <task> <tier> <section>
cd "/d/cash-grabs/all-in-one games"; A="$1"; T="$2"; TIER="${3:-H}"; L="../witgrid-wt/_logs"
X="THIS OVERRIDES THE TEST AND COMMIT RULES ABOVE: file edits only. Do not run Gradle, kotlinc, java or any other build or test tool, and do not run git commands that write. Never request a sandbox bypass and never change sandbox, hook or permission settings. If a command is denied, note it in the handoff and continue with file edits. Work only inside your worktree. Read the section '$4' in docs/TASKS.md (and the parts that it names) and do $T only. Read the real signatures before you use them, so that the code compiles. Do not invent measurements. The lead compiles, measures and commits."
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/agent-task.ps1 -Task "$T" -Agent "$A" -Tier "$TIER" -Extra "$X" < /dev/null > "$L/$T-run.txt" 2>&1
echo "exit $?" >> "$L/$T-run.txt"; tail -3 "$L/$T-run.txt"
