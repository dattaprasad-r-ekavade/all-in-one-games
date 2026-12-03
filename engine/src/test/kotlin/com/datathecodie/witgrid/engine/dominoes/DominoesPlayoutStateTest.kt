package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesPlayoutStateTest {
    @Test
    fun tileTableMapsAllTwentyEightTilesUniquely() {
        assertEquals(DominoesTileTable.TILE_COUNT, DominoesRules.fullSet.size)
        for ((expectedId, tile) in DominoesRules.fullSet.withIndex()) {
            assertEquals(expectedId, DominoesTileTable.tileId(tile))
            assertEquals(tile.low, DominoesTileTable.tileLow[expectedId])
            assertEquals(tile.high, DominoesTileTable.tileHigh[expectedId])
            assertEquals(tile.pipCount, DominoesTileTable.tilePips[expectedId])
        }

        var combinedMask = 0
        for (pip in 0 until DominoesTileTable.PIP_VALUE_COUNT) {
            val mask = DominoesTileTable.pipMask[pip]
            assertEquals(7, mask.countOneBits())
            combinedMask = combinedMask or mask
        }
        assertEquals(DominoesTileTable.ALL_TILES_MASK, combinedMask)
        assertEquals(DominoesTileTable.ACTION_DRAW, DominoesTileTable.encodeAction(DominoesAction.Draw))

        val tile = DominoTile(2, 5)
        val tileId = DominoesTileTable.tileId(tile)
        assertEquals(
            (tileId shl 1) or DominoesTileTable.END_LEFT,
            DominoesTileTable.encodeAction(DominoesAction.Place(tile, DominoEnd.LEFT)),
        )
        assertEquals(
            (tileId shl 1) or DominoesTileTable.END_RIGHT,
            DominoesTileTable.encodeAction(DominoesAction.Place(tile, DominoEnd.RIGHT)),
        )
    }

    @Test
    fun playoutStateUpdatesEndsPipsAndWinnerOnPlace() {
        val state = createPlayoutState(
            hand0 = listOf(DominoTile(2, 5), DominoTile(5, 5)),
            hand1 = listOf(DominoTile(1, 2)),
            boneyard = emptyList(),
            turn = 0,
        )

        state.applyEncodedAction(DominoesTileTable.encodeAction(DominoesAction.Place(DominoTile(2, 5), DominoEnd.RIGHT)))
        assertFalse(state.chainEmpty)
        assertEquals(2, state.leftPip)
        assertEquals(5, state.rightPip)
        assertEquals(1, state.handCounts[0])
        assertEquals(10, state.handPips[0])
        assertEquals(1, state.turn)
        assertFalse(state.isTerminal())

        state.applyEncodedAction(DominoesTileTable.encodeAction(DominoesAction.Place(DominoTile(1, 2), DominoEnd.LEFT)))
        assertEquals(1, state.leftPip)
        assertEquals(5, state.rightPip)
        assertEquals(0, state.handCounts[1])
        assertEquals(1, state.winnerSeat)
        assertTrue(state.isTerminal())
        assertEquals(100, state.terminalScore(1))
        assertEquals(-100, state.terminalScore(0))
    }

    @Test
    fun playoutStateDrawsAutoPassesAndScoresBlockedPositions() {
        val drawState = createPlayoutState(
            hand0 = listOf(DominoTile(4, 4)),
            hand1 = listOf(DominoTile(1, 5)),
            boneyard = listOf(DominoTile(3, 6)),
            chainEmpty = false,
            leftPip = 1,
            rightPip = 2,
            turn = 0,
        )

        drawState.applyEncodedAction(DominoesTileTable.ACTION_DRAW)
        assertEquals(2, drawState.handCounts[0])
        assertEquals(17, drawState.handPips[0])
        assertEquals(0, drawState.boneyardCount)
        assertEquals(1, drawState.boneyardHead)
        assertEquals(1, drawState.turn)
        assertFalse(drawState.isTerminal())

        val blockedWin = createPlayoutState(
            hand0 = listOf(DominoTile(3, 3)),
            hand1 = listOf(DominoTile(4, 4)),
            boneyard = emptyList(),
            chainEmpty = false,
            leftPip = 1,
            rightPip = 2,
            turn = 0,
        )
        assertTrue(blockedWin.isTerminal())
        assertEquals(100, blockedWin.terminalScore(0))
        assertEquals(-100, blockedWin.terminalScore(1))

        val blockedDraw = createPlayoutState(
            hand0 = listOf(DominoTile(3, 3)),
            hand1 = listOf(DominoTile(0, 6)),
            boneyard = emptyList(),
            chainEmpty = false,
            leftPip = 1,
            rightPip = 2,
            turn = 0,
        )
        assertTrue(blockedDraw.isTerminal())
        assertEquals(0, blockedDraw.terminalScore(0))
        assertEquals(0, blockedDraw.terminalScore(1))
    }

    @Test
    fun estimateCountsTileMatchingBothEndsOnce() {
        val state = createPlayoutState(
            hand0 = listOf(DominoTile(1, 2)),
            hand1 = listOf(DominoTile(4, 4), DominoTile(5, 5)),
            boneyard = emptyList(),
            chainEmpty = false,
            leftPip = 1,
            rightPip = 2,
            turn = 0,
        )

        // (18 - 3) * 2 + (2 - 1) * 5 + (1 - 0) * 3 = 38
        assertEquals(38, state.estimate(0))
        assertEquals(-38, state.estimate(1))
    }

    @Test
    fun chooseRandomActionDrawConsumesOneSample() {
        val state = createPlayoutState(
            hand0 = listOf(DominoTile(4, 4)),
            hand1 = listOf(DominoTile(5, 5)),
            boneyard = listOf(DominoTile(0, 0)),
            chainEmpty = false,
            leftPip = 1,
            rightPip = 2,
            turn = 0,
        )
        val actualRng = SplitMix64(123L)
        val expectedRng = SplitMix64(123L)
        expectedRng.nextInt(1)

        val chosen = state.chooseRandomAction(actualRng, IntArray(DominoesTileTable.MAX_LEGAL_ACTIONS))

        assertEquals(DominoesTileTable.ACTION_DRAW, chosen)
        assertEquals(expectedRng.nextLong(), actualRng.nextLong())
    }

    private fun createPlayoutState(
        hand0: List<DominoTile>,
        hand1: List<DominoTile>,
        boneyard: List<DominoTile>,
        chainEmpty: Boolean = true,
        leftPip: Int = 0,
        rightPip: Int = 0,
        turn: Int,
    ): DominoesPlayoutState = DominoesPlayoutState().apply {
        setHand(0, hand0)
        setHand(1, hand1)
        boneyardOrder = IntArray(boneyard.size) { index -> DominoesTileTable.tileId(boneyard[index]) }
        boneyardHead = 0
        boneyardCount = boneyard.size
        this.chainEmpty = chainEmpty
        this.leftPip = leftPip
        this.rightPip = rightPip
        this.turn = turn
        this.winnerSeat = DominoesPlayoutState.NO_WINNER
    }

    private fun DominoesPlayoutState.setHand(seat: Int, tiles: List<DominoTile>) {
        var mask = 0
        var pips = 0
        val order = handOrders[seat]
        for ((index, tile) in tiles.withIndex()) {
            val id = DominoesTileTable.tileId(tile)
            order[index] = id
            mask = mask or (1 shl id)
            pips += DominoesTileTable.tilePips[id]
        }
        handMasks[seat] = mask
        handCounts[seat] = tiles.size
        handPips[seat] = pips
    }
}
