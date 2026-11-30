package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.SplitMix64

internal object DominoesRules {
    val fullSet: List<DominoTile> = buildList {
        for (low in 0..6) {
            for (high in low..6) add(DominoTile(low, high))
        }
    }

    fun canPlace(tile: DominoTile, chain: List<DominoPlacement>, end: DominoEnd): Boolean = when {
        chain.isEmpty() -> true
        end == DominoEnd.LEFT -> tile.low == chain.first().leftPip || tile.high == chain.first().leftPip
        else -> tile.low == chain.last().rightPip || tile.high == chain.last().rightPip
    }

    fun placement(tile: DominoTile, chain: List<DominoPlacement>, end: DominoEnd): DominoPlacement {
        if (chain.isEmpty()) return DominoPlacement(tile, tile.low, tile.high)
        return when (end) {
            DominoEnd.LEFT -> {
                val exposed = chain.first().leftPip
                if (tile.high == exposed) DominoPlacement(tile, tile.low, tile.high)
                else DominoPlacement(tile, tile.high, tile.low)
            }
            DominoEnd.RIGHT -> {
                val exposed = chain.last().rightPip
                if (tile.low == exposed) DominoPlacement(tile, tile.low, tile.high)
                else DominoPlacement(tile, tile.high, tile.low)
            }
        }
    }

    fun legalPlacements(state: DominoesState, seat: Int = state.turn): List<DominoesAction.Place> =
        state.hands[seat].flatMap { tile ->
            DominoEnd.entries.filter { end -> canPlace(tile, state.chain, end) }
                .map { end -> DominoesAction.Place(tile, end) }
        }

    fun isBlocked(state: DominoesState): Boolean = state.winnerSeat == null &&
        state.boneyard.isEmpty() && (0..1).all { seat -> legalPlacements(state, seat).isEmpty() }

    fun validate(state: DominoesState) {
        require(state.hands.size == PLAYER_COUNT)
        require(state.turn in 0 until PLAYER_COUNT)
        require(state.winnerSeat == null || state.winnerSeat in 0 until PLAYER_COUNT)
        require(state.actionCount >= 0)
        val tiles = state.hands.flatten() + state.chain.map(DominoPlacement::tile) + state.boneyard
        require(tiles.size == fullSet.size && tiles.toSet() == fullSet.toSet()) {
            "A domino deal must contain each of the 28 tiles once"
        }
        require(state.chain.zipWithNext().all { (left, right) -> left.rightPip == right.leftPip })
        val emptySeats = state.hands.indices.filter { state.hands[it].isEmpty() }
        if (state.winnerSeat == null) {
            require(emptySeats.isEmpty()) { "Empty hand without a winner" }
        } else {
            require(emptySeats == listOf(state.winnerSeat)) { "Winner does not match the empty hand" }
        }
        require(state.winnerSeat == null || !isBlocked(state))
        require(
            state.winnerSeat != null || state.boneyard.isNotEmpty() ||
                legalPlacements(state).isNotEmpty() || isBlocked(state),
        )
    }

    fun shuffledSet(seed: Long): List<DominoTile> {
        val tiles = fullSet.toMutableList()
        val rng = SplitMix64(seed)
        for (index in tiles.lastIndex downTo 1) {
            val swapIndex = rng.nextInt(index + 1)
            val tile = tiles[index]
            tiles[index] = tiles[swapIndex]
            tiles[swapIndex] = tile
        }
        return tiles
    }

    const val PLAYER_COUNT = 2
}
