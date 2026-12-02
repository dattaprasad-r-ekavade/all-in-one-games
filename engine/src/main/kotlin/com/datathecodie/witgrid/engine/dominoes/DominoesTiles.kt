package com.datathecodie.witgrid.engine.dominoes

/** Bit index of each double-six tile. Pip masks let the playout avoid scanning tile lists. */
internal object DominoesTiles {
    const val COUNT = 28
    const val PIP_COUNT = 7
    const val ALL_MASK = (1 shl COUNT) - 1

    val low = IntArray(COUNT)
    val high = IntArray(COUNT)
    val pips = IntArray(COUNT)
    val bit = IntArray(COUNT)
    val matchMask = IntArray(PIP_COUNT)
    private val indexByPip = Array(PIP_COUNT) { IntArray(PIP_COUNT) { -1 } }

    init {
        var index = 0
        for (first in 0 until PIP_COUNT) {
            for (second in first until PIP_COUNT) {
                low[index] = first
                high[index] = second
                pips[index] = first + second
                bit[index] = 1 shl index
                indexByPip[first][second] = index
                indexByPip[second][first] = index
                matchMask[first] = matchMask[first] or bit[index]
                if (second != first) matchMask[second] = matchMask[second] or bit[index]
                index++
            }
        }
        check(index == COUNT)
    }

    fun index(tile: DominoTile): Int = indexByPip[tile.low][tile.high]

    fun tile(index: Int): DominoTile = DominoTile(low[index], high[index])

    fun mask(tiles: Iterable<DominoTile>): Int {
        var value = 0
        for (tile in tiles) value = value or bit[index(tile)]
        return value
    }

    fun matchCount(mask: Int, pip: Int): Int = (mask and matchMask[pip]).countOneBits()
}
