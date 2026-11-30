# Shikaku bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
| `shikaku-easy.txt.gz` | 7 | 150 | 9,023 | `single-fitting-rectangle:12` 21, `single-fitting-rectangle:11` 18, `cell-reachability:15` 13, `cell-reachability:16` 12, `single-fitting-rectangle:10` 11 and 18 more | 150 / 150 | 307001 | 1 s |
| `shikaku-medium.txt.gz` | 10 | 150 | 13,148 | `cell-reachability:21` 22, `cell-reachability:20` 13, `cell-reachability:23` 12, `cell-reachability:26` 11, `cell-reachability:25` 10 and 29 more | 150 / 150 | 307002 | 1 s |
| `shikaku-hard.txt.gz` | 12 | 150 | 15,549 | `placement-overlap:45` 9, `placement-overlap:53` 7, `placement-overlap:56` 7, `placement-overlap:50` 7, `placement-overlap:46` 7 and 36 more | 150 / 150 | 307003 | 4 s |
| `shikaku-expert.txt.gz` | 15 | 150 | 19,556 | `placement-overlap:95` 6, `placement-overlap:88` 5, `placement-overlap:71` 5, `placement-overlap:64` 5, `placement-overlap:99` 5 and 55 more | 150 / 150 | 307004 | 7 s |
| `shikaku-daily.txt.gz` | 7 to 15 | 365 | 36,071 | `single-fitting-rectangle:12` 14, `cell-reachability:19` 11, `cell-reachability:13` 11, `cell-reachability:21` 10, `single-fitting-rectangle:11` 9 and 104 more | 365 / 365 | 307005 | 8 s |

Total: 965 levels, 93,347 bytes in 5 files.

**Spread:** 965 distinct size, payload and pack combinations in 965 levels. IDs are unique.

**Validation rule:** exactly one solution and the stored technique grade. `bankgen validate --all` checks it for each line.
