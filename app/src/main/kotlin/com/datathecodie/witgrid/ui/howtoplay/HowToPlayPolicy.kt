package com.datathecodie.witgrid.ui.howtoplay

fun shouldAutoShow(gameId: String, seen: Set<String>, playerDataLoaded: Boolean): Boolean =
    playerDataLoaded && gameId !in seen
