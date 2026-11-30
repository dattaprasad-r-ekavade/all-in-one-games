# Yatzy pack target simulation

## Method

The `seedOneHintSimulationReachesEveryPackTargetAndPrintsScoreStatistics` test in
`engine/src/test/kotlin/com/datathecodie/witgrid/engine/yatzy/spec/YatzyOutcomeSpecTest.kt`
is the reproducible simple-strategy simulation. For each pack it creates a fresh
`SplitMix64(1)`, generates ten levels in sequence, then repeatedly applies
`YatzyEngine.hintAction` until the scorecard is complete. This exercises the same
seeded dice and scoring code as play. The test asserts each final score reaches the
pack target and prints the mean and nearest-rank 10th, 50th, and 90th percentiles.

The seed is fixed at 1 and the sample size is 10 generated levels per pack. The
first owner test run should copy the printed values below. No simulation or build
could be run on the current machine because it has no JDK.

## Targets and results

The selected targets remain the plan 17.3 estimates. The seed-1 hint test is added
to verify that all ten generated levels in each pack reach the corresponding target.

| Pack | Target | Levels | Mean final score | 10th percentile | 50th percentile | 90th percentile |
|---|---:|---:|---:|---:|---:|---:|
| Easy | 150 | 10 | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run |
| Medium | 190 | 10 | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run |
| Hard | 220 | 10 | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run |
| Expert | 250 | 10 | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run | to be filled by the owner's first test run |

If the target test fails, the failing pack target must be tuned or the hint policy
improved before treating these targets as validated. The report currently records
the intended targets and reproducible measurement method, not unobserved results.
