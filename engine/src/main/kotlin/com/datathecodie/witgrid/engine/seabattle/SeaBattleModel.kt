package com.datathecodie.witgrid.engine.seabattle

import com.datathecodie.witgrid.engine.core.Pack

/** A ship occupies [length] cells from [startCell] in [orientation]. Cells are row-major. */
data class ShipPlacement(val length: Int, val startCell: Int, val orientation: ShipOrientation)

enum class ShipOrientation {
    HORIZONTAL,
    VERTICAL,
}

sealed interface SeaBattleAction {
    data class PlaceFleet(val ships: List<ShipPlacement>) : SeaBattleAction
    data class Fire(val cell: Int) : SeaBattleAction
}

data class SeaBattleMatch(val seed: Long, val strength: Pack)

/** Immutable match position. Fleet cells and shots use row-major cell ids from 0 through 99. */
data class SeaBattleState(
    val match: SeaBattleMatch,
    val computerFleet: Set<Int>,
    val humanFleet: Set<Int>? = null,
    val humanShots: Set<Int> = emptySet(),
    val computerShots: Set<Int> = emptySet(),
    val humanToMove: Boolean = true,
    val humanHits: Set<Int> = emptySet(),
    val computerHits: Set<Int> = emptySet(),
) {
    init {
        require(computerFleet.all { it in 0 until BOARD_CELLS })
        require(humanFleet == null || humanFleet.all { it in 0 until BOARD_CELLS })
        require(humanShots.all { it in 0 until BOARD_CELLS })
        require(computerShots.all { it in 0 until BOARD_CELLS })
        require(humanHits.all { it in humanShots })
        require(computerHits.all { it in computerShots })
        require(humanHits.all { it in computerFleet })
        require(computerFleet.isNotEmpty() || humanHits.isEmpty())
        require(humanFleet == null || computerHits.all { it in humanFleet })
    }

    companion object {
        const val BOARD_SIZE = 10
        const val BOARD_CELLS = BOARD_SIZE * BOARD_SIZE
        val SHIP_LENGTHS: List<Int> = listOf(5, 4, 3, 3, 2)
    }
}
