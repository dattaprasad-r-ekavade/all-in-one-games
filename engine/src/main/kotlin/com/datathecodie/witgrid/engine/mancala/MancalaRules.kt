package com.datathecodie.witgrid.engine.mancala

/** Pure Kalah rules for the six-pit, four-seed-per-pit game. */
object MancalaRules {
    const val PIT_COUNT = 6
    const val BOARD_SIZE = 14
    const val SOUTH_STORE = 6
    const val NORTH_STORE = 13
    const val TOTAL_SEEDS = 48

    fun legalActions(state: MancalaState): List<MancalaAction> {
        if (isTerminal(state)) return emptyList()
        val range = sidePits(state.sideToMove)
        return range.filter { state.seeds[it] > 0 }.map { MancalaAction(it - range.first) }
    }

    fun apply(state: MancalaState, action: MancalaAction): MancalaState {
        require(!isTerminal(state)) { "Cannot sow after the game has ended" }
        val range = sidePits(state.sideToMove)
        val pit = range.first + action.pit
        require(state.seeds[pit] > 0) { "Cannot sow from an empty pit" }

        val board = state.seeds.toMutableList()
        var stones = board[pit]
        board[pit] = 0
        var position = pit
        while (stones > 0) {
            position = (position + 1) % BOARD_SIZE
            if (position == opponentStore(state.sideToMove)) continue
            board[position]++
            stones--
        }

        val ownStore = store(state.sideToMove)
        if (position in range && board[position] == 1) {
            val opposite = BOARD_SIZE - 2 - position
            val captured = board[opposite]
            if (captured > 0) {
                board[position] = 0
                board[opposite] = 0
                board[ownStore] += captured + 1
            }
        }

        val nextSide = if (position == ownStore) state.sideToMove else 1 - state.sideToMove
        if (sidePits(0).all { board[it] == 0 } || sidePits(1).all { board[it] == 0 }) {
            sweep(board)
        }
        return MancalaState(state.match, board, nextSide)
    }

    fun isTerminal(state: MancalaState): Boolean =
        sidePits(0).all { state.seeds[it] == 0 } || sidePits(1).all { state.seeds[it] == 0 }

    fun finalScore(state: MancalaState, side: Int): Int {
        require(side in 0..1)
        require(isTerminal(state)) { "Final score is available only after the game ends" }
        return state.seeds[store(side)]
    }

    private fun sweep(board: MutableList<Int>) {
        for (pit in sidePits(0)) {
            board[SOUTH_STORE] += board[pit]
            board[pit] = 0
        }
        for (pit in sidePits(1)) {
            board[NORTH_STORE] += board[pit]
            board[pit] = 0
        }
    }

    private fun sidePits(side: Int): IntRange = if (side == 0) 0..5 else 7..12

    private fun store(side: Int): Int = if (side == 0) SOUTH_STORE else NORTH_STORE

    private fun opponentStore(side: Int): Int = if (side == 0) NORTH_STORE else SOUTH_STORE
}
