# Number Merge bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `numbermerge-easy.txt.gz` | 5 | 150 | 3,505 | `d1` 150 | 150 / 150 | 312001 | 3 s |
| `numbermerge-medium.txt.gz` | 4 | 150 | 3,530 | `d2` 150 | 150 / 150 | 312002 | 6 s |
| `numbermerge-hard.txt.gz` | 4 | 150 | 3,504 | `d3` 150 | 150 / 150 | 312003 | 12 s |
| `numbermerge-expert.txt.gz` | 4 | 150 | 3,533 | `d4` 150 | 150 / 150 | 312004 | 38 s |
| `numbermerge-daily.txt.gz` | 4 to 5 | 365 | 8,708 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 312005 | 58 s |

Total: 965 levels, 22,780 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** two-tile deal that the planner wins (`NumberMergeEngine.isWinnable`). `bankgen validate --all` checks it for each line.
