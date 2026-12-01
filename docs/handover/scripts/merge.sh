# usage: merge.sh <task>   merges task/<task> into main and marks it done
cd "/d/cash-grabs/all-in-one games" || exit 1
T="$1"; [ -z "$(git status --short)" ] || { echo "main not clean"; git status --short; exit 1; }
git merge --no-ff -q task/$T -m "Merge branch 'task/$T'

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>" || { echo CONFLICT; exit 1; }
sed -i -E "s/^(\| $T \|.*\| )(active|ready|review) \|/\1done |/" docs/TASKS.md
python scripts/progress.py > /dev/null
git commit -qam "Tasks: $T done.

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>"; git log --oneline -2
