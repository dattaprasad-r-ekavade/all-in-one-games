cd "/d/cash-grabs/witgrid-wt/$1"; shift; L="$1"; shift
./gradlew "$@" --no-daemon --continue > "../_logs/$L.txt" 2>&1; echo "exit $?" >> "../_logs/$L.txt"
grep -E "FAILED|^e: |tests completed|exit |solver wins|BUILD" "../_logs/$L.txt" | head -40
