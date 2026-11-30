package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit

object SpadesRules {
    const val SEAT_COUNT = 4
    const val TRICKS_PER_HAND = 13
    const val HUMAN_SEAT = 0

    fun legalActions(state: SpadesState): List<SpadesAction> {
        if (state.completedTricks == TRICKS_PER_HAND) return emptyList()
        if (state.bids.any { it == null }) return (0..TRICKS_PER_HAND).map { SpadesAction.Bid(it) }
        val hand = state.hands[state.turn]
        val ledSuit = state.currentTrick.firstOrNull()?.card?.suit
        var legalCards = if (ledSuit == null) {
            hand
        } else {
            hand.filter { it.suit == ledSuit }.ifEmpty { hand }
        }
        if (ledSuit == null && state.completedTricks == 0 && state.currentTrick.isEmpty()) {
            val openingCard = hand.filter { it.suit == Suit.CLUBS && it.rank == 2 }
            if (openingCard.isNotEmpty()) legalCards = openingCard
        }
        if (ledSuit == null && !state.spadesBroken) {
            val nonSpades = legalCards.filter { it.suit != Suit.SPADES }
            if (nonSpades.isNotEmpty()) legalCards = nonSpades
        }
        return legalCards.map { SpadesAction.Play(it) }
    }

    fun applyAction(state: SpadesState, action: SpadesAction): SpadesState {
        require(action in legalActions(state)) { "Action is not legal in this position" }
        return when (action) {
            is SpadesAction.Bid -> applyBid(state, action.tricks)
            is SpadesAction.Play -> applyPlay(state, action.card)
        }
    }

    fun isSpadesBroken(state: SpadesState): Boolean = state.spadesBroken

    fun strength(card: Card): Int = if (card.rank == 1) 14 else card.rank

    fun trickWinner(trick: List<SpadesPlay>): Int {
        require(trick.size == SEAT_COUNT) { "A complete trick has four plays" }
        val ledSuit = trick.first().card.suit
        val trumpPlayed = trick.any { it.card.suit == Suit.SPADES }
        val winningSuit = if (trumpPlayed) Suit.SPADES else ledSuit
        return trick.filter { it.card.suit == winningSuit }
            .maxWithOrNull(compareBy<SpadesPlay> { strength(it.card) }.thenBy { -it.seat })!!
            .seat
    }

    fun scoreHand(bids: List<Int?>, tricksWon: List<Int>): List<Int> {
        require(bids.size == SEAT_COUNT && bids.all { it != null && it in 0..TRICKS_PER_HAND })
        require(tricksWon.size == SEAT_COUNT && tricksWon.all { it >= 0 })
        return (0..1).map { team ->
            val contract = bids.indices.filter { it % 2 == team }.sumOf { bids[it]!! }
            val tricks = tricksWon.indices.filter { it % 2 == team }.sumOf { tricksWon[it] }
            val contractScore = if (tricks >= contract) {
                contract * 10 + (tricks - contract)
            } else {
                -contract * 10
            }
            val nilScore = bids.indices
                .filter { it % 2 == team && bids[it] == 0 }
                .sumOf { seat -> if (tricksWon[seat] == 0) 100 else -100 }
            contractScore + nilScore
        }
    }

    private fun applyBid(state: SpadesState, tricks: Int): SpadesState {
        require(tricks in 0..TRICKS_PER_HAND)
        val bids = state.bids.toMutableList()
        bids[state.turn] = tricks
        val nextTurn = if (bids.all { it != null }) state.leader else (state.turn + 1) % SEAT_COUNT
        return state.copy(bids = bids, turn = nextTurn)
    }

    private fun applyPlay(state: SpadesState, card: Card): SpadesState {
        val hand = state.hands[state.turn].toMutableList()
        hand.remove(card)
        val hands = state.hands.toMutableList()
        hands[state.turn] = hand
        val trick = state.currentTrick + SpadesPlay(state.turn, card)
        if (trick.size < SEAT_COUNT) {
            return state.copy(
                hands = hands,
                currentTrick = trick,
                turn = (state.turn + 1) % SEAT_COUNT,
                spadesBroken = state.spadesBroken || card.suit == Suit.SPADES,
            )
        }
        val winner = trickWinner(trick)
        val won = state.tricksWon.toMutableList()
        won[winner]++
        val completed = state.completedTricks + 1
        val scores = if (completed == TRICKS_PER_HAND) scoreHand(state.bids, won) else state.teamScores
        return state.copy(
            hands = hands,
            tricksWon = won,
            currentTrick = emptyList(),
            leader = winner,
            turn = winner,
            completedTricks = completed,
            teamScores = scores,
            spadesBroken = state.spadesBroken || trick.any { it.card.suit == Suit.SPADES },
        )
    }
}
