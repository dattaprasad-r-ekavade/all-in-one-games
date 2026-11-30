package com.datathecodie.witgrid.engine.mancala

/**
 * Immutable Kalah position. Pit indexes 0..5 are south, 6 is the south store, 7..12 are north,
 * and 13 is the north store. [sideToMove] is 0 for south and 1 for north.
 */
class MancalaState(
    val match: MancalaMatch,
    seeds: List<Int>,
    val sideToMove: Int,
) {
    val seeds: List<Int> = seeds.toList()

    init {
        require(this.seeds.size == MancalaRules.BOARD_SIZE) { "Mancala board must have 14 pits" }
        require(this.seeds.all { it >= 0 }) { "Seed counts cannot be negative" }
        require(this.seeds.sum() == MancalaRules.TOTAL_SEEDS) { "Mancala board must contain 48 seeds" }
        require(sideToMove in 0..1) { "Side to move must be south (0) or north (1)" }
        val sideIsEmpty = (0..5).all { this.seeds[it] == 0 } || (7..12).all { this.seeds[it] == 0 }
        require(!sideIsEmpty || (0..5).all { this.seeds[it] == 0 } && (7..12).all { this.seeds[it] == 0 }) {
            "Terminal Mancala positions must have all seeds swept into the stores"
        }
    }

    override fun equals(other: Any?): Boolean =
        other is MancalaState && match == other.match && seeds == other.seeds && sideToMove == other.sideToMove

    override fun hashCode(): Int = 31 * (31 * match.hashCode() + seeds.hashCode()) + sideToMove

    companion object {
        fun initial(match: MancalaMatch): MancalaState = MancalaState(
            match = match,
            seeds = List(MancalaRules.BOARD_SIZE) { index ->
                if (index == MancalaRules.SOUTH_STORE || index == MancalaRules.NORTH_STORE) 0 else 4
            },
            sideToMove = 0,
        )
    }
}
