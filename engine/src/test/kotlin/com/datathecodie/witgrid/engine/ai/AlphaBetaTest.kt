package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AlphaBetaTest {
    @Test
    fun expertWinsEveryWinningPileAgainstEveryLegalReplyFromEitherSeat() {
        for (stones in (1..14).filter { it % 3 != 0 }) {
            val pile = NimPile(42, Pack.EXPERT, stones)
            for (expert in NimMatch.players(pile)) {
                fun verifyWin(state: NimPosition) {
                    val turn = NimMatch.sideToMove(state)
                    when (turn) {
                        null -> assertEquals(MatchOutcome.WIN, NimMatch.outcomeFor(state, expert))
                        expert -> {
                            val action = checkNotNull(NimMatch.computerAction(state, Pack.EXPERT))
                            assertEquals(state.remaining % 3, action)
                            verifyWin(NimMatch.applyAction(state, action))
                        }
                        else -> NimMatch.legalActions(state).forEach { action ->
                            verifyWin(NimMatch.applyAction(state, action))
                        }
                    }
                }
                verifyWin(NimMatch.initialState(pile).copy(turn = expert))
            }
        }
    }

    @Test
    fun incompleteDepthKeepsPreviousChoiceAndEverySuccessorCountsAgainstTheBudget() {
        var visited = 0
        val counted = object : MatchEngine<NimPile, NimPosition, Int> by NimMatch {
            override fun applyAction(state: NimPosition, action: Int): NimPosition {
                visited++
                return NimMatch.applyAction(state, action)
            }
        }
        val search = AlphaBeta(counted, evaluate = { state, _ -> state.remaining })
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 5))

        assertEquals(1, search.chooseAction(initial, AiStrength(2, 0), 0))
        assertEquals(2, visited)
        visited = 0
        assertEquals(1, search.chooseAction(initial, AiStrength(4, 0), 0))
        assertEquals(4, visited)
        assertEquals(2, search.chooseAction(initial, AiStrength.forPack(Pack.EXPERT), 0))
    }

    @Test
    fun appliesGameMoveOrderingEvenWhenOnlyOneNodeFits() {
        val search = AlphaBeta(NimMatch, evaluate = { _, _ -> 0 }, movePriority = { _, action -> action })
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 5))
        assertEquals(2, search.chooseAction(initial, AiStrength(1, 0), 0))
    }

    @Test
    fun consecutiveTurnsKeepTheSameMaximisingPlayer() {
        val extraTurn = object : MatchEngine<NimPile, NimPosition, Int> by NimMatch {
            override fun applyAction(state: NimPosition, action: Int): NimPosition {
                val next = NimMatch.applyAction(state, action)
                return if (state.remaining == 3 && action == 1) next.copy(turn = state.turn) else next
            }
        }
        val search = AlphaBeta(extraTurn, evaluate = { _, _ -> 0 })
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 3))
        assertEquals(1, search.chooseAction(initial, AiStrength.forPack(Pack.EXPERT), 0))
    }

    @Test
    fun terminalWinBeatsMaximumHeuristicAndWeakerChoiceNeverSelectsATie() {
        val search = AlphaBeta(NimMatch, evaluate = { _, _ -> Int.MAX_VALUE })
        val initial = NimMatch.initialState(NimPile(0, Pack.EXPERT, 2))
        assertEquals(2, search.chooseAction(initial, AiStrength(2, 0), 0))
        assertEquals(1, search.chooseAction(initial, AiStrength(2, 100), 0))
        assertNull(search.chooseAction(NimMatch.applyAction(initial, 2), AiStrength(2, 0), 0))

        val equal = AlphaBeta(NimMatch, evaluate = { _, _ -> 0 })
        val bigger = NimMatch.initialState(NimPile(0, Pack.EXPERT, 5))
        assertEquals(1, equal.chooseAction(bigger, AiStrength(2, 100), 0))
    }

    @Test
    fun easyPrefersAWinInOnePlyToAWinInThreePly() {
        val distanceEngine = object : MatchEngine<NimPile, NimPosition, Int> by NimMatch {
            override fun legalActions(state: NimPosition): List<Int> = when (state.remaining) {
                3 -> listOf(1, 3)
                2, 1 -> listOf(1)
                else -> emptyList()
            }

            override fun applyAction(state: NimPosition, action: Int): NimPosition {
                require(action in legalActions(state))
                return if (state.remaining == 3) {
                    val opponent = NimMatch.players(state.pile).last()
                    if (action == 1) state.copy(remaining = 0, turn = opponent)
                    else state.copy(remaining = 2, turn = opponent)
                } else {
                    NimMatch.applyAction(state, action)
                }
            }
        }
        val search = AlphaBeta(distanceEngine, evaluate = { _, _ -> 0 })
        val initial = NimMatch.initialState(NimPile(42, Pack.EASY, 3))
        val seed = initial.pile.seed xor (initial.pile.stones - initial.remaining).toLong()

        assertEquals(
            1,
            search.chooseAction(
                initial,
                AiStrength(nodeBudget = 32, weakerMovePercent = 0),
                seed,
            ),
        )
    }
}
