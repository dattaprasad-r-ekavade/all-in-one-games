package com.datathecodie.witgrid.engine.chainburst

object ChainBurstRules {
    const val ROWS = 6
    const val COLUMNS = 6
    const val CELL_COUNT = ROWS * COLUMNS
    const val HUMAN_PLAYER_ID = 1
    const val COMPUTER_PLAYER_ID = 2

    fun criticalMass(cell: Int): Int {
        require(cell in 0 until CELL_COUNT) { "Cell is outside the board" }
        val row = cell / COLUMNS
        val column = cell % COLUMNS
        val horizontal = if (column == 0 || column == COLUMNS - 1) 1 else 2
        val vertical = if (row == 0 || row == ROWS - 1) 1 else 2
        return horizontal + vertical
    }

    fun neighbours(cell: Int): List<Int> {
        require(cell in 0 until CELL_COUNT) { "Cell is outside the board" }
        val row = cell / COLUMNS
        val column = cell % COLUMNS
        return buildList(criticalMass(cell)) {
            if (row > 0) add(cell - COLUMNS)
            if (column > 0) add(cell - 1)
            if (column < COLUMNS - 1) add(cell + 1)
            if (row < ROWS - 1) add(cell + COLUMNS)
        }
    }

    fun legalActions(state: ChainBurstState): List<Place> {
        if (winner(state) != null) return emptyList()
        return state.owners.indices
            .filter { state.owners[it] == 0 || state.owners[it] == state.turnPlayerId }
            .map(::Place)
    }

    fun apply(state: ChainBurstState, action: Place): ChainBurstState {
        require(action.cell in 0 until CELL_COUNT) { "Cell is outside the board" }
        require(winner(state) == null) { "The match has ended" }
        require(state.owners[action.cell] == 0 || state.owners[action.cell] == state.turnPlayerId) {
            "Cell belongs to the other player"
        }

        val owners = state.owners.toMutableList()
        val orbs = state.orbs.toMutableList()
        val actingPlayer = state.turnPlayerId
        val pending = ArrayDeque<Int>()
        owners[action.cell] = actingPlayer
        orbs[action.cell]++
        pending.addLast(action.cell)

        var explosionCount = 0
        while (pending.isNotEmpty()) {
            if (state.moveCount + 1 >= 2 && owners.none { it == otherPlayer(actingPlayer) }) break
            explosionCount++
            check(explosionCount <= MAX_EXPLOSIONS_PER_MOVE) {
                "Chain Burst explosion safety limit reached"
            }
            val cell = pending.removeFirst()
            val criticalMass = criticalMass(cell)
            if (orbs[cell] < criticalMass) continue
            orbs[cell] -= criticalMass
            if (orbs[cell] == 0) owners[cell] = 0
            for (neighbour in neighbours(cell)) {
                owners[neighbour] = actingPlayer
                orbs[neighbour]++
                if (orbs[neighbour] >= criticalMass(neighbour)) pending.addLast(neighbour)
            }
            if (orbs[cell] >= criticalMass) pending.addLast(cell)
        }

        return ChainBurstState(
            match = state.match,
            owners = owners.toList(),
            orbs = orbs.toList(),
            turnPlayerId = if (actingPlayer == HUMAN_PLAYER_ID) COMPUTER_PLAYER_ID else HUMAN_PLAYER_ID,
            moveCount = state.moveCount + 1,
        )
    }

    /** The opening is protected until both players have had a turn. */
    fun winner(state: ChainBurstState): Int? {
        if (state.moveCount < 2) return null
        val humanHasOrbs = state.owners.any { it == HUMAN_PLAYER_ID }
        val computerHasOrbs = state.owners.any { it == COMPUTER_PLAYER_ID }
        return when {
            humanHasOrbs && !computerHasOrbs -> HUMAN_PLAYER_ID
            computerHasOrbs && !humanHasOrbs -> COMPUTER_PLAYER_ID
            else -> null
        }
    }

    internal fun validate(state: ChainBurstState) {
        require(state.owners.size == CELL_COUNT) { "Wrong owner count" }
        require(state.orbs.size == CELL_COUNT) { "Wrong orb count" }
        require(state.turnPlayerId == HUMAN_PLAYER_ID || state.turnPlayerId == COMPUTER_PLAYER_ID) {
            "Invalid player to move"
        }
        require(state.moveCount >= 0) { "Invalid move count" }
        val expectedPlayer = if (state.moveCount % 2 == 0) HUMAN_PLAYER_ID else COMPUTER_PLAYER_ID
        require(state.turnPlayerId == expectedPlayer) { "Turn does not match move count" }
        require(state.owners.indices.all { cell ->
            val owner = state.owners[cell]
            val count = state.orbs[cell]
            owner in 0..COMPUTER_PLAYER_ID &&
                count >= 0 &&
                ((owner == 0 && count == 0) || (owner != 0 && count > 0))
        }) { "Invalid cell data" }
        if (winner(state) == null) {
            require(state.owners.indices.all { cell -> state.orbs[cell] < criticalMass(cell) }) {
                "Invalid or unstable cell data"
            }
        }
    }

    private fun otherPlayer(playerId: Int): Int =
        if (playerId == HUMAN_PLAYER_ID) COMPUTER_PLAYER_ID else HUMAN_PLAYER_ID

    private const val MAX_EXPLOSIONS_PER_MOVE = 100_000
}
