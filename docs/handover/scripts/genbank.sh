# usage: genbank.sh <worktree> <game>:<seedbase> ...   (writes _logs/gen-<game>.txt)
cd /d/cash-grabs/witgrid-wt/$1; shift
./gradlew :bankgen:installDist --no-daemon -q || { echo "installDist failed"; exit 1; }
BIN=$(ls -d bankgen/build/install/*/lib)
for gs in "$@"; do g=${gs%%:*}; s=${gs##*:}; L=../_logs/gen-$g.txt; : > $L; n=1
  for p in easy medium hard expert daily; do
    seed=$((s+n)); n=$((n+1)); t0=$SECONDS
    if [ $p = daily ]; then a="--daily"; else a="--pack $p --count 150"; fi
    java -cp "$BIN/*" com.datathecodie.witgrid.bankgen.MainKt generate --game $g $a --seed $seed > $L.tmp 2>&1; r=$?
    tail -1 $L.tmp >> $L; echo "RESULT $g $p seed $seed exit $r seconds $((SECONDS-t0))" | tee -a $L
  done
done
rm -f ../_logs/gen-*.tmp; echo "gen done"
