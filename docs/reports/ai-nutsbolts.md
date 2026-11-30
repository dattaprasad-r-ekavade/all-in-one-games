# Nuts & Bolts pack lengths

## Shortest solution bands

Packs are ordered by the shortest winning sequence. Adjacent bands do not overlap. The edges below are **to be measured**. Until a measurement run replaces them, generation still accepts any winnable deal and does not treat these numbers as measured lengths.

| Pack | Shortest win (to be measured) |
|---|---|
| Easy | 1–8 |
| Medium | 9–16 |
| Hard | 17–28 |
| Expert | 29–44 |

A review of seed 1 saw an Easy deal of eight moves and a Medium deal of six. Those figures are examples of the current generator, not the band edges.

## Loss search

A position is a loss only when a search proves it cannot win, or when it has no legal move after play has started. The loss search stops at 128 states. Reaching that limit leaves the position in play. Fresh deals stay in play.

## Verification

`./gradlew :engine:test` was not run in this edit-only pass. The lead runs the package tests.
