package com.datathecodie.witgrid.data.settings

import com.datathecodie.witgrid.audio.MoveCues
import com.datathecodie.witgrid.audio.SoundCue
import org.junit.Assert.assertEquals
import org.junit.Test

class MoveCuesTest {
    @Test
    fun colourSortPours() {
        assertEquals(SoundCue.POUR, MoveCues.forGame("coloursort"))
    }

    @Test
    fun everyCardGameUsesTheCardSound() {
        listOf("klondike", "freecell", "spider", "hearts", "spades", "crazyeights").forEach { gameId ->
            assertEquals(gameId, SoundCue.CARD_FLIP, MoveCues.forGame(gameId))
        }
    }

    @Test
    fun otherGamesUseThePlaceSound() {
        listOf("crowns", "sudoku", "chess", "numbermerge", "reversi").forEach { gameId ->
            assertEquals(gameId, SoundCue.PLACE, MoveCues.forGame(gameId))
        }
    }
}
