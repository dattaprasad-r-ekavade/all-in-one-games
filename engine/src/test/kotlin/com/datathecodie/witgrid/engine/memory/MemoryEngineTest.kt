package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MemoryEngineTest {
    private val engine = MemoryEngine
    private val puzzle = MemoryPuzzle(
        bankId = "memory-fixture",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 4,
        height = 4,
        seed = 0,
    )

    @Test
    fun seededLayoutContainsTwoOfEachSymbolAndIsRepeatable() {
        val symbols = MemoryRules.symbolsFor(puzzle)
        assertEquals(
            listOf(5, 2, 4, 7, 1, 7, 6, 0, 2, 6, 1, 4, 3, 5, 0, 3),
            symbols,
        )
        assertEquals((0..7).associateWith { 2 }, symbols.groupingBy { it }.eachCount())
        assertEquals(symbols, MemoryRules.symbolsFor(puzzle))
        assertNotEquals(symbols, MemoryRules.symbolsFor(puzzle.copy(seed = 1)))
    }

    @Test
    fun firstFlipAndMatchingPairRemainFaceUp() {
        val start = engine.initialState(puzzle)
        assertFalse(engine.isWon(puzzle, start))
        assertFalse(engine.isLost(puzzle, start))
        assertEquals(List(16) { false }, start.faceUp)
        assertEquals(0, start.flipCount)

        val oneUp = engine.applyAction(start, Flip(cell = 1))
        val pairFound = engine.applyAction(oneUp, Flip(cell = 8))
        assertTrue(pairFound.faceUp[1])
        assertTrue(pairFound.faceUp[8])
        assertTrue(pairFound.matched[1])
        assertTrue(pairFound.matched[8])
        assertEquals(2, pairFound.flipCount)
        assertFalse(engine.isWon(puzzle, pairFound))
        assertFalse(engine.isLost(puzzle, pairFound))
    }

    @Test
    fun mismatchStaysVisibleUntilNextFlipAndThenCloses() {
        val start = engine.initialState(puzzle)
        val mismatch = engine.applyAction(
            engine.applyAction(start, Flip(cell = 0)),
            Flip(cell = 1),
        )
        assertTrue(mismatch.faceUp[0])
        assertTrue(mismatch.faceUp[1])
        assertFalse(mismatch.matched[0])
        assertFalse(mismatch.matched[1])

        val next = engine.applyAction(mismatch, Flip(cell = 13))
        assertFalse(next.faceUp[0])
        assertFalse(next.faceUp[1])
        assertTrue(next.faceUp[13])
        assertEquals(3, next.flipCount)
    }

    @Test
    fun flipLimitLosesOnlyWhenDealIsNotAlreadyWon() {
        val limited = puzzle.copy(flipLimit = 2)
        val mismatch = engine.applyAction(
            engine.applyAction(engine.initialState(limited), Flip(cell = 0)),
            Flip(cell = 1),
        )
        assertTrue(engine.isLost(limited, mismatch))
        assertFalse(engine.isWon(limited, mismatch))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(mismatch, Flip(cell = 13))
        }

        val winLimit = puzzle.copy(flipLimit = 16)
        val won = MemoryRules.symbolsFor(winLimit)
            .withIndex()
            .groupBy({ it.value }, { it.index })
            .values
            .fold(engine.initialState(winLimit)) { state, pair ->
                engine.applyAction(engine.applyAction(state, Flip(pair[0])), Flip(pair[1]))
            }
        assertTrue(engine.isWon(winLimit, won))
        assertFalse(engine.isLost(winLimit, won))
    }

    @Test
    fun invalidFlipsAreRejected() {
        val start = engine.initialState(puzzle)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, Flip(cell = -1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, Flip(cell = 16))
        }
        val oneUp = engine.applyAction(start, Flip(cell = 1))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(oneUp, Flip(cell = 1))
        }
        val pairFound = engine.applyAction(oneUp, Flip(cell = 8))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(pairFound, Flip(cell = 1))
        }
    }

    @Test
    fun bankLineRoundTripsAndRejectsInvalidDimensionsAndSize() {
        val encoded = engine.encodePuzzle(puzzle)
        assertEquals("memory-fixture|16|4,4,0,-|EASY|d1", encoded)
        assertEquals(puzzle, engine.decodePuzzle(encoded))
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("memory-bad|15|4,4,0,-|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("memory-bad|20|5,5,0,-|EASY|d1")
        }
        val limited = puzzle.copy(flipLimit = 30)
        assertEquals(limited, engine.decodePuzzle(engine.encodePuzzle(limited)))
    }

    @Test
    fun stateCodecRoundTripsMismatchAndMatchedProgress() {
        val state = engine.applyAction(
            engine.applyAction(engine.initialState(puzzle), Flip(cell = 1)),
            Flip(cell = 8),
        )
        val restored = engine.decodeState(engine.encodeState(state))
        assertEquals(state, restored)

        val mismatch = engine.applyAction(
            engine.applyAction(engine.initialState(puzzle), Flip(cell = 0)),
            Flip(cell = 1),
        )
        assertEquals(mismatch, engine.decodeState(engine.encodeState(mismatch)))
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
    }

    @Test
    fun generatorIsRepeatableAndProducesTenHintSolvableDealsPerPack() {
        for (pack in Pack.values()) {
            val first = SplitMix64(1)
            val second = SplitMix64(1)
            repeat(10) {
                val puzzle = engine.generate(first, pack)
                assertEquals(puzzle, engine.generate(second, pack))
                var state = engine.initialState(puzzle)
                while (!engine.isWon(puzzle, state)) {
                    val hint = engine.hintAction(puzzle, state)
                    assertTrue(hint != null, "Expected a hint for $pack deal ${puzzle.bankId}")
                    state = engine.applyAction(state, requireNotNull(hint))
                }
                assertFalse(engine.isLost(puzzle, state))
                assertTrue(puzzle.flipLimit == null || state.flipCount <= puzzle.flipLimit)
            }
        }
    }

    @Test
    fun hintCompletesAnAlreadyStartedPairAndReturnsNullAtEnd() {
        var state = engine.applyAction(engine.initialState(puzzle), Flip(1))
        val hint = requireNotNull(engine.hintAction(puzzle, state))
        assertEquals(8, hint.cell)
        state = engine.applyAction(state, hint)
        assertEquals(Flip(0), engine.hintAction(puzzle, state))

        val won = MemoryRules.symbolsFor(puzzle)
            .withIndex()
            .groupBy({ it.value }, { it.index })
            .values
            .fold(engine.initialState(puzzle)) { current, pair ->
                engine.applyAction(engine.applyAction(current, Flip(pair[0])), Flip(pair[1]))
            }
        assertEquals(null, engine.hintAction(puzzle, won))
    }

    @Test
    fun hintChoosesFaceDownCardWhenTwoUnmatchedCardsAreVisible() {
        val mismatch = engine.applyAction(
            engine.applyAction(engine.initialState(puzzle), Flip(0)),
            Flip(1),
        )

        val hint = requireNotNull(engine.hintAction(puzzle, mismatch))

        assertFalse(mismatch.faceUp[hint.cell])
        assertFalse(mismatch.matched[hint.cell])
    }

    @Test
    fun continueAddsFiveFlipsAfterFailure() {
        val limited = puzzle.copy(flipLimit = 15)
        val pairs = MemoryRules.symbolsFor(limited)
            .withIndex()
            .groupBy({ it.value }, { it.index })
            .values
            .toList()
        val sevenPairsFound = pairs.dropLast(1).flatten().fold(engine.initialState(limited)) { state, cell ->
            engine.applyAction(state, Flip(cell))
        }
        val failed = engine.applyAction(sevenPairsFound, Flip(pairs.last().first()))
        assertTrue(engine.isLost(limited, failed))

        val continued = engine.applyContinue(failed)
        assertEquals(5, continued.extraFlips)
        assertEquals(limited, continued.puzzle)
        assertFalse(engine.isLost(limited, continued))
        assertEquals(15, continued.flipCount)
        assertEquals(Flip(pairs.last().last()), engine.hintAction(limited, continued))
        val won = engine.applyAction(continued, requireNotNull(engine.hintAction(limited, continued)))
        assertTrue(engine.isWon(limited, won))
        assertFalse(engine.isLost(limited, won))

        val restored = engine.decodeState(engine.encodeState(continued))
        assertEquals(continued, restored)
    }

    @Test
    fun multipleContinuesSurviveSaveAndRestore() {
        val limited = puzzle.copy(flipLimit = 4)
        val pairs = MemoryRules.symbolsFor(limited)
            .withIndex()
            .groupBy({ it.value }, { it.index })
            .values
            .toList()
        val firstFail = listOf(
            pairs[0].first(),
            pairs[1].first(),
            pairs[2].first(),
            pairs[3].first(),
        ).fold(engine.initialState(limited)) { state, cell ->
            engine.applyAction(state, Flip(cell))
        }
        assertTrue(engine.isLost(limited, firstFail))

        val continuedOnce = engine.decodeState(engine.encodeState(engine.applyContinue(firstFail)))
        assertEquals(5, continuedOnce.extraFlips)
        assertFalse(engine.isLost(limited, continuedOnce))

        val secondFail = listOf(
            pairs[4].first(),
            pairs[5].first(),
            pairs[6].first(),
            pairs[7].first(),
            pairs[0].first(),
        ).fold(continuedOnce) { state, cell ->
            engine.applyAction(state, Flip(cell))
        }
        assertTrue(engine.isLost(limited, secondFail))

        val continuedTwice = engine.decodeState(engine.encodeState(engine.applyContinue(secondFail)))
        assertEquals(10, continuedTwice.extraFlips)
        assertFalse(engine.isLost(limited, continuedTwice))
        assertEquals(9, continuedTwice.flipCount)
    }
}
