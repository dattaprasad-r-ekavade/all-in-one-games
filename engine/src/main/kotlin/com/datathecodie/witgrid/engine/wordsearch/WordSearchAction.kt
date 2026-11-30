package com.datathecodie.witgrid.engine.wordsearch

/** Drag selection from the first cell through the last cell, both row-major indices. */
data class Select(val start: Int, val end: Int)
