# Sliding Puzzle bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `sliding-easy.txt.gz` | 3 | 150 | 2,788 | `d1` 150 | 150 / 150 | 313001 | 0 s |
| `sliding-medium.txt.gz` | 4 | 150 | 3,877 | `d2` 150 | 150 / 150 | 313002 | 0 s |
| `sliding-hard.txt.gz` | 5 | 150 | 5,217 | `d3` 150 | 150 / 150 | 313003 | 1 s |
| `sliding-expert.txt.gz` | 6 | 150 | 7,003 | `d4` 150 | 150 / 150 | 313004 | 0 s |
| `sliding-daily.txt.gz` | 3 to 6 | 365 | 11,920 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 313005 | 1 s |

Total: 965 levels, 30,805 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** parity, and the pack distance from the goal (`SlidingGenerator.isInPack`). `bankgen validate --all` checks it for each line.
