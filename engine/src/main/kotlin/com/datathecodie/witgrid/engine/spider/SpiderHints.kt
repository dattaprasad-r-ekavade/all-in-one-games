package com.datathecodie.witgrid.engine.spider

/** Reuses a solved continuation while the player stays on it. */
internal class SpiderHints {
    private data class OpeningLine(val puzzle: SpiderPuzzle, val actions: Map<String, SpiderAction>)

    @Volatile
    private var continuation: Map<String, SpiderAction> = emptyMap()

    // Solving a deal is slow on a phone, so a player off the line must not repeat it for each hint.
    @Volatile
    private var openingLine: OpeningLine? = null

    fun hintAction(state: SpiderState): SpiderAction? {
        if (SpiderRules.isWon(state) || SpiderRules.isDeadlocked(state)) return null
        val position = SpiderSolver.positionKey(state)
        continuation[position]?.let { return it }

        // A resumed position may be midway through the line verified from its bank seed.
        if (state.moveCount > 0 && SpiderRules.totalCardCount(state) == SpiderRules.TOTAL_CARDS) {
            openingLine(state.puzzle)[position]?.let { return it }
        }

        return when (val verdict = SpiderSolver.solveVerdict(state)) {
            is SpiderSolver.SolveVerdict.Win -> {
                continuation = indexLine(state, verdict.result.moves)
                verdict.result.moves.firstOrNull()
            }
            SpiderSolver.SolveVerdict.ProvenLoss -> null
            SpiderSolver.SolveVerdict.Unknown -> SpiderSolver.progressHint(state)
        }
    }

    private fun openingLine(puzzle: SpiderPuzzle): Map<String, SpiderAction> {
        openingLine?.takeIf { it.puzzle == puzzle }?.let { return it.actions }
        val initial = SpiderDeal.deal(puzzle)
        val actions = SpiderSolver.solve(initial)?.let { indexLine(initial, it) }.orEmpty()
        openingLine = OpeningLine(puzzle, actions)
        return actions
    }

    private fun indexLine(start: SpiderState, moves: List<SpiderAction>): Map<String, SpiderAction> =
        buildMap {
            var state = start
            for (action in moves) {
                put(SpiderSolver.positionKey(state), action)
                state = SpiderRules.applyAction(state, action, recordHistory = false)
            }
        }
}
