package com.datathecodie.witgrid.games.seabattle

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.seabattle.SeaBattleAction
import com.datathecodie.witgrid.engine.seabattle.SeaBattleEngine
import com.datathecodie.witgrid.engine.seabattle.SeaBattleState

internal enum class SeaBattleBoardSide {
    HUMAN,
    COMPUTER,
}

internal enum class SeaBattleCellMark {
    WATER,
    SHIP,
    HIT,
    MISS,
}

/** Keeps board taps on the human target grid and rejects unavailable shots. */
internal object SeaBattleBoardInput {
    fun placeFleetAction(state: SeaBattleState): SeaBattleAction.PlaceFleet? {
        if (state.humanFleet != null || !state.humanToMove) return null
        return SeaBattleEngine.legalActions(state).firstOrNull() as? SeaBattleAction.PlaceFleet
    }

    fun fireAction(state: SeaBattleState, cell: Int): SeaBattleAction.Fire? {
        require(cell in 0 until SeaBattleState.BOARD_CELLS) { "Tapped cell outside Sea Battle board" }
        if (state.humanFleet == null || !state.humanToMove) return null
        if (cell in state.humanShots || SeaBattleEngine.outcome(state) != MatchOutcome.ONGOING) return null
        return SeaBattleAction.Fire(cell)
    }

    fun mark(state: SeaBattleState, side: SeaBattleBoardSide, cell: Int): SeaBattleCellMark {
        require(cell in 0 until SeaBattleState.BOARD_CELLS) { "Cell outside Sea Battle board" }
        return when (side) {
            SeaBattleBoardSide.HUMAN -> when {
                cell in state.computerHits -> SeaBattleCellMark.HIT
                cell in state.computerShots -> SeaBattleCellMark.MISS
                cell in state.humanFleet.orEmpty() -> SeaBattleCellMark.SHIP
                else -> SeaBattleCellMark.WATER
            }
            SeaBattleBoardSide.COMPUTER -> when {
                cell in state.humanHits -> SeaBattleCellMark.HIT
                cell in state.humanShots -> SeaBattleCellMark.MISS
                else -> SeaBattleCellMark.WATER
            }
        }
    }
}
