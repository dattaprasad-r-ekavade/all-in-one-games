package com.datathecodie.witgrid.engine.dominoes

/** The end of the chain where a tile is attached. */
enum class DominoEnd {
    LEFT,
    RIGHT,
}

/** An unordered double-six tile, stored in canonical pip order. */
data class DominoTile(val low: Int, val high: Int) {
    init {
        require(low in 0..6 && high in low..6)
    }

    val pipCount: Int get() = low + high
}

/** A tile placed with the endpoint values oriented along the chain. */
data class DominoPlacement(val tile: DominoTile, val leftPip: Int, val rightPip: Int) {
    init {
        require(leftPip in 0..6 && rightPip in 0..6)
        require((leftPip == tile.low && rightPip == tile.high) ||
            (leftPip == tile.high && rightPip == tile.low)
        )
    }
}

sealed interface DominoesAction {
    data class Place(val tile: DominoTile, val end: DominoEnd) : DominoesAction
    data object Draw : DominoesAction
}
