# Ludo AI harness

The harness compares adjacent strengths in 100 four-seat matches. Two seats use the stronger
strength and two use the weaker strength; their seats alternate between even and odd match seeds.
A match is limited to 1,000 applied actions. Easy versus Medium runs normally; the full ladder
requires `WITGRID_SLOW_TESTS`. The test prints stronger-seat wins, weaker-seat wins, and draws.

| Comparison | Stronger-seat wins | Weaker-seat wins | Draws |
|---|---:|---:|---:|
| Medium vs Easy | Pending owner run | Pending owner run | Pending owner run |
| Hard vs Medium | Pending slow test | Pending slow test | Pending slow test |
| Expert vs Hard | Pending slow test | Pending slow test | Pending slow test |

Measurements were not collected in this worktree because it has no JDK and the task instructions
prohibit running Gradle or tests here. Win rates are to be measured by the owner on the harness PC.
Expert move time is also to be measured there; the test does not assert a machine-dependent
wall-clock threshold.
