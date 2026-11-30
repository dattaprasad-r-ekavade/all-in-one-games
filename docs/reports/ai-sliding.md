# Sliding Puzzle hint budget

Hints try IDA* with Manhattan distance, then a row-by-row placer. The IDA* move is used only when IDA* also solves every later board of its path, so the two methods cannot undo each other.

| Board | IDA* node limit |
|---|---:|
| 3×3 | 8000 |
| 4×4 | 500 |
| 5×5 and 6×6 | 300 |

Pack minimum Manhattan distances are Easy 8, Medium 18, Hard 34 and Expert 56. Deals are walks of legal moves, so they stay solvable.
