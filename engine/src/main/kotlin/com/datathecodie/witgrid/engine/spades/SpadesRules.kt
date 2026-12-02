package com.datathecodie.witgrid.engine.spades

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.SplitMix64

data class SpadesHandScore(val points: Int, val bags: Int)

data class SpadesMatchScoreResult(val teamScores: List<Int>, val teamBags: List<Int>)

object SpadesRules {
    const val SEAT_COUNT = 4
    const val TRICKS_PER_HAND = 13
    const val HUMAN_SEAT = 0
    const val TARGET_SCORE = 200
    const val LOSE_SCORE = -200
    const val BAG_PENALTY_THRESHOLD = 10
    const val BAG_PENALTY = 100
    const val NIL_BONUS = 100

    fun dealHand(
        match: SpadesMatch,
        handNumber: Int = 0,
        teamScores: List<Int> = listOf(0, 0),
        teamBags: List<Int> = listOf(0, 0),
    ): SpadesState {
        require(handNumber >= 0) { "Hand number must not be negative: $handNumber" }
        val hands = List(SEAT_COUNT) { ArrayList<Card>(TRICKS_PER_HAND) }
        Deck.shuffled(SplitMix64(match.seed + handNumber.toLong())).forEachIndexed { index, card ->
            hands[index % SEAT_COUNT].add(card.withFaceUp(true))
        }
        val dealtHands = hands.map { it.toList() }
        val openingLeader = dealtHands.indexOfFirst { hand ->
            hand.any { it.suit == Suit.CLUBS && it.rank == 2 }
        }
        return SpadesState(
            match = match,
            hands = dealtHands,
            leader = openingLeader,
            turn = HUMAN_SEAT,
            teamScores = teamScores,
            teamBags = teamBags,
            handNumber = handNumber,
        )
    }

    fun legalActions(state: SpadesState): List<SpadesAction> {
        if (state.completedTricks == TRICKS_PER_HAND) return emptyList()
        if (state.bids.any { it == null }) return (0..TRICKS_PER_HAND).map { SpadesAction.Bid(it) }
        val hand = state.hands[state.turn]
        val currentTrick = state.currentTrick.takeIf { it.size < SEAT_COUNT }.orEmpty()
        val ledSuit = currentTrick.firstOrNull()?.card?.suit
        var legalCards = if (ledSuit == null) {
            hand
        } else {
            hand.filter { it.suit == ledSuit }.ifEmpty { hand }
        }
        if (ledSuit == null && state.completedTricks == 0 && currentTrick.isEmpty()) {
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

    fun scoreHandDetails(bids: List<Int?>, tricksWon: List<Int>): List<SpadesHandScore> {
        require(bids.size == SEAT_COUNT && bids.all { it != null && it in 0..TRICKS_PER_HAND })
        require(tricksWon.size == SEAT_COUNT && tricksWon.all { it >= 0 })
        return (0..1).map { team ->
            val teamSeats = bids.indices.filter { it % 2 == team }
            val nonNilSeats = teamSeats.filter { bids[it]!! > 0 }
            val nilSeats = teamSeats.filter { bids[it]!! == 0 }

            val contract = nonNilSeats.sumOf { bids[it]!! }
            val contractTricks = nonNilSeats.sumOf { tricksWon[it] }
            val (contractPoints, contractBags) = when {
                nonNilSeats.isEmpty() -> 0 to 0
                contractTricks >= contract -> {
                    val overtricks = contractTricks - contract
                    (contract * 10 + overtricks) to overtricks
                }
                else -> (-contract * 10) to 0
            }

            var nilPoints = 0
            var nilBags = 0
            for (seat in nilSeats) {
                if (tricksWon[seat] == 0) {
                    nilPoints += NIL_BONUS
                } else {
                    // Failed nil tricks do not satisfy the partner's bid; each counts as a bag.
                    nilPoints += -NIL_BONUS + tricksWon[seat]
                    nilBags += tricksWon[seat]
                }
            }
            SpadesHandScore(points = contractPoints + nilPoints, bags = contractBags + nilBags)
        }
    }

    fun scoreHand(bids: List<Int?>, tricksWon: List<Int>): List<Int> =
        scoreHandDetails(bids, tricksWon).map(SpadesHandScore::points)

    fun applyHandScores(
        currentScores: List<Int>,
        currentBags: List<Int>,
        bids: List<Int?>,
        tricksWon: List<Int>,
    ): SpadesMatchScoreResult {
        require(currentScores.size == 2 && currentBags.size == 2)
        require(currentBags.all { it in 0 until BAG_PENALTY_THRESHOLD })
        val handDetails = scoreHandDetails(bids, tricksWon)
        val nextScores = MutableList(2) { 0 }
        val nextBags = MutableList(2) { 0 }
        for (team in 0..1) {
            val totalBags = currentBags[team] + handDetails[team].bags
            val penalty = (totalBags / BAG_PENALTY_THRESHOLD) * BAG_PENALTY
            nextBags[team] = totalBags % BAG_PENALTY_THRESHOLD
            nextScores[team] = currentScores[team] + handDetails[team].points - penalty
        }
        return SpadesMatchScoreResult(nextScores, nextBags)
    }

    /**
     * Ends the match when a hand leaves unequal scores with a team at [TARGET_SCORE] or above,
     * or [LOSE_SCORE] or below; a tie continues with another deal under the same rule.
     */
    fun isMatchOver(teamScores: List<Int>): Boolean {
        require(teamScores.size == 2)
        if (teamScores[0] == teamScores[1]) return false
        return teamScores.any { it >= TARGET_SCORE || it <= LOSE_SCORE }
    }

    fun outcomeFor(state: SpadesState, playerId: Int): MatchOutcome {
        require(playerId in 0 until SEAT_COUNT)
        if (state.completedTricks < TRICKS_PER_HAND) return MatchOutcome.ONGOING
        val team = playerId % 2
        return when {
            state.teamScores[team] > state.teamScores[1 - team] -> MatchOutcome.WIN
            state.teamScores[team] < state.teamScores[1 - team] -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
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

        val updatedVoids = state.voidSuits.map { it.toMutableSet() }
        val currentTrick = state.currentTrick.takeIf { it.size < SEAT_COUNT }.orEmpty()
        val leadSuit = currentTrick.firstOrNull()?.card?.suit
        if (leadSuit != null && card.suit != leadSuit) {
            updatedVoids[state.turn].add(leadSuit)
        } else if (leadSuit == null && !state.spadesBroken && card.suit == Suit.SPADES) {
            // Leading a spade before spades break is only legal with an all-spades hand.
            Suit.entries.filter { it != Suit.SPADES }.forEach { updatedVoids[state.turn].add(it) }
        }
        val nextVoids = updatedVoids.map { it.toSet() }

        val trick = currentTrick + SpadesPlay(state.turn, card)
        val nextSpadesBroken = state.spadesBroken || card.suit == Suit.SPADES
        if (trick.size < SEAT_COUNT) {
            return state.copy(
                hands = hands,
                currentTrick = trick,
                turn = (state.turn + 1) % SEAT_COUNT,
                spadesBroken = nextSpadesBroken,
                voidSuits = nextVoids,
            )
        }
        val winner = trickWinner(trick)
        val won = state.tricksWon.toMutableList()
        won[winner]++
        val completed = state.completedTricks + 1
        if (completed < TRICKS_PER_HAND) {
            return state.copy(
                hands = hands,
                tricksWon = won,
                currentTrick = trick,
                leader = winner,
                turn = winner,
                completedTricks = completed,
                spadesBroken = nextSpadesBroken,
                voidSuits = nextVoids,
            )
        }
        val result = applyHandScores(state.teamScores, state.teamBags, state.bids, won)
        if (isMatchOver(result.teamScores)) {
            return state.copy(
                hands = hands,
                tricksWon = won,
                currentTrick = trick,
                leader = winner,
                turn = winner,
                completedTricks = completed,
                teamScores = result.teamScores,
                teamBags = result.teamBags,
                spadesBroken = nextSpadesBroken,
                voidSuits = nextVoids,
            )
        }
        return dealHand(
            match = state.match,
            handNumber = state.handNumber + 1,
            teamScores = result.teamScores,
            teamBags = result.teamBags,
        )
    }
}
