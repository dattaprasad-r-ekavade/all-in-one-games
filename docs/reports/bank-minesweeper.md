# Minesweeper bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `minesweeper-easy.txt.gz` | 64 | 150 | 3,724 | `d1` 150 | 150 / 150 | 306001 | 0 s |
| `minesweeper-medium.txt.gz` | 144 | 150 | 3,827 | `d2` 150 | 150 / 150 | 306002 | 1 s |
| `minesweeper-hard.txt.gz` | 256 | 150 | 3,855 | `d3` 150 | 150 / 150 | 306003 | 0 s |
| `minesweeper-expert.txt.gz` | 384 | 150 | 3,917 | `d4` 150 | 150 / 150 | 306004 | 1 s |
| `minesweeper-daily.txt.gz` | 64 to 384 | 365 | 9,568 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 306005 | 2 s |

Total: 965 levels, 24,891 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** no-guess deduction in the pack band (`MinesweeperGenerator.isInPack`). `bankgen validate --all` checks it for each line.
