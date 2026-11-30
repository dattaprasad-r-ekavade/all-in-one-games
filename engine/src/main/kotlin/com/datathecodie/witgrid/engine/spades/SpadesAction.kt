package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card

sealed interface SpadesAction {
    data class Bid(val tricks: Int) : SpadesAction
    data class Play(val card: Card) : SpadesAction
}
