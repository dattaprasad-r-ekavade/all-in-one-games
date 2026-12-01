# Crazy Eights AI report

The AI uses a deterministic, public-information shedding policy. Easy favors keeping
the active suit. Medium favors switching into a suit it can continue playing. Hard
also avoids feeding a seat with one card, and Expert also considers two-card threats,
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
The post-tuning harness could not be rerun here: Gradle's wrapper distribution was
not cached, and the sandbox denied the wrapper's download before tests started. These
are the last measured results, not measurements of the current fallback probabilities.

| Comparison | Stronger wins | Weaker wins | Draws | Slowest stronger move | Slowest weaker move |
|---|---:|---:|---:|---:|---:|
| Medium vs Easy | 44 | 56 | 0 | 0.7862 ms | 0.9037 ms |
| Hard vs Medium | 59 | 41 | 0 | 1.3121 ms | 0.9334 ms |
| Expert vs Hard | 51 | 49 | 0 | 1.4904 ms | 1.3121 ms |

Slowest move per strength: Easy 0.9037 ms, Medium 0.9334 ms, Hard 1.3121 ms,
Expert 1.4904 ms.

Result: **Fail: Medium vs Easy** under the lowered rule (44 strong wins, 56 weak wins).
