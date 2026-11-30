# Hearts AI

## Harness results

Not measured in this worktree. The requested machine constraint says no JDK is installed and forbids running Gradle, so the 100-game strength comparisons and slowest-move timing remain pending for the owner's build PC.

| Comparison | Higher-strength wins out of 100 | Result |
|---|---:|---|
| Medium vs Easy | Pending | Not run |
| Hard vs Medium | Pending | Not run |
| Expert vs Hard | Pending | Not run |

Slowest move on harness PC: pending.

## Implementation notes

- Each move uses a deterministic seed from the match seed, action count, acting seat, scores, that seat's hand and the public trick.
- Hidden hands are sampled while preserving the acting seat's cards and any already selected pass cards.
- The Monte Carlo rollout uses a 16-action cap and estimates point risk from accumulated scores, point cards in hands and the current trick.
- Passing search considers eight deterministic high-risk candidate passes so each strength can sample complete pass sequences within its node budget.

`HeartsAiTest` covers legal actions at every strength, the Expert hint, determinisation invariants, state-derived seeding, terminal outcomes and the point-risk estimate. The 100-game win-rate and timing measurements still need to be collected before the AI report is complete.
