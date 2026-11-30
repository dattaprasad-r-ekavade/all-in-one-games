package com.datathecodie.witgrid.engine.memory.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemoryRules
import com.datathecodie.witgrid.engine.memory.MemoryState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Spec tests for Memory Pairs (plan 17.3). Fixtures are hand-made 4x4 deals; the
// pairs are read from the seeded layout so each test states the rule it checks.
class MemoryPairsSpecTest {
    private val engine = MemoryEngine
    private val puzzle = MemoryPuzzle(
        bankId = "memory-spec",
        pack = Pack.EASY,
        difficulty = "d1",
        width = 4,
        height = 4,
        seed = 0,
    )

    private fun pairsOf(deal: MemoryPuzzle): List<List<Int>> =
        MemoryRules.symbolsFor(deal).withIndex()
            .groupBy({ it.value }, { it.index })
            .values
            .toList()

    private fun mateOf(deal: MemoryPuzzle, cell: Int): Int {
        val symbols = MemoryRules.symbolsFor(deal)
        return symbols.indices.first { it != cell && symbols[it] == symbols[cell] }
    }

    private fun nonMateOf(deal: MemoryPuzzle, cell: Int): Int {
        val symbols = MemoryRules.symbolsFor(deal)
        return symbols.indices.first { symbols[it] != symbols[cell] }
    }

    private fun flipCells(state: MemoryState, cells: List<Int>): MemoryState =
        cells.fold(state) { current, cell -> engine.applyAction(current, Flip(cell = cell)) }

    @Test
    fun flippingOneCardShowsOnlyThatCard() {
        val state = engine.applyAction(engine.initialState(puzzle), Flip(cell = 0))
        assertTrue(state.faceUp[0])
        assertEquals(1, state.faceUp.count { it })
        assertEquals(0, state.matched.count { it })
        assertEquals(1, state.flipCount)
        assertFalse(engine.isWon(puzzle, state))
        assertFalse(engine.isLost(puzzle, state))
    }

    @Test
    fun flippingMatchingSecondCardKeepsBothFaceUpAsPair() {
        // Cell 0 and its mate hold the same symbol, so the pair stays face up.
        val mate = mateOf(puzzle, 0)
        val state = flipCells(engine.initialState(puzzle), listOf(0, mate))
        assertTrue(state.faceUp[0])
        assertTrue(state.faceUp[mate])
        assertTrue(state.matched[0])
        assertTrue(state.matched[mate])
        assertEquals(2, state.faceUp.count { it })
        assertEquals(2, state.flipCount)
        assertFalse(engine.isWon(puzzle, state))
    }

    @Test
    fun nonMatchingSecondCardStaysFaceUpUntilTheNextFlip() {
        // Plan and MemoryState doc: a mismatch stays visible until the next flip.
        val other = nonMateOf(puzzle, 0)
        val mismatch = flipCells(engine.initialState(puzzle), listOf(0, other))
        assertTrue(mismatch.faceUp[0])
        assertTrue(mismatch.faceUp[other])
        assertFalse(mismatch.matched[0])
        assertFalse(mismatch.matched[other])
        assertEquals(2, mismatch.flipCount)

        val third = (0 until 16).first { it != 0 && it != other }
        val next = engine.applyAction(mismatch, Flip(cell = third))
        assertFalse(next.faceUp[0])
        assertFalse(next.faceUp[other])
        assertTrue(next.faceUp[third])
        assertFalse(next.matched[third])
        assertEquals(3, next.flipCount)
    }

    @Test
    fun flippingFaceUpOrMatchedCardIsIllegal() {
        val start = engine.initialState(puzzle)
        val oneUp = engine.applyAction(start, Flip(cell = 0))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(oneUp, Flip(cell = 0))
        }

        // While a mismatch is showing, the next flip closes both cards before opening its choice.
        val other = nonMateOf(puzzle, 0)
        val mismatch = flipCells(start, listOf(0, other))
        val firstAgain = engine.applyAction(mismatch, Flip(cell = 0))
        assertFalse(firstAgain.faceUp[other])
        assertTrue(firstAgain.faceUp[0])
        val otherAgain = engine.applyAction(mismatch, Flip(cell = other))
        assertFalse(otherAgain.faceUp[0])
        assertTrue(otherAgain.faceUp[other])

        // A matched pair stays face up for good.
        val mate = mateOf(puzzle, 0)
        val matched = flipCells(start, listOf(0, mate))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(matched, Flip(cell = 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(matched, Flip(cell = mate))
        }
    }

    @Test
    fun winsOnlyWhenEveryPairIsFound() {
        val pairs = pairsOf(puzzle)
        assertEquals(8, pairs.size)
        val almost = flipCells(engine.initialState(puzzle), pairs.dropLast(1).flatten())
        assertFalse(engine.isWon(puzzle, almost))
        assertFalse(engine.isLost(puzzle, almost))

        val won = flipCells(almost, pairs.last())
        assertTrue(won.matched.all { it })
        assertTrue(engine.isWon(puzzle, won))
        assertFalse(engine.isLost(puzzle, won))
    }

    @Test
    fun isLostIsFalseAtDealStart() {
        val limited = puzzle.copy(flipLimit = 1)
        assertFalse(engine.isLost(limited, engine.initialState(limited)))
        assertFalse(engine.isWon(limited, engine.initialState(limited)))
        assertFalse(engine.isLost(puzzle, engine.initialState(puzzle)))
    }

    @Test
    fun reachingFlipLimitWithPairsLeftIsALoss() {
        // Limit 3: two flips are still in play, the third reaches the limit with pairs left.
        val limited = puzzle.copy(flipLimit = 3)
        val other = nonMateOf(limited, 0)
        val twoFlips = flipCells(engine.initialState(limited), listOf(0, other))
        assertFalse(engine.isLost(limited, twoFlips))

        val third = (0 until 16).first { it != 0 && it != other }
        val atLimit = engine.applyAction(twoFlips, Flip(cell = third))
        assertEquals(3, atLimit.flipCount)
        assertTrue(engine.isLost(limited, atLimit))
        assertFalse(engine.isWon(limited, atLimit))
    }

    @Test
    fun flipLimitReachedByFoundPairStillLosesWhenPairsRemain() {
        // Limit 2: one found pair uses both flips and seven pairs are still hidden.
        val limited = puzzle.copy(flipLimit = 2)
        val found = flipCells(engine.initialState(limited), listOf(0, mateOf(limited, 0)))
        assertEquals(2, found.flipCount)
        assertTrue(engine.isLost(limited, found))
        assertFalse(engine.isWon(limited, found))
    }

    @Test
    fun winOnExactlyTheLimitIsAWin() {
        // Perfect play needs one flip per card (16 here), so a limit of 16 still allows a win.
        val limited = puzzle.copy(flipLimit = 16)
        val won = flipCells(engine.initialState(limited), pairsOf(limited).flatten())
        assertEquals(16, won.flipCount)
        assertTrue(engine.isWon(limited, won))
        assertFalse(engine.isLost(limited, won))
    }

    @Test
    fun continueAddsFiveFlipsAndKeepsProgress() {
        val limited = puzzle.copy(flipLimit = 15)
        val pairs = pairsOf(limited)
        val sevenPairsFound = flipCells(engine.initialState(limited), pairs.dropLast(1).flatten())
        val lost = engine.applyAction(sevenPairsFound, Flip(pairs.last().first()))
        assertTrue(engine.isLost(limited, lost))

        val continued = engine.applyContinue(lost)
        assertEquals(5, continued.extraFlips)
        assertEquals(limited, continued.puzzle)
        assertFalse(engine.isLost(limited, continued))
        assertEquals(15, continued.flipCount)
        assertEquals(14, continued.matched.count { it })
        val hint = engine.hintAction(limited, continued)
        assertEquals(Flip(pairs.last().last()), hint)
        val won = engine.applyAction(continued, requireNotNull(hint))
        assertTrue(engine.isWon(limited, won))
        assertFalse(engine.isLost(limited, won))

        val restored = engine.decodeState(engine.encodeState(continued))
        assertEquals(continued, restored)
    }

    @Test
    fun sameSeedGivesSameLayout() {
        val copy = puzzle.copy()
        assertEquals(puzzle, copy)
        assertEquals(MemoryRules.symbolsFor(puzzle), MemoryRules.symbolsFor(copy))
        assertEquals(engine.initialState(puzzle), engine.initialState(copy))
        assertNotEquals(MemoryRules.symbolsFor(puzzle), MemoryRules.symbolsFor(puzzle.copy(seed = 1)))
    }

    @Test
    fun generatorWithSameSeedGivesSameLevelsInEveryPack() {
        for (pack in Pack.values()) {
            val first = SplitMix64(1)
            val second = SplitMix64(1)
            repeat(10) {
                assertEquals(engine.generate(first, pack), engine.generate(second, pack))
            }
        }
    }

    @Test
    fun everyCardValueAppearsExactlyTwice() {
        val symbols = MemoryRules.symbolsFor(puzzle)
        assertEquals(16, symbols.size)
        assertEquals((0 until 8).associateWith { 2 }, symbols.groupingBy { it }.eachCount())

        for (pack in Pack.values()) {
            val rng = SplitMix64(1)
            repeat(10) {
                val deal = engine.generate(rng, pack)
                val generated = MemoryRules.symbolsFor(deal)
                assertEquals(deal.cellCount, generated.size)
                val counts = generated.groupingBy { it }.eachCount()
                assertEquals(deal.pairCount, counts.size)
                assertTrue(counts.values.all { it == 2 }, "Pack $pack deal ${deal.bankId}")
            }
        }
    }

    @Test
    fun gridsAreBetweenFourByFourAndSixBySix() {
        for (pack in Pack.values()) {
            val rng = SplitMix64(1)
            repeat(10) {
                val deal = engine.generate(rng, pack)
                assertTrue(deal.width in 4..6, "Pack $pack width ${deal.width}")
                assertTrue(deal.height in 4..6, "Pack $pack height ${deal.height}")
            }
        }
    }

    @Test
    fun easyHasNoFlipLimitAndHarderPacksDo() {
        val easy = SplitMix64(1)
        repeat(10) {
            assertEquals(null, engine.generate(easy, Pack.EASY).flipLimit)
        }
        for (pack in listOf(Pack.HARD, Pack.EXPERT)) {
            val rng = SplitMix64(1)
            repeat(10) {
                assertNotEquals(null, engine.generate(rng, pack).flipLimit, "Pack $pack needs a flip limit")
            }
        }
    }

    @Test
    fun seedOneGivesTenLevelsPerPackAndHintsWinTheFirstLevel() {
        for (pack in Pack.values()) {
            val rng = SplitMix64(1)
            val levels = List(10) { engine.generate(rng, pack) }
            assertEquals(10, levels.size)

            val first = levels[0]
            var state = engine.initialState(first)
            var steps = 0
            while (!engine.isWon(first, state)) {
                val hint = engine.hintAction(first, state)
                assertTrue(hint != null, "Pack $pack: hint missing before a win")
                state = engine.applyAction(state, requireNotNull(hint))
                steps += 1
                assertTrue(steps <= first.cellCount, "Pack $pack: hints did not finish in one flip per card")
            }
            assertFalse(engine.isLost(first, state))
            // A shortest win flips every card exactly once.
            assertEquals(first.cellCount, state.flipCount)
        }
    }

    @Test
    fun puzzleCodecRoundTripsForEveryPack() {
        for (pack in Pack.values()) {
            val rng = SplitMix64(1)
            repeat(10) {
                val deal = engine.generate(rng, pack)
                assertEquals(deal, engine.decodePuzzle(engine.encodePuzzle(deal)))
            }
        }
        val limited = puzzle.copy(flipLimit = 5)
        assertEquals(limited, engine.decodePuzzle(engine.encodePuzzle(limited)))
    }

    @Test
    fun stateCodecRoundTripsMidGameProgress() {
        val limited = puzzle.copy(flipLimit = 5)
        val mate = mateOf(limited, 0)
        val other = nonMateOf(limited, 0)
        // A third, unmatched card that is neither part of the found pair nor the mismatch.
        val free = (0 until 16).first { it != 0 && it != mate && it != other }
        val midGame = flipCells(
            engine.initialState(limited),
            listOf(0, mate, free, other),
        )
        assertEquals(midGame, engine.decodeState(engine.encodeState(midGame)))
    }
}
