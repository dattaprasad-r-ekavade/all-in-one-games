package com.datathecodie.witgrid.engine.reversi

import com.datathecodie.witgrid.engine.core.Pack

/** The stable match definition; [seed] also gives later AI levels a state-derived seed. */
data class ReversiMatch(val seed: Long, val strength: Pack)

/** Occupant of a board square. */
enum class ReversiDisc {
    EMPTY,
    BLACK,
    WHITE,
}

/** One immutable match position. Player IDs are 0 for human/black and 1 for computer/white. */
data class ReversiState(
    val match: ReversiMatch,
    val board: List<ReversiDisc>,
    val currentPlayerId: Int,
) {
    init {
        require(board.size == BOARD_CELL_COUNT) { "A Reversi board must contain 64 cells" }
        require(currentPlayerId in 0..1) { "Unknown player ID" }
    }
}

/** A legal placement or the forced pass when a player has no placement. */
sealed interface ReversiAction {
    data class Place(val cell: Int) : ReversiAction
    data object Pass : ReversiAction
}

internal const val BOARD_SIZE = 8
internal const val BOARD_CELL_COUNT = BOARD_SIZE * BOARD_SIZE

