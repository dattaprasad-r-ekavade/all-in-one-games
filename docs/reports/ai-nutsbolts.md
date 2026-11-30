# Nuts & Bolts pack lengths

Measured by the lead on 1 Dec 2026. Deals come from `SplitMix64(1)`, before the length bands. The solver (`solveShortest`, 150,000 states) finished every deal.

| Pack | Deals | Shortest win | Band | Deals in band | Most explored states |
|---|---|---|---|---|---|
| Easy | 80 | 4 to 9 | 4–7 | 74 % | 20 |
| Medium | 80 | 6 to 12 | 8–11 | 86 % | 214 |
| Hard | 80 | 11 to 18 | 12–16 | 91 % | 2,087 |
| Expert | 40 | 17 to 24 | 17–26 | 100 % | 12,464 |

The generator keeps only deals inside the band of the pack. The bands do not overlap.

## Loss search

A position is a loss only when a search proves that it cannot win, or when it has no legal move after play has started. The loss search stops at 128 states. A search that reaches the limit leaves the position in play. A fresh deal is never a loss.
