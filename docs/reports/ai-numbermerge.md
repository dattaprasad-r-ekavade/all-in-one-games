# Number Merge winnable deals and hints

Measured by the lead on 1 Dec 2026 with a prototype of the planner (same swipe, spawn and score rules).

| Pack | Board | Target | Deals tried | Won by the planner | Swipes |
|---|---|---:|---:|---:|---|
| Easy | 5x5 | 256 | 10 | 10 | 112 to 121 |
| Medium | 4x4 | 512 | 10 | 10 | 228 to 240 |
| Hard | 4x4 | 1024 | 10 | 10 | 460 to 476 |
| Expert | 4x4 | 4096 | 12 | 12 | 1,849 to 1,884 |

A deal starts with two seeded tiles. The generator keeps it when a beam search (60 boards) reaches the target. The search plays the real spawn sequence, so a kept level is always winnable. It is not a promise about a player who cannot see the next tiles.

A hint uses a smaller beam (20 boards, 30 swipes). In the prototype it won all 8 Expert deals from hints only, at 0.7 ms per hint on the lead's PC. The hint sees the next spawns. It does not use a stored line, so it also works after the player leaves the best line.
