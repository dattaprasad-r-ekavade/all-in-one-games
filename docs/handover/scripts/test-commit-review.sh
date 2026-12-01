# usage: test-commit-review.sh <task> <log> <waitlog or -> <reviewer or -> "<commit summary>" <gradle args...>
W=/d/cash-grabs/witgrid-wt; T="$1"; L="$2"; AFTER="$3"; REV="$4"; MSG="$5"; shift 5
cd $W
[ "$AFTER" != "-" ] && until grep -q "^exit" _logs/$AFTER.txt 2>/dev/null; do sleep 5; done
bash run-test.sh $T $L "$@"
grep -q "^exit 0" $W/_logs/$L.txt || { echo "TEST FAILED"; exit 1; }
cd $W/$T && git add -A && git commit -qm "$T: $MSG

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>" && git log --oneline -1
[ "$REV" = "-" ] && exit 0
cd "/d/cash-grabs/all-in-one games"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/review-task.ps1 -Task $T -Reviewer $REV -Extra "The package tests pass (the lead ran them). Read-only git commands are fine; never request a sandbox bypass. Strength measurements are card R9, not this card." < /dev/null > $W/_logs/$T-review-run.txt 2>&1
echo "review exit $?"; tail -40 $W/_logs/$T.review.md
