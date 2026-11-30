package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.PieceColor

/** Immutable settings for one offline chess match. */
data class ChessMatch(
    val seed: Long,
    val strength: Pack,
    val humanColor: PieceColor = PieceColor.WHITE,
)
