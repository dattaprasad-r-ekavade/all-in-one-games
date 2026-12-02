# Crazy Eights AI report

The AI uses a deterministic, public-information shedding policy. Easy favors the
active suit but is more willing to spend wild cards, even when a natural play exists.
Medium conserves wild cards and favors switching into a suit it can continue playing.
Hard also avoids feeding a seat with one card, and Expert considers two-card threats,
depleted suits in the public discard, and rank bridges. The middle packs sometimes
choose the pack below; that probability is lower for Hard than Medium. Immediate
wins are always played. The chosen action is seeded by the match seed and move count.

A match ends when a hand is empty, when four seats pass in a row, or after 300
actions. At 300 actions the seat with the fewest cards wins. A tie for that fewest
count that includes the human is a draw. The action count is stored in save format
version 2.

`CrazyEightsAiTest` compares adjacent strengths with two seats per strength and
alternates the seats. An unfinished match fails. Owner decision (1 Dec 2026): because
dice and draw luck dominate, the strength rule is lowered: in each 100-game balanced
pair, the stronger side must win more games than the weaker side; draws count for
neither. Every move must stay under one second.

## Results

Last successful harness measurement on the PC (1 Dec 2026), 100 matches per pair.
The harness passed all three adjacent comparisons with the current policy.

| Comparison | Stronger wins | Weaker wins | Draws | Slowest stronger move | Slowest weaker move |
|---|---:|---:|---:|---:|---:|
| Medium vs Easy | 62 | 38 | 0 | 1.6734 ms | 0.3639 ms |
| Hard vs Medium | 64 | 36 | 0 | 2.3810 ms | 0.1639 ms |
| Expert vs Hard | 53 | 47 | 0 | 1.7226 ms | 1.0781 ms |

Lead review on PC 1 (1 Dec 2026): Expert now fears a one-card seat more than a two-card seat (the tuned table had it the other way round). Measured again with that change: Medium vs Easy 62–38, Hard vs Medium 64–36, Expert vs Hard 54–46, no draws; every move under 0.3 ms. All 49 Crazy Eights tests pass.

Slowest move per strength: Easy 0.3639 ms, Medium 1.6734 ms, Hard 2.3810 ms,
Expert 1.7226 ms.

Result: **Pass** (owner's lowered limit of 1 Dec 2026: the stronger side wins more games than the weaker side).
