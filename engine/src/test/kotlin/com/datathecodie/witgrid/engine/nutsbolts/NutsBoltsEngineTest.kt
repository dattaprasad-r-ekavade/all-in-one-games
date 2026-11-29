package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NutsBoltsEngineTest {
    private val engine = NutsBoltsEngine
    private val easyCapacity = NutsBoltsRules.capacityFor(Pack.EASY)

    private val easyFixture = NutsBoltsPuzzle(
        bankId = "nb-fixture-4",
        pack = Pack.EASY,
        difficulty = "d1",
        initialBolts = listOf(
            listOf(1, 1, 2, 2),
            listOf(2, 2, 3, 3),
            listOf(3, 3, 1, 1),
            emptyList(),
        ),
    )

    @Test
    fun engineIdIsNutsBolts() {
        assertEquals("nutsbolts", engine.id)
    }

    @Test
    fun packBoltCountsAndCapacities() {
        assertEquals(4, NutsBoltsCodec.expectedBoltCount(Pack.EASY))
        assertEquals(6, NutsBoltsCodec.expectedBoltCount(Pack.MEDIUM))
        assertEquals(8, NutsBoltsCodec.expectedBoltCount(Pack.HARD))
        assertEquals(10, NutsBoltsCodec.expectedBoltCount(Pack.EXPERT))

        assertEquals(4, NutsBoltsRules.capacityFor(Pack.EASY))
        assertEquals(4, NutsBoltsRules.capacityFor(Pack.MEDIUM))
        assertEquals(5, NutsBoltsRules.capacityFor(Pack.HARD))
        assertEquals(5, NutsBoltsRules.capacityFor(Pack.EXPERT))
    }

    @Test
    fun initialDealIsNotLost() {
        val puzzle = engine.decodePuzzle(engine.encodePuzzle(easyFixture))
        val start = engine.initialState(puzzle)
        assertFalse(engine.isLost(puzzle, start))
        assertFalse(engine.isWon(puzzle, start))
        assertEquals(0, start.moveCount)
        assertEquals(easyFixture.initialBolts, start.bolts)
    }

    @Test
    fun movesToWin() {
        val start = engine.initialState(easyFixture)
        val sequence = listOf(
            NutsBoltsAction(2, 3),
            NutsBoltsAction(1, 2),
            NutsBoltsAction(0, 1),
            NutsBoltsAction(0, 3),
        )
        val won = sequence.fold(start) { state, action -> engine.applyAction(state, action) }
        assertTrue(engine.isWon(easyFixture, won))
        assertFalse(engine.isLost(easyFixture, won))
        assertEquals(
            listOf(
                emptyList(),
                listOf(2, 2, 2, 2),
                listOf(3, 3, 3, 3),
                listOf(1, 1, 1, 1),
            ),
            won.bolts,
        )
    }

    @Test
    fun winAllowsASingleColourThatDoesNotFillTheBolt() {
        val puzzle = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 1, 1, 1),
                listOf(2, 2),
                emptyList(),
                emptyList(),
            ),
        )
        val start = engine.initialState(puzzle)
        assertTrue(engine.isWon(puzzle, start))
        assertFalse(engine.isLost(puzzle, start))
        assertTrue(NutsBoltsRules.isBoltSorted(puzzle.initialBolts[1], easyCapacity))
    }

    @Test
    fun illegalMoveThrows() {
        val start = engine.initialState(easyFixture)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(0, 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(3, 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(0, 4))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(-1, 3))
        }
    }

    @Test
    fun moveOntoMismatchedNonEmptyDestThrows() {
        val start = engine.initialState(easyFixture)
        val afterEmptyDest = engine.applyAction(start, NutsBoltsAction(2, 3))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(afterEmptyDest, NutsBoltsAction(0, 3))
        }
    }

    @Test
    fun moveOntoFullDestThrowsEvenWhenColoursMatch() {
        val puzzle = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 1, 1, 1),
                listOf(1),
                listOf(2, 2, 2),
                emptyList(),
            ),
        )
        val start = engine.initialState(puzzle)
        assertFalse(NutsBoltsRules.isMoveLegal(start.bolts, from = 1, to = 0, easyCapacity))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(1, 0))
        }
    }

    @Test
    fun stuckPositionIsLostAfterMove() {
        val stuckBolts = listOf(
            listOf(1, 2, 3, 4),
            listOf(2, 3, 4, 1),
            listOf(3, 4, 1, 2),
            listOf(4, 1, 2, 3),
        )
        val puzzle = easyFixture.copy(initialBolts = stuckBolts)
        val deal = NutsBoltsState(puzzle, stuckBolts, moveCount = 0)
        assertFalse(engine.isLost(puzzle, deal))

        val state = NutsBoltsState(puzzle, stuckBolts, moveCount = 1)
        assertTrue(engine.isLost(puzzle, state))
        assertFalse(engine.isWon(puzzle, state))
        assertTrue(NutsBoltsRules.legalMoves(stuckBolts, easyCapacity).isEmpty())
    }

    @Test
    fun deadlockReachedThroughApplyAction() {
        val dealBolts = listOf(
            listOf(1, 2, 4, 5),
            listOf(2, 3, 5, 1),
            listOf(4, 5, 3, 2),
            listOf(4, 5, 2),
        )
        val puzzle = easyFixture.copy(initialBolts = dealBolts)
        val start = engine.initialState(puzzle)
        assertEquals(0, start.moveCount)
        assertFalse(engine.isLost(puzzle, start))
        assertFalse(engine.isWon(puzzle, start))

        val legalMoves = NutsBoltsRules.legalMoves(start.bolts, easyCapacity)
        assertEquals(1, legalMoves.size)
        assertEquals(NutsBoltsAction(2, 3), legalMoves.single())

        val deadlocked = engine.applyAction(start, NutsBoltsAction(2, 3))
        assertEquals(1, deadlocked.moveCount)
        assertTrue(engine.isLost(puzzle, deadlocked))
        assertFalse(engine.isWon(puzzle, deadlocked))
        assertTrue(NutsBoltsRules.legalMoves(deadlocked.bolts, easyCapacity).isEmpty())
    }

    @Test
    fun continueAddsBoltAndClearsLoss() {
        val puzzle = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 2, 4, 5),
                listOf(2, 3, 5, 1),
                listOf(4, 5, 3, 2),
                listOf(4, 5, 2),
            ),
        )
        val lost = engine.applyAction(engine.initialState(puzzle), NutsBoltsAction(2, 3))
        assertTrue(engine.isLost(puzzle, lost))

        val continued = engine.applyContinue(lost)
        assertEquals(5, continued.bolts.size)
        assertTrue(continued.bolts.last().isEmpty())
        assertEquals(lost.bolts, continued.bolts.dropLast(1))
        assertEquals(0, continued.moveCount)
        assertFalse(engine.isLost(puzzle, continued))
        assertFalse(engine.isWon(puzzle, continued))
        assertTrue(NutsBoltsRules.legalMoves(continued.bolts, easyCapacity).isNotEmpty())
    }

    @Test
    fun continueThrowsWhenNotLost() {
        val start = engine.initialState(easyFixture)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyContinue(start)
        }
    }

    @Test
    fun bankLineRoundTrips() {
        val encoded = engine.encodePuzzle(easyFixture)
        val puzzle = engine.decodePuzzle(encoded)
        assertEquals(easyFixture, puzzle)
        assertEquals("nb-fixture-4|4|1122/2233/3311/....|EASY|d1", encoded)
    }

    @Test
    fun payloadRoundTrips() {
        val payload = NutsBoltsCodec.encodePayload(easyFixture.initialBolts, easyCapacity)
        assertEquals("1122/2233/3311/....", payload)
        assertEquals(
            easyFixture.initialBolts,
            NutsBoltsCodec.decodePayload(payload, expectedBolts = 4, capacity = easyCapacity),
        )
    }

    @Test
    fun malformedBankLineThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("only-three|fields|here")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("nb-bad|4|1122/2233/3311|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("nb-bad|6|1122/2233/3311/....|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("nb-bad|4|11.2/2233/3311/....|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("nb-bad|4|1122/2233/3311/.....|EASY|d1")
        }
    }

    @Test
    fun encodeRejectsBoltOverCapacity() {
        val over = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 1, 1, 1, 1),
                listOf(2, 2, 2, 2),
                emptyList(),
                emptyList(),
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            engine.encodePuzzle(over)
        }
    }

    @Test
    fun stateCodecRoundTrips() {
        val mid = engine.applyAction(engine.initialState(easyFixture), NutsBoltsAction(2, 3))
        val restored = engine.decodeState(engine.encodeState(mid))
        assertEquals(mid, restored)
    }

    @Test
    fun stateCodecRoundTripsAfterContinue() {
        val puzzle = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 2, 4, 5),
                listOf(2, 3, 5, 1),
                listOf(4, 5, 3, 2),
                listOf(4, 5, 2),
            ),
        )
        val continued = engine.applyContinue(
            engine.applyAction(engine.initialState(puzzle), NutsBoltsAction(2, 3)),
        )
        val restored = engine.decodeState(engine.encodeState(continued))
        assertEquals(continued, restored)
        assertEquals(5, restored.bolts.size)
    }

    @Test
    fun malformedStateThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
    }

    @Test
    fun topRunThatOnlyPartlyFits() {
        val bolts = listOf(
            listOf(1, 2, 2, 2),
            listOf(3, 2, 2),
            emptyList<Int>(),
            emptyList<Int>(),
        )
        val puzzle = easyFixture.copy(initialBolts = bolts)
        val start = engine.initialState(puzzle)

        assertEquals(2, NutsBoltsRules.topColour(bolts[0]))
        assertEquals(3, NutsBoltsRules.topRunLength(bolts[0]))
        assertEquals(1, NutsBoltsRules.freeSpace(bolts[1], easyCapacity))
        assertEquals(1, NutsBoltsRules.moveUnits(bolts, 0, 1, easyCapacity))

        val afterMove = engine.applyAction(start, NutsBoltsAction(0, 1))
        assertEquals(listOf(1, 2, 2), afterMove.bolts[0])
        assertEquals(listOf(3, 2, 2, 2), afterMove.bolts[1])
    }

    @Test
    fun topColourOfEmptyBoltIsNull() {
        assertNull(NutsBoltsRules.topColour(emptyList()))
        assertEquals(0, NutsBoltsRules.topRunLength(emptyList()))
        assertEquals(easyCapacity, NutsBoltsRules.freeSpace(emptyList(), easyCapacity))
    }

    @Test
    fun mediumPackRoundTripsSixBoltsOfCapacityFour() {
        val puzzle = NutsBoltsPuzzle(
            bankId = "nb-medium-6",
            pack = Pack.MEDIUM,
            difficulty = "d2",
            initialBolts = listOf(
                listOf(1, 1, 2, 2),
                listOf(2, 2, 3, 3),
                listOf(3, 3, 1, 1),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
        )
        val restored = engine.decodePuzzle(engine.encodePuzzle(puzzle))
        assertEquals(puzzle, restored)
        assertEquals(6, restored.initialBolts.size)
        assertTrue(restored.initialBolts.all { it.size <= 4 })
    }

    @Test
    fun hardPackRoundTripsEightBoltsOfCapacityFive() {
        val puzzle = NutsBoltsPuzzle(
            bankId = "nb-hard-8",
            pack = Pack.HARD,
            difficulty = "d3",
            initialBolts = listOf(
                listOf(1, 1, 1, 2, 2),
                listOf(2, 2, 2, 3, 3),
                listOf(3, 3, 3, 1, 1),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList(),
            ),
        )
        val encoded = engine.encodePuzzle(puzzle)
        assertTrue(encoded.contains("11122/22233/33311/...../...../...../...../....."))
        val restored = engine.decodePuzzle(encoded)
        assertEquals(puzzle, restored)
        assertEquals(8, restored.initialBolts.size)
        assertEquals(5, NutsBoltsRules.capacityFor(restored.pack))
    }

    @Test
    fun expertCapacityFivePartialRunFits() {
        val empty = emptyList<Int>()
        val puzzle = NutsBoltsPuzzle(
            bankId = "nb-expert-10",
            pack = Pack.EXPERT,
            difficulty = "d4",
            initialBolts = listOf(
                listOf(1, 1, 1, 1),
                listOf(2, 1, 1, 1),
                empty,
                empty,
                empty,
                empty,
                empty,
                empty,
                empty,
                empty,
            ),
        )
        val capacity = NutsBoltsRules.capacityFor(Pack.EXPERT)
        val start = engine.initialState(puzzle)
        assertEquals(5, capacity)
        assertEquals(1, NutsBoltsRules.freeSpace(start.bolts[0], capacity))
        assertEquals(3, NutsBoltsRules.topRunLength(start.bolts[1]))
        assertEquals(1, NutsBoltsRules.moveUnits(start.bolts, from = 1, to = 0, capacity))

        val after = engine.applyAction(start, NutsBoltsAction(1, 0))
        assertEquals(listOf(1, 1, 1, 1, 1), after.bolts[0])
        assertEquals(listOf(2, 1, 1), after.bolts[1])
        assertTrue(NutsBoltsRules.isBoltSorted(after.bolts[0], capacity))
        assertFalse(engine.isWon(puzzle, after))
    }

    @Test
    fun expertFullBoltOfFiveIsLegalAndRoundTrips() {
        val empty = emptyList<Int>()
        val puzzle = NutsBoltsPuzzle(
            bankId = "nb-expert-full",
            pack = Pack.EXPERT,
            difficulty = "d4",
            initialBolts = listOf(
                listOf(1, 1, 1, 1, 1),
                listOf(2, 2, 2, 2, 2),
                empty,
                empty,
                empty,
                empty,
                empty,
                empty,
                empty,
                empty,
            ),
        )
        val start = engine.initialState(engine.decodePuzzle(engine.encodePuzzle(puzzle)))
        assertTrue(engine.isWon(puzzle, start))
        assertEquals(puzzle, engine.decodePuzzle(engine.encodePuzzle(puzzle)))
    }

    @Test
    fun hintActionAndGenerateThrowUntilNb2() {
        val start = engine.initialState(easyFixture)
        assertThrows(UnsupportedOperationException::class.java) {
            engine.hintAction(easyFixture, start)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            engine.generate(SplitMix64(1), Pack.EASY)
        }
    }
}
