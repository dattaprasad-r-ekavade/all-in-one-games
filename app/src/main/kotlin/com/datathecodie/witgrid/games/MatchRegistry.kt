package com.datathecodie.witgrid.games

/** Family C catalog. Production entries are added as Wave 2 games ship. */
object MatchRegistry {
    val games: List<MatchGameModule<*, *, *>> = emptyList()

    private val gamesById = games.associateBy { it.id }

    fun find(gameId: String): MatchGameModule<*, *, *>? = gamesById[gameId]
}
