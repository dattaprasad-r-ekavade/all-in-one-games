package com.datathecodie.witgrid.engine.dominoes

/** Precomputed tile indices and per-pip bitmasks for the 28 double-six domino tiles. */
internal object DominoesTileTable {
    const val TILE_COUNT = 28
    const val PIP_VALUE_COUNT = 7
    const val ALL_TILES_MASK = (1 shl TILE_COUNT) - 1
    const val END_LEFT = 0
    const val END_RIGHT = 1
    const val ACTION_DRAW = -1
    const val MAX_LEGAL_ACTIONS = TILE_COUNT * 2

    val tileLow = IntArray(TILE_COUNT)
    val tileHigh = IntArray(TILE_COUNT)
    val tilePips = IntArray(TILE_COUNT)
    val pipMask = IntArray(PIP_VALUE_COUNT)
    private val tileIds = IntArray(PIP_VALUE_COUNT * PIP_VALUE_COUNT) { -1 }

    init {
        var index = 0
        for (low in 0 until PIP_VALUE_COUNT) {
            for (high in low until PIP_VALUE_COUNT) {
                tileLow[index] = low
                tileHigh[index] = high
                tilePips[index] = low + high
                val bit = 1 shl index
                pipMask[low] = pipMask[low] or bit
                pipMask[high] = pipMask[high] or bit
                tileIds[low * PIP_VALUE_COUNT + high] = index
                index++
            }
        }
        check(index == TILE_COUNT)
    }

    fun tileId(tile: DominoTile): Int {
        val id = tileIds[tile.low * PIP_VALUE_COUNT + tile.high]
        require(id >= 0) { "Unknown domino tile: $tile" }
        return id
    }

    fun encodeAction(action: DominoesAction): Int = when (action) {
        DominoesAction.Draw -> ACTION_DRAW
        is DominoesAction.Place -> {
            val endBit = if (action.end == DominoEnd.LEFT) END_LEFT else END_RIGHT
            (tileId(action.tile) shl 1) or endBit
        }
    }
}
