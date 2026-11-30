# Secret Word bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `hangman-easy.txt.gz` | 3 to 4 | 150 | 2,348 | `d1` 150 | 150 / 150 | 301001 | 0 s |
| `hangman-medium.txt.gz` | 5 to 6 | 150 | 2,550 | `d2` 150 | 150 / 150 | 301002 | 1 s |
| `hangman-hard.txt.gz` | 7 to 8 | 150 | 2,717 | `d3` 150 | 150 / 150 | 301003 | 1 s |
| `hangman-expert.txt.gz` | 9 to 12 | 150 | 2,959 | `d4` 150 | 150 / 150 | 301004 | 1 s |
| `hangman-daily.txt.gz` | 3 to 12 | 365 | 6,594 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 301005 | 0 s |

Total: 965 levels, 17,168 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** playable word in the pack length band, hint line wins. `bankgen validate --all` checks it for each line.
