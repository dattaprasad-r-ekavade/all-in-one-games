package com.datathecodie.witgrid.engine.blockescape

/** Move one block along its orientation; positive steps move right or down. */
data class SlideBlock(val block: Int, val steps: Int)
