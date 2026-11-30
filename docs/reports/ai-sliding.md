# Sliding Puzzle hint budget

Hints try IDA* with Manhattan distance, then a row-by-row placer. The IDA* move is used only when IDA* also solves every later board of its path, so the two methods cannot undo each other. These searches share one node limit for each hint.

| Board | IDA* node limit |
|---|---:|
| 3×3 | 40,000 |
| 4×4 | 10,000 |
| 5×5 and 6×6 | 10,000 |

Pack minimum Manhattan distances are Easy 8, Medium 18, Hard 34 and Expert 56. Deals are walks of legal moves, so they stay solvable.
