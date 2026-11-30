# Chain Burst AI

## Search

The opponent uses the shared iterative-deepening alpha-beta search with the four shared node
budgets and weaker-move rates. Move ordering puts immediate explosions and developed cells first.
The integer evaluation rewards controlled cells, held orbs, and cells one orb from critical mass;
terminal wins and losses are scored by the shared search. The seed combines the match seed and
the current move count, so a saved position makes the same choice on every device.

Hints call the same engine hook at Expert strength. Engine tests cover legal and repeatable choices
for every pack and verify the hint matches the Expert action.

## Harness results

Win rates and slowest-move time are **not measured**. This coding machine has no JDK, and the task
instructions prohibit running build or test commands here. Do not treat the AI as meeting the x2
strength or under-one-second criteria until these measurements are recorded on the harness PC.

On the harness PC, run the engine tests and compare adjacent strengths over 100 games each using
`compareStrengths(ChainBurstEngine, Pack.EASY, Pack.MEDIUM, games = 100, seed = 4102)`, then repeat
for Medium/Hard and Hard/Expert with distinct seeds. Record the returned first/second wins and draws.
Time every `computerAction` call in the same matches and record the slowest duration and its strength.
