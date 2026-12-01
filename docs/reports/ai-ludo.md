# Ludo AI harness

The harness compares adjacent strengths in 100 four-seat matches. Two seats use the stronger
strength and two use the weaker strength; their seats alternate between even and odd match seeds.
A match is limited to 1,000 applied actions. The full ladder requires `WITGRID_SLOW_TESTS`. The
test prints stronger-seat wins, weaker-seat wins, draws, and each strength's slowest move time.

## Acceptance rule

Owner decision (1 Dec 2026): dice and draw luck dominate Ludo results, so each stronger strength
must win more games than the weaker strength in the same 100 balanced matches. Draws count for
neither side. Every move must remain under 1 second.

## Results

The latest available harness measurements are the PC 1 baseline from 1 Dec 2026. The harness
could not be rerun after the policy change: the Gradle wrapper could not download Gradle 9.9.1
because network access was denied, so these numbers do not measure the updated policy.

| Comparison | Stronger wins | Weaker wins | Draws | Slowest move per strength |
|---|---:|---:|---:|---|
| Medium vs Easy | 61 | 15 | 24 | Per-strength values not recorded |
| Hard vs Medium | 70 | 30 | 0 | Per-strength values not recorded |
| Expert vs Hard | 50 | 50 | 0 | Per-strength values not recorded |

The baseline's slowest move across all strengths was 6 ms. Separate per-strength timings were not
recorded. The updated harness should record each strength's slowest time on its next successful
run; each must stay under 1,000 ms.

Result: **Fail — Expert vs Hard** on the last measured baseline (50 stronger wins, 50 weaker
wins). The updated policy has not been measured because the harness could not start.
