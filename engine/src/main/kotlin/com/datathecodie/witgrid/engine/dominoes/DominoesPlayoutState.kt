package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Compact mutable playout state backed by 28-bit tile masks, open-end pips, and ordered hand
 * buffers so Monte Carlo rollouts avoid list copies and rule validation.
 */
internal class DominoesPlayoutState {
    val handMasks = IntArray(DominoesRules.PLAYER_COUNT)
    val handCounts = IntArray(DominoesRules.PLAYER_COUNT)
    val handPips = IntArray(DominoesRules.PLAYER_COUNT)
    val handOrders = Array(DominoesRules.PLAYER_COUNT) { IntArray(DominoesTileTable.TILE_COUNT) }
    var boneyardOrder: IntArray = EMPTY_BONEYARD
    var boneyardHead: Int = 0
    var boneyardCount: Int = 0
    var chainEmpty: Boolean = true
    var leftPip: Int = 0
    var rightPip: Int = 0
    var turn: Int = 0
    var winnerSeat: Int = NO_WINNER

    fun loadFrom(source: DominoesPlayoutState) {
        for (seat in 0 until DominoesRules.PLAYER_COUNT) {
            val count = source.handCounts[seat]
            handMasks[seat] = source.handMasks[seat]
            handCounts[seat] = count
            handPips[seat] = source.handPips[seat]
            val sourceOrder = source.handOrders[seat]
            val destinationOrder = handOrders[seat]
            for (index in 0 until count) {
                destinationOrder[index] = sourceOrder[index]
            }
        }
        boneyardOrder = source.boneyardOrder
        boneyardHead = source.boneyardHead
        boneyardCount = source.boneyardCount
        chainEmpty = source.chainEmpty
        leftPip = source.leftPip
        rightPip = source.rightPip
        turn = source.turn
        winnerSeat = source.winnerSeat
    }

    fun canPlace(seat: Int): Boolean {
        val mask = handMasks[seat]
        if (mask == 0) return false
        if (chainEmpty) return true
        val endsMask = DominoesTileTable.pipMask[leftPip] or DominoesTileTable.pipMask[rightPip]
        return (mask and endsMask) != 0
    }

    fun isTerminal(): Boolean {
        if (winnerSeat != NO_WINNER) return true
        if (boneyardCount > 0) return false
        return !canPlace(0) && !canPlace(1)
    }

    fun chooseRandomAction(rng: SplitMix64, scratchActions: IntArray): Int {
        val seat = turn
        val count = handCounts[seat]
        val order = handOrders[seat]
        if (chainEmpty) {
            val actionCount = count shl 1
            check(actionCount > 0)
            val choice = rng.nextInt(actionCount)
            val tileId = order[choice ushr 1]
            val endBit = choice and 1
            return (tileId shl 1) or endBit
        }

        val leftBitMask = DominoesTileTable.pipMask[leftPip]
        val rightBitMask = DominoesTileTable.pipMask[rightPip]
        var actionCount = 0
        for (index in 0 until count) {
            val tileId = order[index]
            val bit = 1 shl tileId
            if ((bit and leftBitMask) != 0) {
                scratchActions[actionCount++] = (tileId shl 1) or DominoesTileTable.END_LEFT
            }
            if ((bit and rightBitMask) != 0) {
                scratchActions[actionCount++] = (tileId shl 1) or DominoesTileTable.END_RIGHT
            }
        }
        if (actionCount > 0) {
            return scratchActions[rng.nextInt(actionCount)]
        }

        check(boneyardCount > 0)
        // Consume one sample to match choosing from a single-element [Draw] action list.
        rng.nextInt(1)
        return DominoesTileTable.ACTION_DRAW
    }

    fun applyEncodedAction(encodedAction: Int) {
        if (encodedAction == DominoesTileTable.ACTION_DRAW) {
            applyDraw()
        } else {
            applyPlace(encodedAction ushr 1, encodedAction and 1)
        }
    }

    fun terminalScore(playerId: Int): Int {
        if (winnerSeat != NO_WINNER) {
            return if (winnerSeat == playerId) TERMINAL_SCORE else -TERMINAL_SCORE
        }
        val ownPips = handPips[playerId]
        val opponentPips = handPips[1 - playerId]
        return when {
            ownPips < opponentPips -> TERMINAL_SCORE
            ownPips > opponentPips -> -TERMINAL_SCORE
            else -> 0
        }
    }

    fun estimate(playerId: Int): Int {
        val opponentId = 1 - playerId
        val pipAdvantage = handPips[opponentId] - handPips[playerId]
        val tileAdvantage = handCounts[opponentId] - handCounts[playerId]
        val ownPlayable = playableTileCount(playerId)
        val opponentPlayable = playableTileCount(opponentId)
        val mobilityAdvantage = ownPlayable - opponentPlayable

        return (pipAdvantage * PIP_WEIGHT + tileAdvantage * TILE_WEIGHT + mobilityAdvantage * MOBILITY_WEIGHT)
            .coerceIn(-ESTIMATE_LIMIT, ESTIMATE_LIMIT)
    }

    private fun applyDraw() {
        check(boneyardCount > 0)
        val seat = turn
        val drawnTileId = boneyardOrder[boneyardHead++]
        boneyardCount--
        val count = handCounts[seat]
        handOrders[seat][count] = drawnTileId
        handCounts[seat] = count + 1
        handMasks[seat] = handMasks[seat] or (1 shl drawnTileId)
        handPips[seat] += DominoesTileTable.tilePips[drawnTileId]
        advanceTurn()
    }

    private fun applyPlace(tileId: Int, endBit: Int) {
        val seat = turn
        val order = handOrders[seat]
        val count = handCounts[seat]
        var foundIndex = -1
        for (index in 0 until count) {
            if (order[index] == tileId) {
                foundIndex = index
                break
            }
        }
        check(foundIndex >= 0)
        for (index in foundIndex until count - 1) {
            order[index] = order[index + 1]
        }
        val newCount = count - 1
        handCounts[seat] = newCount
        handMasks[seat] = handMasks[seat] and (1 shl tileId).inv()
        handPips[seat] -= DominoesTileTable.tilePips[tileId]

        val low = DominoesTileTable.tileLow[tileId]
        val high = DominoesTileTable.tileHigh[tileId]
        if (chainEmpty) {
            chainEmpty = false
            leftPip = low
            rightPip = high
        } else if (endBit == DominoesTileTable.END_LEFT) {
            leftPip = if (high == leftPip) low else high
        } else {
            rightPip = if (low == rightPip) high else low
        }

        if (newCount == 0) {
            winnerSeat = seat
        } else {
            turn = 1 - seat
            advanceTurn()
        }
    }

    private fun advanceTurn() {
        if (boneyardCount > 0 || canPlace(turn)) return
        val other = 1 - turn
        if (canPlace(other)) {
            turn = other
        }
    }

    private fun playableTileCount(seat: Int): Int {
        val mask = handMasks[seat]
        if (chainEmpty) return handCounts[seat]
        val endsMask = DominoesTileTable.pipMask[leftPip] or DominoesTileTable.pipMask[rightPip]
        return (mask and endsMask).countOneBits()
    }

    companion object {
        const val NO_WINNER = -1
        private const val TERMINAL_SCORE = 100
        private const val PIP_WEIGHT = 2
        private const val TILE_WEIGHT = 5
        private const val MOBILITY_WEIGHT = 3
        private const val ESTIMATE_LIMIT = 80
        private val EMPTY_BONEYARD = IntArray(0)
    }
}
