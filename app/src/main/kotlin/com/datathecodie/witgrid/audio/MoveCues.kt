package com.datathecodie.witgrid.audio

/** Picks the sound for a normal move, so card and tube games do not use the generic place sound. */
object MoveCues {
    private val cardGameIds = setOf("klondike", "freecell", "spider", "hearts", "spades", "crazyeights")

    fun forGame(gameId: String): SoundCue = when (gameId) {
        "coloursort" -> SoundCue.POUR
        in cardGameIds -> SoundCue.CARD_FLIP
        else -> SoundCue.PLACE
    }
}
