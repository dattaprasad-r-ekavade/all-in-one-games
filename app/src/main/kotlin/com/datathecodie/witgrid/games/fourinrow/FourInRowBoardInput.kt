package com.datathecodie.witgrid.games.fourinrow

import com.datathecodie.witgrid.engine.fourinrow.FourInRowAction
import com.datathecodie.witgrid.engine.fourinrow.FourInRowEngine
import com.datathecodie.witgrid.engine.fourinrow.FourInRowState

/** Resolves a column tap against the currently available moves. */
internal fun dropActionForColumn(
    state: FourInRowState,
    column: Int,
    enabled: Boolean,
): FourInRowAction.Drop? {
    if (!enabled || column !in 0 until FourInRowEngine.COLUMNS) return null
    return FourInRowAction.Drop(column).takeIf { it in FourInRowEngine.legalActions(state) }
}
