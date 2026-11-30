# Block Escape bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `blockescape-easy.txt.gz` | 7 to 10 | 150 | 5,070 | `d1` 150 | 150 / 150 | 308001 | 3 s |
| `blockescape-medium.txt.gz` | 9 to 12 | 150 | 5,939 | `d2` 150 | 150 / 150 | 308002 | 5 s |
| `blockescape-hard.txt.gz` | 10 to 13 | 150 | 6,329 | `d3` 150 | 150 / 150 | 308003 | 7 s |
| `blockescape-expert.txt.gz` | 16 to 20 | 150 | 9,438 | `d4` 150 | 150 / 150 | 308004 | 20 s |
| `blockescape-daily.txt.gz` | 7 to 20 | 365 | 16,411 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 308005 | 21 s |

Total: 965 levels, 43,187 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** exact shortest win in the pack band, at most 20,000 positions (`BlockEscapeGenerator.isInPack`). `bankgen validate --all` checks it for each line.
