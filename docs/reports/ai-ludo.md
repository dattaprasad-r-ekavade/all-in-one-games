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

Measured on PC 1 on 1 Dec 2026 after the AIL fix round (JDK 17.0.21, harness seeds unchanged, 100 games per pair).
Limit (owner decision, 1 Dec 2026): in each pair the stronger side wins more games than the weaker side; draws count for neither; every move under 1 s.

| Comparison | Stronger wins | Weaker wins | Draws | Slowest move (stronger / weaker) |
|---|---:|---:|---:|---|
| Medium vs Easy | 61 | 15 | 24 | 47 ms / 28 ms |
| Hard vs Medium | 70 | 30 | 0 | 13 ms / 2 ms |
| Expert vs Hard | 52 | 48 | 0 | 1 ms / 3 ms |

Before the fix round Expert and Hard won 50 games each.

Result: Pass, with little margin: Expert against Hard is two wins ahead.
