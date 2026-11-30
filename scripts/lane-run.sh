#!/usr/bin/env bash
# Run one Witgrid lane's cards in order with Codex gpt-6-luna, in one worktree on branch lane/<LANE>.
# usage: scripts/lane-run.sh LANE [--after-aif] CARD:TIER [CARD:TIER ...]
# No JDK on this PC: agents write and commit code without running Gradle; the owner tests later.
set -u
REPO=$(git rev-parse --show-toplevel)
WTROOT=$(dirname "$REPO")/witgrid-wt
LOG=$WTROOT/_logs
# Set CODEX_BIN when codex is not on PATH (for example the copy bundled with the editor extension).
CODEX=${CODEX_BIN:-codex}

LANE=$1; shift
WAIT_AIF=0
if [ "${1:-}" = "--after-aif" ]; then WAIT_AIF=1; shift; fi
WT=$WTROOT/$LANE
mkdir -p "$LOG"
rm -f "$LOG/$LANE.done" "$LOG/$LANE.failed"

declare -A GAME=(
  [NB]=nutsbolts [MI]=minesweeper [MP]=mazepaint [NM]=numbermerge [SL]=sliding [ME]=memory
  [BE]=blockescape [YA]=yatzy [SH]=shikaku [SP]=spider [FC]=freecell
  [TT]=tictactoe [FR]=fourinrow [MA]=mancala [RV]=reversi [DB]=dotsboxes [SB]=seabattle
  [CK]=checkers [CH]=chainburst [HE]=hearts [SD]=spades [CE]=crazyeights [DO]=dominoes
  [LU]=ludo [CC]=chess [WS]=wordsearch [HM]=hangman
)

if [ ! -d "$WT" ]; then
  git -C "$REPO" worktree add "$WT" -b "lane/$LANE" main >/dev/null 2>&1 || { echo "worktree add failed" > "$LOG/$LANE.failed"; exit 1; }
fi

# The Codex Windows sandbox cannot write git's index.lock, so the driver commits each card.
commit_card() {
  local id=$1 summary
  summary=$(grep -m1 -E '^COMMIT: ' "$LOG/$id.md" 2>/dev/null | sed 's/^COMMIT: //; s/[[:space:]]*$//')
  [ -z "$summary" ] && summary="build card with Luna (no JDK; untested)"
  git -C "$WT" add -A -- engine app bankgen docs >/dev/null 2>&1
  [ -z "$(git -C "$WT" diff --cached --name-only)" ] && return 1
  git -C "$WT" commit -q -F - <<MSG
$id: $summary

Built with Codex gpt-6-luna on a PC without a JDK; not compiled or tested yet.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
MSG
}

merged_aif=0
for spec in "$@"; do
  ID=${spec%%:*}; TIER=${spec##*:}
  # Resume: skip a card that already has its commit on this branch.
  if git -C "$WT" log --format=%s main..HEAD | grep -q "^$ID:"; then continue; fi
  # A previous run of this card wrote files but could not commit (sandbox): commit them now instead of redoing the card.
  if [ -f "$LOG/$ID.md" ] && [ -n "$(git -C "$WT" status --porcelain)" ]; then
    commit_card "$ID" && continue
  fi

  kind=${ID:2:1}
  if [ $WAIT_AIF = 1 ] && [ $merged_aif = 0 ] && [[ "$kind" =~ [2-4A] ]]; then
    until [ -f "$LOG/AIF.done" ]; do
      [ -f "$LOG/AIF.failed" ] && { echo "AIF failed; $ID not started" > "$LOG/$LANE.failed"; exit 1; }
      sleep 60
    done
    git -C "$WT" merge --no-edit lane/AIF >/dev/null 2>&1 || { echo "merge lane/AIF failed" > "$LOG/$LANE.failed"; exit 1; }
    merged_aif=1
  fi

  case $TIER in L) EFFORT=medium;; M) EFFORT=high;; H) EFFORT=xhigh;; esac
  PFX=${ID:0:2}; GID=${GAME[$PFX]:-}

  if [ -n "$GID" ]; then
    if [[ "$kind" =~ [1-4] ]]; then
      TABLE="the 'Engine cards' table row '| x$kind |' (use the column for this lane's Family) and the 'Done when (each engine card)' line"
    else
      TABLE="the 'App cards' paragraph 'x$kind'"
    fi
    LOCATION="CARD LOCATION: $ID has no section of its own. In docs/TASKS.md, section 'Waves 1 to 3', read:
- the wave lane table row that starts '| $PFX |' (engine id '$GID', Family, actions, generator or AI, x2 tier);
- $TABLE;
- the 'Lead review notes (30 Nov 2026)' section, for any item that names $ID or this lane.
Then read this game's part of DEVELOPMENT_PLAN.md section 17.3 or 17.4 (the lane table 'Plan' column says which).
Package: engine/.../$GID/ and app/.../games/$GID/. Earlier cards of this lane are already committed on this branch; build on them.
Card games use the kit in engine/.../cards/ and app/.../games/cards/; games against the computer use engine/.../core/MatchEngine.kt and engine/.../ai/. Do not edit those shared folders.
For an app board card (xA), follow an existing game of the same Family in app/.../games/ for structure (Family B: coloursort or klondike; Family C: app/.../games/MatchGameModule.kt and the F2 fake match in app tests)."
  else
    LOCATION="CARD LOCATION: $ID has its own section in docs/TASKS.md."
  fi

  PROMPT_FILE="$LOG/$ID.prompt.md"
  cat > "$PROMPT_FILE" <<EOF
You are a build agent on the Witgrid project.
Do task $ID from docs/TASKS.md, and only that task.
Read AGENTS.md first and obey it. Then read the plan sections that the task card names.
Change only the files in the card's Owns line.

$LOCATION

THIS MACHINE HAS NO JDK. Do NOT run Gradle, gradlew, java, kotlinc or any build or test command; they cannot work here.
The owner compiles and tests every branch later on another PC. So the code must compile the first time:
- Read the real source of every existing class and function you call, and match the exact names, parameters, types and imports.
- Use explicit imports (no wildcards). Check generics, nullability, when-exhaustiveness and visibility by reading the code.
- Write the unit tests the card asks for, with fixtures you check by hand. Keep test run time small.
- Re-read every file you wrote once before committing, looking for compile errors.
Do NOT run git add or git commit: the sandbox cannot write git's lock file. The lead commits your files when you finish.
Finish all files before you end your turn; this is a one-shot run. Do not leave scratch files in the worktree.
Your final message must start with one line 'COMMIT: <short summary, imperative, under 70 characters>' (the lead uses it as the commit message after '$ID: '),
then the handoff note from AGENTS.md section 7. Write each Done-when command as '<command> -> not run (no JDK; owner tests later)'.
EOF

  echo "$(date '+%H:%M') start $ID ($TIER, $EFFORT)" >> "$LOG/$LANE.progress"
  "$CODEX" exec -m gpt-6-luna -c "model_reasoning_effort=$EFFORT" -s workspace-write \
    -C "$(cygpath -w "$WT")" --add-dir "$(cygpath -w "$REPO/.git")" \
    -o "$(cygpath -w "$LOG/$ID.md")" - < "$PROMPT_FILE" > "$LOG/$ID.log" 2>&1
  commit_card "$ID"

  if git -C "$WT" log --format=%s main..HEAD | grep -q "^$ID:"; then
    echo "$(date '+%H:%M') done $ID" >> "$LOG/$LANE.progress"
  else
    echo "$(date '+%H:%M') FAILED $ID (no commit)" >> "$LOG/$LANE.progress"
    echo "$ID made no commit; see $LOG/$ID.log" > "$LOG/$LANE.failed"
    exit 1
  fi
done
touch "$LOG/$LANE.done"
echo "LANE $LANE complete: $(git -C "$WT" log --format=%s main..HEAD | tr '\n' ';')"
