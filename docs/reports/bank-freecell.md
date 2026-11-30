# FreeCell bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `freecell-easy.txt.gz` | 52 | 150 | 3,536 | `d1` 150 | 150 / 150 | 309001 | 40 s |
| `freecell-medium.txt.gz` | 52 | 150 | 3,563 | `d2` 150 | 150 / 150 | 309002 | 57 s |
| `freecell-hard.txt.gz` | 52 | 150 | 3,529 | `d3` 150 | 150 / 150 | 309003 | 79 s |
| `freecell-expert.txt.gz` | 52 | 150 | 3,564 | `d4` 150 | 150 / 150 | 309004 | 113 s |
| `freecell-daily.txt.gz` | 52 | 365 | 8,722 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 309005 | 168 s |

Total: 965 levels, 22,914 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** a solver line in the pack band (`FreeCellGenerator.isInPack`). `bankgen validate --all` checks it for each line.
