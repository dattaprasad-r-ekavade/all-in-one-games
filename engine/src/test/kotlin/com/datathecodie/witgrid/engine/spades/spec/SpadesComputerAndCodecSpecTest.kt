package com.datathecodie.witgrid.engine.spades.spec

import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.spades.SpadesAction
import com.datathecodie.witgrid.engine.spades.SpadesEngine
import com.datathecodie.witgrid.engine.spades.SpadesRules
import com.datathecodie.witgrid.engine.spades.SpadesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Seeded deals, computer moves, the human hint and the saved-state codec, from the SD3 card:
 * the computer never plays an illegal card, the same seed and state give the same computer move,
 * the same seed gives the same deal, and a saved position restores every hand, hidden ones included.
 */
class SpadesComputerAndCodecSpecTest {
    @Test
    fun seededDealIsRepeatableAndDiffersForAnotherSeed() {
        val first = SpadesEngine.initialState(SpadesEngine.newMatch(77L, Pack.HARD))
        val second = SpadesEngine.initialState(SpadesEngine.newMatch(77L, Pack.HARD))
        assertEquals(first, second)
        assertEquals(SpadesEngine.encodeState(first).toList(), SpadesEngine.encodeState(second).toList())

        assertEquals(4, first.hands.size)
        assertTrue(first.hands.all { it.size == 13 })
        assertEquals(52, first.hands.flatten().map { it.suit to it.rank }.toSet().size)

        val other = SpadesEngine.initialState(SpadesEngine.newMatch(78L, Pack.HARD))
        assertNotEquals(first.hands, other.hands)
    }

    @Test
    fun computerNeverPlaysAnIllegalCardInSeededHands() {
        for (seed in listOf(3L, 11L, 29L)) {
            var state = SpadesEngine.initialState(SpadesEngine.newMatch(seed, Pack.EASY))
            val computerSeatsThatActed = mutableSetOf<Int>()
            var steps = 0
            while (SpadesEngine.sideToMove(state) != null) {
                assertTrue(steps++ < 1_000, "A match must finish within 1,000 actions")
                val seat = requireNotNull(SpadesEngine.sideToMove(state))
                val legal = SpadesEngine.legalActions(state)
                val action: SpadesAction = if (seat.isHuman) {
                    legal.first()
                } else {
                    computerSeatsThatActed.add(seat.id)
                    val chosen = requireNotNull(SpadesEngine.computerAction(state, Pack.EASY))
                    assertTrue(chosen in legal, "Computer seat ${seat.id} chose an illegal action in seed $seed")
                    chosen
                }
                state = SpadesEngine.applyAction(state, action)
            }
            assertEquals(setOf(1, 2, 3), computerSeatsThatActed)
            assertEquals(13, state.completedTricks)
            assertTrue(SpadesRules.isMatchOver(state.teamScores))
            assertNotEquals(MatchOutcome.ONGOING, SpadesEngine.outcome(state))
            assertTrue(SpadesEngine.legalActions(state).isEmpty())
        }
    }

    @Test
    fun sameSeedAndSameStateGiveTheSameComputerMove() {
        var state = SpadesEngine.initialState(SpadesEngine.newMatch(13L, Pack.EASY))
        while (SpadesEngine.sideToMove(state)?.isHuman == true) {
            state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first())
        }
        val firstMove = SpadesEngine.computerAction(state, Pack.EASY)
        assertNotNull(firstMove)
        assertEquals(firstMove, SpadesEngine.computerAction(state, Pack.EASY))
        val restored = SpadesEngine.decodeState(SpadesEngine.encodeState(state))
        assertEquals(firstMove, SpadesEngine.computerAction(restored, Pack.EASY))
    }

    @Test
    fun hintOnTheHumanTurnIsLegalAndNoHintIsGivenOnAComputerTurn() {
        val opening = SpadesEngine.initialState(SpadesEngine.newMatch(21L, Pack.EASY))
        assertEquals(0, SpadesEngine.sideToMove(opening)?.id)
        val hint = SpadesEngine.hintAction(opening)
        assertNotNull(hint)
        assertTrue(requireNotNull(hint) in SpadesEngine.legalActions(opening))

        val computerTurn = SpadesEngine.applyAction(opening, SpadesAction.Bid(2))
        assertEquals(1, SpadesEngine.sideToMove(computerTurn)?.id)
        assertNull(SpadesEngine.hintAction(computerTurn))
    }

    @Test
    fun savedPositionRestoresEveryHandIncludingHiddenOnes() {
        val opening = SpadesEngine.initialState(SpadesEngine.newMatch(31L, Pack.EASY))
        assertEquals(opening, SpadesEngine.decodeState(SpadesEngine.encodeState(opening)))

        var state: SpadesState = opening
        repeat(4) { state = SpadesEngine.applyAction(state, SpadesAction.Bid(2)) }
        // Two plays in: a trick is in progress, and three seats still hold cards nobody else can see.
        repeat(2) { state = SpadesEngine.applyAction(state, SpadesEngine.legalActions(state).first()) }
        assertEquals(2, state.currentTrick.size)

        val bytes = SpadesEngine.encodeState(state)
        val restored = SpadesEngine.decodeState(bytes)
        assertEquals(state, restored)
        assertEquals(state.hands, restored.hands)
        assertEquals(state.currentTrick, restored.currentTrick)
        assertEquals(bytes.toList(), SpadesEngine.encodeState(restored).toList())
        assertEquals(state.hands.map { it.size }, restored.hands.map { it.size })

        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(bytes.copyOf(bytes.size - 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.decodeState(bytes.copyOf().apply { this[4] = 1 })
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.encodeState(
                opening.copy(
                    hands = listOf(
                        opening.hands[0].map { it.withFaceUp(false) },
                        opening.hands[1],
                        opening.hands[2],
                        opening.hands[3],
                    ),
                ),
            ).let(SpadesEngine::decodeState)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.encodeState(
                opening.copy(
                    hands = listOf(
                        opening.hands[0].drop(1) + opening.hands[1].first(),
                        opening.hands[1],
                        opening.hands[2],
                        opening.hands[3],
                    ),
                ),
            ).let(SpadesEngine::decodeState)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpadesEngine.encodeState(
                opening.copy(
                    hands = listOf(
                        opening.hands[0].drop(2),
                        opening.hands[1],
                        opening.hands[2].drop(1),
                        opening.hands[3].drop(1),
                    ),
                    bids = listOf(2, 3, 4, 4),
                    tricksWon = listOf(1, 0, 0, 0),
                    completedTricks = 1,
                ),
            ).let(SpadesEngine::decodeState)
        }
    }
}
