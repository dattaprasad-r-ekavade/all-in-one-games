package com.datathecodie.witgrid.games.mancala

import com.datathecodie.witgrid.engine.mancala.MancalaRules
import com.datathecodie.witgrid.ui.style.WitgridMotion
import com.datathecodie.witgrid.ui.style.motionDuration

/** Stable sow order and per-stone timing used by both seats. */
internal object MancalaMotion {
    fun sowOrder(startPit: Int, side: Int, stones: Int): List<Int> {
        require(startPit in 0 until MancalaRules.BOARD_SIZE)
        require(side in 0..1)
        require(stones >= 0)
        val skippedStore = if (side == 0) MancalaRules.NORTH_STORE else MancalaRules.SOUTH_STORE
        val result = ArrayList<Int>(stones)
        var pit = startPit
        repeat(stones) {
            do {
                pit = (pit + 1) % MancalaRules.BOARD_SIZE
            } while (pit == skippedStore)
            result += pit
        }
        return result
    }

    fun hopOffsetMillis(index: Int): Int {
        require(index >= 0)
        return index * motionDuration(WitgridMotion.QUICK, false)
    }

    fun hopDurationMillis(reduceMotion: Boolean): Int = motionDuration(WitgridMotion.QUICK, reduceMotion)
}
