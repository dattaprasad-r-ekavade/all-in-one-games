package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.Pack

/**
 * Immediate move scores for Dominoes.
 *
 * Easy, Medium and Hard play from these scores and do not run playouts. Each pack adds one
 * skill the pack below does not have. A score uses the acting hand and the chain only. It
 * never reads the other seat's tiles or the boneyard order.
 *
 * Easy sheds the lightest tile. Medium sheds the heaviest tile, and a double gains a small
 * bonus because it does not change an open end. Hard also keeps a pip it can play again.
 * Expert's static score also avoids a pip that many unseen tiles still carry. The Expert
 * search uses that score only to break a tied rollout.
 */
internal object DominoesPolicy {
    fun easyScore(state: DominoesState, action: DominoesAction, seat: Int): Int {
        val place = action as? DominoesAction.Place ?: return DRAW_SCORE
        if (state.hands[seat].size == 1) return WIN_SCORE
        return -place.tile.pipCount * PIP_WEIGHT
    }

    fun mediumScore(state: DominoesState, action: DominoesAction, seat: Int): Int {
        val place = action as? DominoesAction.Place ?: return DRAW_SCORE
        if (state.hands[seat].size == 1) return WIN_SCORE
        var score = place.tile.pipCount * PIP_WEIGHT
        if (place.tile.low == place.tile.high) score += DOUBLE_BONUS
        return score
    }

    /** Tiles still in hand that match the pip this play leaves open. A double leaves the end as it was. */
    fun followScore(state: DominoesState, action: DominoesAction, seat: Int): Int {
        val place = action as? DominoesAction.Place ?: return 0
        if (state.hands[seat].size == 1) return 0
        val rest = without(state.hands[seat], place.tile)
        if (state.chain.isEmpty()) {
            var matches = DominoesTiles.matchCount(rest, place.tile.low)
            if (place.tile.high != place.tile.low) {
                matches += DominoesTiles.matchCount(rest, place.tile.high)
            }
            return matches * FOLLOW_WEIGHT
        }
        if (place.tile.low == place.tile.high) return 0
        return DominoesTiles.matchCount(rest, newExposedPip(state.chain, place)) * FOLLOW_WEIGHT
    }

    /**
     * Penalty for the unseen tiles that match the pip this play leaves open.
     * Unseen means not in the acting hand and not on the chain. Which of those tiles sit in
     * the other hand is hidden, so the score uses only the count.
     */
    fun denialScore(state: DominoesState, action: DominoesAction, seat: Int): Int {
        val place = action as? DominoesAction.Place ?: return 0
        if (state.hands[seat].size == 1 || state.chain.isEmpty() || place.tile.low == place.tile.high) return 0
        val known = DominoesTiles.mask(state.hands[seat]) or DominoesTiles.mask(state.chain.map(DominoPlacement::tile))
        val unseen = known.inv() and DominoesTiles.ALL_MASK
        return -DominoesTiles.matchCount(unseen, newExposedPip(state.chain, place)) * DENIAL_WEIGHT
    }

    fun policyScore(state: DominoesState, action: DominoesAction, seat: Int, strength: Pack): Int {
        if (action is DominoesAction.Place && state.hands[seat].size == 1) return WIN_SCORE
        return when (strength) {
            Pack.EASY -> easyScore(state, action, seat)
            Pack.MEDIUM -> mediumScore(state, action, seat)
            Pack.HARD -> mediumScore(state, action, seat) + followScore(state, action, seat)
            Pack.EXPERT ->
                mediumScore(state, action, seat) +
                    followScore(state, action, seat) +
                    denialScore(state, action, seat)
        }
    }

    fun preferredAction(state: DominoesState, strength: Pack): DominoesAction {
        val seat = checkNotNull(DominoesEngine.sideToMove(state)).id
        val legal = DominoesEngine.legalActions(state)
        check(legal.isNotEmpty()) { "No legal action" }
        if (legal.size == 1) return legal.single()
        return legal.sortedWith(order(state, seat, strength)).first()
    }

    internal const val PIP_WEIGHT = 4
    internal const val DOUBLE_BONUS = 6
    internal const val FOLLOW_WEIGHT = 16
    internal const val DENIAL_WEIGHT = 8
    internal const val WIN_SCORE = 10_000

    private const val DRAW_SCORE = 0

    private fun order(state: DominoesState, seat: Int, strength: Pack) =
        compareByDescending<DominoesAction> { policyScore(state, it, seat, strength) }
            .thenBy { if (it is DominoesAction.Place) it.tile.low else 0 }
            .thenBy { if (it is DominoesAction.Place) it.tile.high else 0 }
            .thenBy { if (it is DominoesAction.Place) it.end.ordinal else 0 }

    private fun without(hand: List<DominoTile>, tile: DominoTile): Int =
        DominoesTiles.mask(hand) and DominoesTiles.bit[DominoesTiles.index(tile)].inv()

    private fun newExposedPip(chain: List<DominoPlacement>, place: DominoesAction.Place): Int {
        val exposed = if (place.end == DominoEnd.LEFT) chain.first().leftPip else chain.last().rightPip
        return if (place.tile.low == exposed) place.tile.high else place.tile.low
    }
}
