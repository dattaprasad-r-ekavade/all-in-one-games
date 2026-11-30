package com.datathecodie.witgrid.games.dominoes

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.dominoes.DominoEnd
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesState

internal object DominoesBoardInput {
    fun humanCanAct(state: DominoesState, enabled: Boolean): Boolean =
        enabled && DominoesEngine.sideToMove(state)?.isHuman == true

    fun placements(state: DominoesState): List<DominoesAction.Place> {
        if (DominoesEngine.sideToMove(state)?.isHuman != true) return emptyList()
        return DominoesEngine.legalActions(state).filterIsInstance<DominoesAction.Place>()
    }

    fun placementsFor(state: DominoesState, tile: DominoTile): List<DominoesAction.Place> =
        placements(state).filter { it.tile == tile }

    fun canDraw(state: DominoesState): Boolean =
        DominoesEngine.sideToMove(state)?.isHuman == true &&
            DominoesAction.Draw in DominoesEngine.legalActions(state)

    fun opponentTileCount(state: DominoesState): Int = state.hands[1].size

    fun boneyardCount(state: DominoesState): Int = state.boneyard.size
}

internal sealed class DominoesHint(@StringRes val template: Int) {
    data object Draw : DominoesHint(R.string.dominoes_hint_draw)
    data class Place(val low: Int, val high: Int, val end: DominoEnd) : DominoesHint(R.string.dominoes_place_tile)
}

internal fun describeDominoHint(action: DominoesAction): DominoesHint = when (action) {
    DominoesAction.Draw -> DominoesHint.Draw
    is DominoesAction.Place -> DominoesHint.Place(action.tile.low, action.tile.high, action.end)
}

@StringRes
internal fun dominoEndLabel(end: DominoEnd): Int = when (end) {
    DominoEnd.LEFT -> R.string.dominoes_end_left
    DominoEnd.RIGHT -> R.string.dominoes_end_right
}
