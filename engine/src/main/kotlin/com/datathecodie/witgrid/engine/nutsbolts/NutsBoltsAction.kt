package com.datathecodie.witgrid.engine.nutsbolts

/** Move the top run of nuts from bolt [from] onto bolt [to] (zero-based indices). */
data class NutsBoltsAction(val from: Int, val to: Int)
