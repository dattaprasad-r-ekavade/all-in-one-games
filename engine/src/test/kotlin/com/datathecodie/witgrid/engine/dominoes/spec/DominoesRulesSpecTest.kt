package com.datathecodie.witgrid.engine.dominoes.spec

import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.dominoes.DominoEnd
import com.datathecodie.witgrid.engine.dominoes.DominoPlacement
import com.datathecodie.witgrid.engine.dominoes.DominoTile
import com.datathecodie.witgrid.engine.dominoes.DominoesAction
import com.datathecodie.witgrid.engine.dominoes.DominoesEngine
import com.datathecodie.witgrid.engine.dominoes.DominoesRules
import com.datathecodie.witgrid.engine.dominoes.DominoesState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesRulesSpecTest {
    @Test
    fun doubleSixSetHasTwentyEightDistinctTilesAllDealt() {
        val state = DominoesEngine.initialState(DominoesEngine.newMatch(5L, Pack.MEDIUM))
        // Built by hand: low 0 pairs with high 0 to 6 (7 tiles), low 1 with 1 to 6 (6 tiles), and so on down to 6|6.
        val expected = buildList {
            for (low in 0..6) {
                for (high in low..6) {
                    add(DominoTile(low, high))
                }
            }
        }
        val dealt = state.hands.flatten() + state.boneyard

        assertEquals(28, expected.size)
        assertEquals(28, dealt.size)
        assertEquals(28, dealt.toSet().size)
        assertEquals(expected.toSet(), dealt.toSet())
    }

    @Test
    fun anyTileMayOpenAnEmptyChain() {
        val state = fixtureState(
            human = listOf(DominoTile(2, 5), DominoTile(3, 3)),
            computer = listOf(DominoTile(0, 0)),
        )
        val opener = DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT)
        val legal = DominoesEngine.legalActions(state)
        assertTrue(legal.any { it is DominoesAction.Place && it.tile == DominoTile(2, 5) })

        val next = DominoesEngine.applyAction(state, legal.first { it is DominoesAction.Place && it.tile == DominoTile(2, 5) })

        // The opener's orientation is not fixed by the plan, so only the tile and its two pips are checked.
        assertEquals(listOf(DominoTile(2, 5)), next.chain.map { it.tile })
        assertEquals(setOf(2, 5), setOf(next.chain.single().leftPip, next.chain.single().rightPip))
        assertEquals(listOf(DominoTile(3, 3)), next.hands[HUMAN_SEAT])
        assertEquals(COMPUTER_SEAT, next.turn)
        assertTrue(opener.tile == DominoTile(2, 5))
    }

    @Test
    fun tileMatchesEitherPipOfTheEndItTouches() {
        // Chain 1|2: the left end shows 1 and the right end shows 2.
        val chain = singleTileChain(1, 2)

        // (0,2) touches the right end by its high pip; the matched 2 sits next to the old 2.
        val rightByHigh = playOn(chain, DominoTile(0, 2), DominoEnd.RIGHT)
        assertEquals(DominoPlacement(DominoTile(0, 2), 2, 0), rightByHigh.chain.last())

        // (2,5) touches the right end by its low pip; the new right end shows 5.
        val rightByLow = playOn(chain, DominoTile(2, 5), DominoEnd.RIGHT)
        assertEquals(DominoPlacement(DominoTile(2, 5), 2, 5), rightByLow.chain.last())

        // (0,1) touches the left end by its high pip; the new left end shows 0.
        val leftByHigh = playOn(chain, DominoTile(0, 1), DominoEnd.LEFT)
        assertEquals(DominoPlacement(DominoTile(0, 1), 0, 1), leftByHigh.chain.first())

        // (1,6) touches the left end by its low pip; the new left end shows 6.
        val leftByLow = playOn(chain, DominoTile(1, 6), DominoEnd.LEFT)
        assertEquals(DominoPlacement(DominoTile(1, 6), 6, 1), leftByLow.chain.first())

        // A double on the right end keeps the end at 2.
        val double = playOn(chain, DominoTile(2, 2), DominoEnd.RIGHT)
        assertEquals(DominoPlacement(DominoTile(2, 2), 2, 2), double.chain.last())
    }

    @Test
    fun tileThatMatchesNoPipOfAnEndCannotBePlacedThere() {
        val chain = singleTileChain(1, 2)
        val state = fixtureState(
            human = listOf(DominoTile(3, 4), DominoTile(0, 2), DominoTile(2, 5), DominoTile(4, 4)),
            computer = listOf(DominoTile(5, 5)),
            chain = chain,
        )

        // 3|4 matches neither end. 0|2 and 2|5 match only the right end (2), so LEFT (end 1) is wrong for them.
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(3, 4), DominoEnd.RIGHT))
        }
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(3, 4), DominoEnd.LEFT))
        }
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(0, 2), DominoEnd.LEFT))
        }
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 5), DominoEnd.LEFT))
        }
        assertFalse(DominoesAction.Place(DominoTile(3, 4), DominoEnd.RIGHT) in DominoesEngine.legalActions(state))
    }

    @Test
    fun placingATileTheSeatDoesNotHoldIsIllegal() {
        val state = fixtureState(human = listOf(DominoTile(0, 0)), chain = singleTileChain(1, 2))

        // 2|6 would fit the right end, but it sits in no hand here, so the move is illegal.
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 6), DominoEnd.RIGHT))
        }
    }

    @Test
    fun drawIsNotOfferedWhileATileFits() {
        val state = fixtureState(
            human = listOf(DominoTile(2, 5)),
            computer = listOf(DominoTile(5, 5)),
            chain = singleTileChain(1, 2),
            boneyard = listOf(DominoTile(0, 0)),
        )

        assertFalse(DominoesAction.Draw in DominoesEngine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Draw)
        }
    }

    @Test
    fun drawIsOfferedWhenNothingFitsAndTheBoneyardHasTiles() {
        // Chain 1|2 with hand 4|4 and boneyard 2|6: nothing fits, so the human must draw.
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(5, 5)),
            chain = singleTileChain(1, 2),
            boneyard = listOf(DominoTile(2, 6)),
        )

        assertTrue(DominoesAction.Draw in DominoesEngine.legalActions(state))
        val afterDraw = DominoesEngine.applyAction(state, DominoesAction.Draw)

        assertEquals(2, afterDraw.hands[HUMAN_SEAT].size)
        assertTrue(DominoTile(4, 4) in afterDraw.hands[HUMAN_SEAT])
        assertTrue(DominoTile(2, 6) in afterDraw.hands[HUMAN_SEAT])
        assertTrue(afterDraw.boneyard.isEmpty())
        assertEquals(state.chain, afterDraw.chain)
        // The drawn 2|6 fits the right end, so the same seat is still to play.
        assertEquals(HUMAN_SEAT, afterDraw.turn)
        assertTrue(DominoesAction.Place(DominoTile(2, 6), DominoEnd.RIGHT) in DominoesEngine.legalActions(afterDraw))
    }

    @Test
    fun drawIsRejectedWhenTheBoneyardIsEmpty() {
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(1, 6)),
            chain = singleTileChain(1, 2),
            boneyard = emptyList(),
        )

        assertFalse(DominoesAction.Draw in DominoesEngine.legalActions(state))
        assertThrows(IllegalArgumentException::class.java) {
            DominoesEngine.applyAction(state, DominoesAction.Draw)
        }
    }

    @Test
    fun emptyBoneyardSettlesTheTurnToTheSeatThatCanPlace() {
        // The human holds 4|4 against open ends 1 and 2, and the boneyard is empty, so the human
        // has no tile to place and no draw. The computer still holds 1|6, so the match is not blocked.
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(1, 6)),
            chain = singleTileChain(1, 2),
            boneyard = emptyList(),
        )

        assertEquals(COMPUTER_SEAT, DominoesEngine.sideToMove(state)?.id)
        assertEquals(
            listOf(DominoesAction.Place(DominoTile(1, 6), DominoEnd.LEFT)),
            DominoesEngine.legalActions(state),
        )
        assertEquals(MatchOutcome.ONGOING, DominoesEngine.outcome(state))
    }

    @Test
    fun playingTheLastTileEndsTheGameWithTheSeatThatWentOut() {
        val state = fixtureState(
            human = listOf(DominoTile(2, 5)),
            computer = listOf(DominoTile(0, 0)),
            chain = singleTileChain(1, 2),
        )

        val next = DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT))

        assertEquals(HUMAN_SEAT, next.winnerSeat)
        assertTrue(next.hands[HUMAN_SEAT].isEmpty())
        assertEquals(listOf(DominoTile(0, 0)), next.hands[COMPUTER_SEAT])
        assertNull(DominoesEngine.sideToMove(next))
        assertTrue(DominoesEngine.legalActions(next).isEmpty())
    }

    @Test
    fun blockedGameEndsWhenNobodyCanPlayAndTheBoneyardIsEmpty() {
        // Ends 1 and 2; human 4|4 and computer 5|5 match neither end. An empty boneyard means a block.
        // The plan does not say who wins a block (pip count is assumed in the lead's brief), so the winner is not checked.
        val state = fixtureState(
            human = listOf(DominoTile(4, 4)),
            computer = listOf(DominoTile(5, 5)),
            chain = singleTileChain(1, 2),
            boneyard = emptyList(),
        )

        assertTrue(DominoesEngine.outcome(state) != MatchOutcome.ONGOING)
        assertNull(DominoesEngine.sideToMove(state))
        assertTrue(DominoesEngine.legalActions(state).isEmpty())
    }

    @Test
    fun blockReachedAfterAMoveEndsTheGame() {
        // Human plays 2|5 on the right, leaving ends 1 and 5. Human keeps 3|3 and computer holds 4|4:
        // neither fits 1 or 5, and the boneyard is empty.
        val state = fixtureState(
            human = listOf(DominoTile(2, 5), DominoTile(3, 3)),
            computer = listOf(DominoTile(4, 4)),
            chain = singleTileChain(1, 2),
            boneyard = emptyList(),
        )

        val next = DominoesEngine.applyAction(state, DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT))

        assertTrue(DominoesEngine.outcome(next) != MatchOutcome.ONGOING)
        assertTrue(DominoesEngine.legalActions(next).isEmpty())
    }

    @Test
    fun savedPositionRestoresHiddenHandsAndBoneyard() {
        val start = DominoesEngine.initialState(DominoesEngine.newMatch(9L, Pack.HARD))
        assertEquals(start, DominoesEngine.decodeState(DominoesEngine.encodeState(start)))

        var midGame = start
        repeat(3) {
            midGame = DominoesEngine.applyAction(midGame, DominoesEngine.legalActions(midGame).first())
        }
        // The saved bytes must carry the hidden hands and the boneyard, not only the table.
        assertTrue(midGame.hands[COMPUTER_SEAT].isNotEmpty())
        assertTrue(midGame.boneyard.isNotEmpty())
        assertEquals(midGame, DominoesEngine.decodeState(DominoesEngine.encodeState(midGame)))
    }

    @Test
    fun savedFinishedPositionKeepsItsWinner() {
        val human = listOf(DominoTile(2, 5))
        val computer = listOf(DominoTile(0, 0))
        val chain = singleTileChain(1, 2)
        val used = human + computer + chain.map(DominoPlacement::tile)
        val finished = DominoesEngine.applyAction(
            fixtureState(
                human = human,
                computer = computer,
                chain = chain,
                boneyard = DominoesRules.fullSet.filter { it !in used.toSet() },
            ),
            DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT),
        )

        val restored = DominoesEngine.decodeState(DominoesEngine.encodeState(finished))

        assertEquals(finished, restored)
        assertEquals(HUMAN_SEAT, restored.winnerSeat)
        assertEquals(MatchOutcome.WIN, DominoesEngine.outcome(restored))
    }

    @Test
    fun malformedSaveDataIsRejected() {
        assertThrows(Exception::class.java) {
            DominoesEngine.decodeState(byteArrayOf(1, 2, 3))
        }
    }

    private fun playOn(
        chain: List<DominoPlacement>,
        tile: DominoTile,
        end: DominoEnd,
    ): DominoesState = DominoesEngine.applyAction(
        fixtureState(
            human = listOf(tile, DominoTile(4, 4)),
            computer = listOf(DominoTile(5, 5)),
            chain = chain,
        ),
        DominoesAction.Place(tile, end),
    )
}
