package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Expert search for Dominoes.
 *
 * The acting hand and the chain stay fixed. Each sample shuffles only the unseen tiles into the
 * other hand and the boneyard, then every root action plays that same deal. The playout follows
 * the Hard policy on a bitmask, so a step does not allocate a hand or a chain. A pass when the
 * boneyard is empty matches [DominoesEngine]'s advance: it is not an action.
 */
internal object DominoesSearch {
    fun choose(
        state: DominoesState,
        seat: Int,
        legal: List<DominoesAction>,
        seed: Long,
    ): DominoesAction {
        val distinct = distinctEffects(state, legal)
        val ranked = distinct.sortedWith(
            compareByDescending<DominoesAction> { DominoesPolicy.policyScore(state, it, seat, Pack.HARD) }
                .thenByDescending { DominoesPolicy.policyScore(state, it, seat, Pack.EXPERT) }
                .thenBy { if (it is DominoesAction.Place) it.tile.low else 0 }
                .thenBy { if (it is DominoesAction.Place) it.tile.high else 0 }
                .thenBy { if (it is DominoesAction.Place) it.end.ordinal else 0 },
        )
        val candidates = ranked.take(CANDIDATE_CAP)
        if (candidates.size == 1) return candidates.single()

        val simulator = Simulator()
        val rng = SplitMix64(seed)
        val totals = LongArray(candidates.size)
        val staticScores = IntArray(candidates.size) { index ->
            DominoesPolicy.policyScore(state, candidates[index], seat, Pack.EXPERT)
        }
        repeat(SAMPLE_COUNT) {
            simulator.loadSample(state, seat, rng)
            val saved = simulator.snapshot()
            for (index in candidates.indices) {
                simulator.restore(saved)
                simulator.apply(candidates[index])
                totals[index] += simulator.playOut(seat).toLong()
            }
        }
        var best = 0
        for (index in 1 until candidates.size) {
            val betterScore = totals[index] > totals[best]
            val equalScore = totals[index] == totals[best] && staticScores[index] > staticScores[best]
            if (betterScore || equalScore) best = index
        }
        return candidates[best]
    }

    /** The Hard-policy action the bitmask playout would play on this exact deal. */
    fun hardAction(state: DominoesState): DominoesAction {
        val seat = checkNotNull(DominoesEngine.sideToMove(state)).id
        val simulator = Simulator()
        simulator.loadKnown(state, seat)
        return simulator.bestAction()
    }

    /**
     * Winner of a full Hard-policy game on the tiles actually in [state].
     * Returns -1 when the boneyard is empty, neither seat can place, and the pip totals match.
     */
    fun winnerOfKnownDeal(state: DominoesState): Int {
        if (state.winnerSeat != null) return state.winnerSeat
        val seat = DominoesEngine.sideToMove(state)?.id ?: return blockedWinner(state)
        val simulator = Simulator()
        simulator.loadKnown(state, seat)
        simulator.playOut(seat)
        return simulator.winnerSeat()
    }

    private fun distinctEffects(state: DominoesState, legal: List<DominoesAction>): List<DominoesAction> {
        val seen = mutableSetOf<Long>()
        val kept = mutableListOf<DominoesAction>()
        for (action in legal) {
            if (seen.add(effectKey(state, action))) kept += action
        }
        return kept
    }

    private fun effectKey(state: DominoesState, action: DominoesAction): Long {
        val place = action as? DominoesAction.Place ?: return DRAW_KEY
        val tile = DominoesTiles.index(place.tile)
        val ends = resultingEnds(state.chain, place)
        return (tile.toLong() shl 16) or (ends.first.toLong() shl 8) or ends.second.toLong()
    }

    private fun resultingEnds(chain: List<DominoPlacement>, place: DominoesAction.Place): Pair<Int, Int> {
        val tile = place.tile
        if (chain.isEmpty()) return tile.low to tile.high
        val left = chain.first().leftPip
        val right = chain.last().rightPip
        return if (place.end == DominoEnd.LEFT) {
            val newLeft = if (tile.high == left) tile.low else tile.high
            newLeft to right
        } else {
            val newRight = if (tile.low == right) tile.high else tile.low
            left to newRight
        }
    }

    private fun blockedWinner(state: DominoesState): Int {
        val humanPips = state.hands[0].sumOf(DominoTile::pipCount)
        val computerPips = state.hands[1].sumOf(DominoTile::pipCount)
        return when {
            humanPips < computerPips -> 0
            computerPips < humanPips -> 1
            else -> -1
        }
    }

    private class Simulator {
        var hand0 = 0
        var hand1 = 0
        var left = 0
        var right = 0
        var empty = true
        var turn = 0
        var winner = -1
        var yardPos = 0
        var yardCount = 0
        val yard = IntArray(DominoesTiles.COUNT)

        fun loadKnown(state: DominoesState, seat: Int) {
            loadBoard(state, seat)
            hand0 = DominoesTiles.mask(state.hands[0])
            hand1 = DominoesTiles.mask(state.hands[1])
            yardCount = state.boneyard.size
            for (index in state.boneyard.indices) yard[index] = DominoesTiles.index(state.boneyard[index])
            yardPos = 0
            winner = state.winnerSeat ?: -1
        }

        fun loadSample(state: DominoesState, seat: Int, rng: SplitMix64) {
            loadBoard(state, seat)
            val known = DominoesTiles.mask(state.hands[seat]) or
                DominoesTiles.mask(state.chain.map(DominoPlacement::tile))
            var unknown = 0
            for (tile in 0 until DominoesTiles.COUNT) {
                if ((known and DominoesTiles.bit[tile]) == 0) yard[unknown++] = tile
            }
            val opponentCount = state.hands[1 - seat].size
            check(unknown == opponentCount + state.boneyard.size)
            for (index in unknown - 1 downTo 1) {
                val swap = rng.nextInt(index + 1)
                val tile = yard[index]
                yard[index] = yard[swap]
                yard[swap] = tile
            }
            var opponentMask = 0
            for (index in 0 until opponentCount) opponentMask = opponentMask or DominoesTiles.bit[yard[index]]
            val rootMask = DominoesTiles.mask(state.hands[seat])
            if (seat == 0) {
                hand0 = rootMask
                hand1 = opponentMask
            } else {
                hand0 = opponentMask
                hand1 = rootMask
            }
            val stock = unknown - opponentCount
            for (index in 0 until stock) yard[index] = yard[opponentCount + index]
            yardCount = stock
            yardPos = 0
            winner = -1
        }

        fun snapshot(): Snapshot = Snapshot(hand0, hand1, left, right, empty, turn, winner, yardPos, yardCount)

        fun restore(saved: Snapshot) {
            hand0 = saved.hand0
            hand1 = saved.hand1
            left = saved.left
            right = saved.right
            empty = saved.empty
            turn = saved.turn
            winner = saved.winner
            yardPos = saved.yardPos
            yardCount = saved.yardCount
        }

        fun apply(action: DominoesAction) {
            when (action) {
                DominoesAction.Draw -> draw()
                is DominoesAction.Place -> place(DominoesTiles.index(action.tile), action.end.ordinal)
            }
        }

        fun playOut(rootSeat: Int): Int {
            var steps = 0
            while (winner < 0 && steps < STEP_CAP) {
                if (!canPlace(turn)) {
                    if (yardPos < yardCount) {
                        draw()
                        steps++
                        continue
                    }
                    val other = 1 - turn
                    if (canPlace(other)) {
                        turn = other
                        continue
                    }
                    break
                }
                val choice = bestPlace(turn)
                place(choice.tile, choice.end)
                steps++
            }
            return outcomeScore(rootSeat)
        }

        fun bestAction(): DominoesAction {
            if (winner >= 0) error("The match has ended")
            if (!canPlace(turn)) {
                if (yardPos < yardCount) return DominoesAction.Draw
                error("No legal action")
            }
            val choice = bestPlace(turn)
            return DominoesAction.Place(
                DominoesTiles.tile(choice.tile),
                if (choice.end == 0) DominoEnd.LEFT else DominoEnd.RIGHT,
            )
        }

        fun winnerSeat(): Int {
            if (winner >= 0) return winner
            val humanPips = pipTotal(hand0)
            val computerPips = pipTotal(hand1)
            return when {
                humanPips < computerPips -> 0
                computerPips < humanPips -> 1
                else -> -1
            }
        }

        private fun loadBoard(state: DominoesState, seat: Int) {
            empty = state.chain.isEmpty()
            if (empty) {
                left = 0
                right = 0
            } else {
                left = state.chain.first().leftPip
                right = state.chain.last().rightPip
            }
            turn = seat
        }

        private fun draw() {
            val tile = yard[yardPos]
            yardPos++
            if (turn == 0) hand0 = hand0 or DominoesTiles.bit[tile] else hand1 = hand1 or DominoesTiles.bit[tile]
        }

        private fun place(tile: Int, end: Int) {
            val bit = DominoesTiles.bit[tile]
            if (turn == 0) hand0 = hand0 and bit.inv() else hand1 = hand1 and bit.inv()
            val tileLow = DominoesTiles.low[tile]
            val tileHigh = DominoesTiles.high[tile]
            if (empty) {
                left = tileLow
                right = tileHigh
                empty = false
            } else if (end == 0) {
                left = if (tileHigh == left) tileLow else tileHigh
            } else {
                right = if (tileLow == right) tileHigh else tileLow
            }
            val remaining = if (turn == 0) hand0 else hand1
            if (remaining == 0) winner = turn else turn = 1 - turn
        }

        private fun bestPlace(seat: Int): Choice {
            var bits = if (seat == 0) hand0 else hand1
            var bestScore = Int.MIN_VALUE
            var bestTile = -1
            var bestEnd = 0
            while (bits != 0) {
                val tile = bits.countTrailingZeroBits()
                bits = bits and bits - 1
                if (empty || matches(tile, left)) {
                    val score = placeScore(seat, tile, 0)
                    if (better(score, tile, 0, bestScore, bestTile, bestEnd)) {
                        bestScore = score
                        bestTile = tile
                        bestEnd = 0
                    }
                }
                if (!empty && matches(tile, right)) {
                    val score = placeScore(seat, tile, 1)
                    if (better(score, tile, 1, bestScore, bestTile, bestEnd)) {
                        bestScore = score
                        bestTile = tile
                        bestEnd = 1
                    }
                }
            }
            check(bestTile >= 0)
            return Choice(bestTile, bestEnd)
        }

        private fun placeScore(seat: Int, tile: Int, end: Int): Int {
            val hand = if (seat == 0) hand0 else hand1
            val rest = hand and DominoesTiles.bit[tile].inv()
            if (rest == 0) return DominoesPolicy.WIN_SCORE
            val tileLow = DominoesTiles.low[tile]
            val tileHigh = DominoesTiles.high[tile]
            var score = DominoesTiles.pips[tile] * DominoesPolicy.PIP_WEIGHT
            if (tileLow == tileHigh) score += DominoesPolicy.DOUBLE_BONUS
            if (empty) {
                score += DominoesTiles.matchCount(rest, tileLow) * DominoesPolicy.FOLLOW_WEIGHT
                if (tileHigh != tileLow) {
                    score += DominoesTiles.matchCount(rest, tileHigh) * DominoesPolicy.FOLLOW_WEIGHT
                }
            } else if (tileLow != tileHigh) {
                val exposed = if (end == 0) left else right
                val newPip = if (tileLow == exposed) tileHigh else tileLow
                score += DominoesTiles.matchCount(rest, newPip) * DominoesPolicy.FOLLOW_WEIGHT
            }
            return score
        }

        private fun matches(tile: Int, pip: Int): Boolean =
            DominoesTiles.low[tile] == pip || DominoesTiles.high[tile] == pip

        private fun canPlace(seat: Int): Boolean {
            val hand = if (seat == 0) hand0 else hand1
            if (hand == 0) return false
            if (empty) return true
            return (hand and (DominoesTiles.matchMask[left] or DominoesTiles.matchMask[right])) != 0
        }

        private fun better(score: Int, tile: Int, end: Int, bestScore: Int, bestTile: Int, bestEnd: Int): Boolean =
            score > bestScore ||
                (score == bestScore && (tile < bestTile || (tile == bestTile && end < bestEnd)))

        private fun outcomeScore(rootSeat: Int): Int {
            if (winner == rootSeat) return OUTCOME_SCORE
            if (winner >= 0) return -OUTCOME_SCORE
            val own = pipTotal(if (rootSeat == 0) hand0 else hand1)
            val other = pipTotal(if (rootSeat == 0) hand1 else hand0)
            return (other - own).coerceIn(-OUTCOME_SCORE + 1, OUTCOME_SCORE - 1)
        }

        private fun pipTotal(mask: Int): Int {
            var bits = mask
            var total = 0
            while (bits != 0) {
                val tile = bits.countTrailingZeroBits()
                bits = bits and bits - 1
                total += DominoesTiles.pips[tile]
            }
            return total
        }
    }

    private data class Snapshot(
        val hand0: Int,
        val hand1: Int,
        val left: Int,
        val right: Int,
        val empty: Boolean,
        val turn: Int,
        val winner: Int,
        val yardPos: Int,
        val yardCount: Int,
    )

    private data class Choice(val tile: Int, val end: Int)

    private const val SAMPLE_COUNT = 48
    private const val CANDIDATE_CAP = 8
    private const val STEP_CAP = 64
    private const val OUTCOME_SCORE = 1_000
    private const val DRAW_KEY = -1L
}
