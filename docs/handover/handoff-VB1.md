`validate` now checks bank files on a fixed pool and still emits one ordered report. Generate, stats, and words are unchanged. The default pool size is the processor count minus one, and at least one. `validate --all --threads N` sets the size.

Each file is checked on its own, including every puzzle line. Duplicate ids, duplicate layouts, and daily pack coverage then run on the caller in sorted file order. Every failure is kept, one failure still fails the run, and a worker exception fails the run with the file name in the message. One thread and several threads produce the same report.

No game is pinned to one thread. The shared state on the validation path is safe to use from several threads:

- `MosaicRules.areaCache` and `MinesweeperSolver.neighbourCache` are `ConcurrentHashMap`s of neighbour lists that callers only read.
- `SkyscrapersRules.linePermutations` is a synchronized lazy map of permutation arrays that callers only read.
- `WordSearchBankEngine` and `HangmanBankEngine` load their word lists through synchronized lazy values, then only read them.
- `KlondikeSolver.threadVerdictCache` is a `ThreadLocal`, so each worker has its own cache. The same state and budget still return the same verdict.
- `FreeCellSolver.hintCache` is a shared map, but validation calls `solveForGeneration`, which does not use it.
- `SpiderSolver.hints` is shared, but validation calls `solveVerdict`, which does not use it.
- `familyBRegistry` is only read while the service is built, before the pool starts.

## Handoff: VB1
Status: done
Changed: `bankgen/src/main/kotlin/com/datathecodie/witgrid/bankgen/BankgenService.kt`, `bankgen/src/main/kotlin/com/datathecodie/witgrid/bankgen/BankgenCommandLine.kt`, `bankgen/src/test/kotlin/com/datathecodie/witgrid/bankgen/BankgenServiceTest.kt`
Commands run: `.\gradlew.bat :bankgen:test --tests 'com.datathecodie.witgrid.bankgen.*' --no-daemon -q` -> not run (file-edit mode; lead compiles); `:bankgen:test` -> not run (lead batch gate); `validate --all` -> not run (lead batch gate)
Decisions: The pool size defaults to available processors minus one, at least 1. `--threads N` must be a positive integer and can appear before or after `--all`. File-level checks run in the pool. Cross-file checks stay on the caller in sorted file order. All failures are joined in that order, so one thread and several threads print the same text. No game is forced onto one thread; the shared objects above are safe for parallel validation. `bankgen/build.gradle.kts` is unchanged because `validate --all` already picks up the default pool size.
Open questions: none
