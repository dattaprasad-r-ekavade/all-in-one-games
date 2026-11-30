package com.datathecodie.witgrid.ui.preview

import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.PlayRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GameMotifTest {
    @Test
    fun everyRegisteredGameHasItsOwnMotif() {
        val gameIds = GameRegistry.games.map { it.id } + PlayRegistry.games.map { it.id } +
            MatchRegistry.games.map { it.id }
        assertEquals(gameIds.size, gameIds.toSet().size)
        assertEquals(39, gameIds.size)

        val (ownPicture, sharedMotif) = gameIds.partition { it in gameMotifs }
        assertEquals(gameMotifs.keys, ownPicture.toSet())
        val kinds = sharedMotif.map(GameMotif::kindFor)
        assertEquals(sharedMotif.size, kinds.toSet().size)
        assertFalse(GameMotifKind.UNKNOWN in kinds)
        assertEquals(GameMotifKind.UNKNOWN, GameMotif.kindFor("unknown"))
    }
}
