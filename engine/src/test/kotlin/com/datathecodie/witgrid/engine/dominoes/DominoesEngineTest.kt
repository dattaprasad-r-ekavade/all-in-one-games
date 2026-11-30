package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesEngineTest {
    @Test
    fun seededDealIsStableAndHasTwoSevenTileHandsAndFourteenInTheStock() {
        val match = DominoesEngine.newMatch(71L, Pack.HARD)
        val state = DominoesEngine.initialState(match)

        assertEquals(state, DominoesEngine.initialState(match))
        assertEquals(7, state.hands[0].size)
        assertEquals(7, state.hands[1].size)
        assertEquals(14, state.boneyard.size)
        assertEquals(28, (state.hands.flatten() + state.boneyard).size)
        assertEquals(listOf(0, 1), DominoesEngine.players(match).map { it.id })
        assertEquals(match, DominoesEngine.matchOf(state))
        assertEquals(MatchOutcome.ONGOING, DominoesEngine.outcome(state))
        assertTrue(checkNotNull(DominoesEngine.sideToMove(state)) in DominoesEngine.players(match))
        assertTrue(
            checkNotNull(DominoesEngine.computerAction(state, Pack.HARD)) in DominoesEngine.legalActions(state),
        )
        if (DominoesEngine.sideToMove(state)?.isHuman == true) {
            assertTrue(
                checkNotNull(DominoesEngine.hintAction(state)) in DominoesEngine.legalActions(state),
            )
        }
    }

    @Test
    fun openingPlaceOrientsTheChainAndRejectsAnIllegalAction() {
        val state = stateWithHands(
            human = listOf(DominoTile(2, 5), DominoTile(3, 3)),
            computer = listOf(DominoTile(0, 0)),
            turn = 0,
        )
        val next = DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT))

        assertEquals(listOf(DominoPlacement(DominoTile(2, 5), 2, 5)), next.chain)
        assertEquals(1, next.turn)
        assertNull(DominoesEngine.hintAction(next))
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(0, 0), DominoEnd.RIGHT))
        }
    }

    @Test
    fun drawsUntilPlayableAndCompletesASeededGame() {
        val state = stateWithHands(
            human = listOf(DominoTile(0, 0)),
            computer = listOf(DominoTile(1, 1)),
            chain = listOf(DominoPlacement(DominoTile(1, 4), 1, 4)),
            boneyard = listOf(DominoTile(0, 1)),
            turn = 0,
        )

        val afterDraw = DominoesEngine.applyAction(state, DominoesAction.Draw)
        assertEquals(0, afterDraw.turn)
        assertTrue(DominoesEngine.legalActions(afterDraw).any { it is DominoesAction.Place })

        var game = DominoesEngine.initialState(DominoesEngine.newMatch(29L, Pack.MEDIUM))
        for (action in 0 until 200) {
            if (DominoesEngine.outcome(game) != MatchOutcome.ONGOING) break
            game = DominoesEngine.applyAction(game, DominoesEngine.legalActions(game).first())
        }
        assertTrue(DominoesEngine.outcome(game) != MatchOutcome.ONGOING)
        assertNull(DominoesEngine.sideToMove(game))
        assertTrue(DominoesEngine.legalActions(game).isEmpty())
    }

    @Test
    fun playingTheLastTileWinsAndAFullTurnCanBeSavedAndRestored() {
        val state = stateWithHands(
            human = listOf(DominoTile(2, 4)),
            computer = listOf(DominoTile(0, 0)),
            chain = listOf(DominoPlacement(DominoTile(1, 2), 1, 2)),
            boneyard = emptyList(),
            turn = 0,
        )
        val won = DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 4), DominoEnd.RIGHT))
        val restored = DominoesEngine.decodeState(DominoesEngine.encodeState(won))

        assertEquals(MatchOutcome.WIN, DominoesEngine.outcome(restored))
        assertEquals(won, restored)
        assertEquals(DominoesEngine.encodeState(won).toList(), DominoesEngine.encodeState(restored).toList())
        assertNull(DominoesEngine.computerAction(restored, Pack.EXPERT))
        assertFalse(DominoesEngine.legalActions(restored).isNotEmpty())
    }

    @Test
    fun anyDoubleOutranksAnyMixedTileForTheOpeningLead() {
        assertEquals(
            1,
            DominoesEngine.openingSeat(listOf(listOf(DominoTile(5, 6)), listOf(DominoTile(0, 0)))),
        )
        assertEquals(
            0,
            DominoesEngine.openingSeat(listOf(listOf(DominoTile(6, 6)), listOf(DominoTile(5, 5)))),
        )
        assertEquals(
            1,
            DominoesEngine.openingSeat(listOf(listOf(DominoTile(1, 2)), listOf(DominoTile(5, 6)))),
        )
        assertEquals(
            0,
            DominoesEngine.openingSeat(listOf(listOf(DominoTile(6, 6)), listOf(DominoTile(6, 6)))),
        )
    }

    @Test
    fun blockedHandsScoreTheLowerPipCount() {
        assertEquals(MatchOutcome.WIN, DominoesEngine.outcome(blocked(DominoTile(4, 4), DominoTile(5, 5))))
        assertEquals(MatchOutcome.LOSS, DominoesEngine.outcome(blocked(DominoTile(6, 6), DominoTile(0, 0))))
        assertEquals(MatchOutcome.DRAW, DominoesEngine.outcome(blocked(DominoTile(3, 3), DominoTile(0, 6))))
    }

    @Test
    fun decodeRejectsAMissingTileAndAnEmptyHandWithoutAWinner() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(9L, Pack.EASY))
        val missing = state.copy(boneyard = state.boneyard.drop(1))
        assertThrows(IllegalArgumentException::class.java) { DominoesRules.validate(missing) }
        assertThrows(IllegalArgumentException::class.java) {
            DominoesCodec.decode(DominoesCodec.writeUnchecked(missing))
        }
        val emptied = state.copy(
            hands = listOf(emptyList(), state.hands[0] + state.hands[1]),
            boneyard = state.boneyard,
        )
        assertThrows(IllegalArgumentException::class.java) { DominoesRules.validate(emptied) }
        assertThrows(IllegalArgumentException::class.java) {
            DominoesCodec.decode(DominoesCodec.writeUnchecked(emptied))
        }
    }

    @Test
    fun decoderRejectsTruncatedAndForeignSaves() {
        val encoded = DominoesEngine.encodeState(DominoesEngine.initialState(DominoesEngine.newMatch(9L, Pack.EASY)))
        assertThrows(IllegalArgumentException::class.java) { DominoesEngine.decodeState(encoded.copyOf(5)) }
        assertThrows(IllegalArgumentException::class.java) { DominoesCodec.decode(encoded.copyOf().also { it[0] = 0 }) }
    }

    private fun blocked(human: DominoTile, computer: DominoTile): DominoesState = DominoesState(
        match = DominoesMatch(1L, Pack.EASY),
        hands = listOf(listOf(human), listOf(computer)),
        chain = listOf(DominoPlacement(DominoTile(1, 2), 1, 2)),
        boneyard = emptyList(),
        turn = 0,
    )

    private fun stateWithHands(
        human: List<DominoTile>,
        computer: List<DominoTile>,
        chain: List<DominoPlacement> = emptyList(),
        boneyard: List<DominoTile> = emptyList(),
        turn: Int,
    ): DominoesState {
        val used = human + computer + chain.map(DominoPlacement::tile) + boneyard
        val usedTiles = used.toSet()
        val remaining = DominoesRules.fullSet.filter { it !in usedTiles }
        return DominoesState(
            match = DominoesMatch(3L, Pack.EASY),
            hands = listOf(human, computer),
            chain = chain,
            boneyard = boneyard + remaining,
            turn = turn,
        ).also(DominoesRules::validate)
    }
}
