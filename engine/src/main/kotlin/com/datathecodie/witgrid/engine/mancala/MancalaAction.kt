package com.datathecodie.witgrid.engine.mancala

/** A sow action names one of the acting seat's six pits, numbered from left to right. */
data class MancalaAction(val pit: Int) {
    init {
        require(pit in 0 until MancalaRules.PIT_COUNT) { "Pit must be in 0..5" }
    }
}
