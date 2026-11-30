# Ludo AI harness

`LudoAiTest.strongerSeatsWinMoreThanSixtyPercentAgainstTheNextLowerStrength` compares each
adjacent pair of strengths in 100 four-seat matches. Two seats use the stronger strength and two
use the weaker strength; their seats alternate between even and odd match seeds. A match is
limited to 1,000 applied actions. The test prints the stronger-seat and weaker-seat win rates,
draw rate, and slowest measured Expert move.

| Comparison | Stronger-seat wins | Weaker-seat wins | Draws | Slowest Expert move |
|---|---:|---:|---:|---:|
| Medium vs Easy | Pending owner run | Pending owner run | Pending owner run | — |
| Hard vs Medium | Pending owner run | Pending owner run | Pending owner run | — |
| Expert vs Hard | Pending owner run | Pending owner run | Pending owner run | Pending owner run |

Measurements were not collected in this worktree because it has no JDK and the task instructions
prohibit running Gradle or tests here. The test prints the values to replace the pending cells when
the owner runs `./gradlew :engine:test` on the harness PC.
