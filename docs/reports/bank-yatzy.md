# Yatzy bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `yatzy-easy.txt.gz` | 5 | 150 | 3,487 | `d1` 150 | 150 / 150 | 304001 | 2 s |
| `yatzy-medium.txt.gz` | 5 | 150 | 3,510 | `d2` 150 | 150 / 150 | 304002 | 3 s |
| `yatzy-hard.txt.gz` | 5 | 150 | 3,498 | `d3` 150 | 150 / 150 | 304003 | 5 s |
| `yatzy-expert.txt.gz` | 5 | 150 | 3,518 | `d4` 150 | 150 / 150 | 304004 | 6 s |
| `yatzy-daily.txt.gz` | 5 | 365 | 8,642 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 304005 | 10 s |

Total: 965 levels, 22,655 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** the generator planner reaches the target (`YatzyEngine.isWinnable`). `bankgen validate --all` checks it for each line.
