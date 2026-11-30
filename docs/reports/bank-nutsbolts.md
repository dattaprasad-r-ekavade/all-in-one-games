# Nuts & Bolts bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `nutsbolts-easy.txt.gz` | 4 | 150 | 2,667 | `d1` 150 | 150 / 150 | 305001 | 1 s |
| `nutsbolts-medium.txt.gz` | 6 | 150 | 3,246 | `d2` 150 | 150 / 150 | 305002 | 1 s |
| `nutsbolts-hard.txt.gz` | 8 | 150 | 4,472 | `d3` 150 | 150 / 150 | 305003 | 4 s |
| `nutsbolts-expert.txt.gz` | 10 | 150 | 5,545 | `d4` 150 | 150 / 150 | 305004 | 11 s |
| `nutsbolts-daily.txt.gz` | 4 to 10 | 365 | 10,194 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 305005 | 13 s |

Total: 965 levels, 26,124 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** shortest win in the pack band (`NutsBoltsGenerator.isInPack`). `bankgen validate --all` checks it for each line.
