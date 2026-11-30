# Yatzy pack target simulation

## Method

The hint line plays each generated deal to the end. Hints know the seeded dice, so this score
is higher than a person reaches. It shows that a level can be won, not how hard it is.

Measured on 30 Nov 2026, before the generator rejected any deal. To reproduce it, take the first deals
of `SplitMix64(seed)` as `YatzyPuzzle` seeds, set the target to 1, and follow `hintAction` to the
end. Percentiles use the nearest rank and the mean is rounded down. The same seeds give the same
dice in every pack, so each row holds for all packs.

| Seed | Deals | Minimum | 10th percentile | Median | 90th percentile | Maximum | Mean |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 10 | 214 | 214 | 271 | 327 | 331 | 281 |
| 2 | 100 | 200 | 214 | 305 | 330 | 337 | 287 |
| 3 | 100 | 200 | 210 | 275 | 327 | 348 | 282 |

## Targets

| Pack | Target |
|---|---:|
| Easy | 150 |
| Medium | 190 |
| Hard | 210 (was 220; owner decision, 30 Nov 2026) |
| Expert | 250 |

Some deals score below the Hard or Expert target even with hints. The generator now keeps only
seeds on which the hint line reaches the target. `seedOneHintSimulationReachesEveryPackTarget...`
checks ten levels in each pack.
