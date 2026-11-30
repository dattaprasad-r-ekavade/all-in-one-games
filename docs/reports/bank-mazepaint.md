# Maze Paint bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `mazepaint-easy.txt.gz` | 20 | 150 | 2,676 | `d1` 150 | 150 / 150 | 311001 | 1 s |
| `mazepaint-medium.txt.gz` | 27 | 150 | 3,248 | `d2` 150 | 150 / 150 | 311002 | 2 s |
| `mazepaint-hard.txt.gz` | 29 | 150 | 3,047 | `d3` 150 | 150 / 150 | 311003 | 1 s |
| `mazepaint-expert.txt.gz` | 38 | 150 | 3,629 | `d4` 150 | 150 / 150 | 311004 | 8 s |
| `mazepaint-daily.txt.gz` | 20 to 38 | 365 | 7,906 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 311005 | 8 s |

Total: 965 levels, 20,506 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** a solution in the pack band (`MazePaintGenerator.isInPack`). `bankgen validate --all` checks it for each line.
