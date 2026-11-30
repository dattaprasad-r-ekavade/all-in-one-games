# Memory Pairs bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `memory-easy.txt.gz` | 16 | 150 | 3,565 | `d1` 150 | 150 / 150 | 303001 | 0 s |
| `memory-medium.txt.gz` | 24 | 150 | 3,579 | `d2` 150 | 150 / 150 | 303002 | 1 s |
| `memory-hard.txt.gz` | 30 | 150 | 3,581 | `d3` 150 | 150 / 150 | 303003 | 0 s |
| `memory-expert.txt.gz` | 36 | 150 | 3,602 | `d4` 150 | 150 / 150 | 303004 | 1 s |
| `memory-daily.txt.gz` | 16 to 36 | 365 | 8,993 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 303005 | 0 s |

Total: 965 levels, 23,320 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** pack size and flip limit, and a hint line that wins. `bankgen validate --all` checks it for each line.
