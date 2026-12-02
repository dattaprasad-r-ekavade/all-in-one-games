Verdict: merge

Blockers: none

Suggestions: none

Passing, a hold, a moon, the last trick, the next hand, and a finished match all return a legal action, or null only when the match is already over. Sampling stays inside the cards still out and the voids shown on this trick, so the `check` in `determinise` holds. Hard and Expert use only the set of unseen cards, not which seat holds them. Scores, the saved position, and `SplitMix64` fix the move; the hint is the Expert move; the seed changes with the position. Hand-end scoring follows the engine through a moon and through 100. The search is capped by a step budget. The harness still requires more than 60 of 100 and a move under one second; it only records every pair before those checks.
