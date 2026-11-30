package com.datathecodie.witgrid.engine.crazyeights

import com.datathecodie.witgrid.engine.cards.Suit

/** A uniquely identified standard or original action card in a Crazy Eights match. */
data class CrazyEightsCard(
    val id: Int,
    val suit: Suit?,
    val rank: Int? = null,
    val action: ActionCard? = null,
) {
    init {
        require(id >= 0) { "Card id must not be negative" }
        require((rank != null) xor (action != null)) { "A card must have either a rank or an action" }
        require(rank == null || rank in 1..13) { "Rank must be 1..13" }
        require(suit != null || action == ActionCard.PRISM) { "Only Prism may have no printed suit" }
    }

    val isWild: Boolean get() = rank == 8 || action == ActionCard.PRISM
}

/** Original action cards: Comet skips, Mirror reverses, Toll taxes, and Prism changes suit. */
enum class ActionCard {
    COMET,
    MIRROR,
    TOLL,
    PRISM,
}
