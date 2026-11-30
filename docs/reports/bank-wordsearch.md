# Word Search bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `wordsearch-easy.txt.gz` | 64 | 150 | 11,290 | `d1` 150 | 150 / 150 | 302001 | 1 s |
| `wordsearch-medium.txt.gz` | 100 | 150 | 16,065 | `d2` 150 | 150 / 150 | 302002 | 1 s |
| `wordsearch-hard.txt.gz` | 144 | 150 | 21,484 | `d3` 150 | 150 / 150 | 302003 | 1 s |
| `wordsearch-expert.txt.gz` | 196 | 150 | 27,731 | `d4` 150 | 150 / 150 | 302004 | 1 s |
| `wordsearch-daily.txt.gz` | 64 to 196 | 365 | 46,825 | `d1` 92, `d2` 91, `d3` 91, `d4` 91 | 365 / 365 | 302005 | 1 s |

Total: 965 levels, 123,395 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** playable words, pack size and directions, no blocked word in the filler, hint line wins. `bankgen validate --all` checks it for each line.
