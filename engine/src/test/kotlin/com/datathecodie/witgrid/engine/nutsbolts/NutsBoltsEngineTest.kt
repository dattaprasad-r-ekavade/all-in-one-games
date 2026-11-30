package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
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
    fun stateCodecRejectsAColourCountThatDiffersFromTheDeal() {
        val tampered = VersionedStateCodec.encode(0x574E4253) { output ->
            output.writeUTF(engine.encodePuzzle(easyFixture))
            output.writeInt(4)
            output.writeInt(4)
            output.writeByte(1)
            output.writeByte(1)
            output.writeByte(1)
            output.writeByte(2)
            output.writeInt(4)
            output.writeByte(2)
            output.writeByte(2)
            output.writeByte(3)
            output.writeByte(3)
            output.writeInt(4)
            output.writeByte(3)
            output.writeByte(3)
            output.writeByte(1)
            output.writeByte(1)
            output.writeInt(0)
            output.writeInt(0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(tampered)
        }
    }

    @Test
    fun provenUnwinnablePositionIsLostButASearchLimitIsNot() {
        val puzzle = easyFixture.copy(
            bankId = "nb-forced-loop",
            initialBolts = listOf(
                emptyList(),
                listOf(3, 2, 3, 2),
                listOf(1, 1, 2, 3),
                listOf(1, 1, 2, 3),
            ),
        )
        val start = engine.initialState(puzzle)
        assertEquals(0, start.moveCount)
        assertFalse(engine.isLost(puzzle, start))
        assertTrue(NutsBoltsSolver.LOSS_SEARCH_NODE_LIMIT < NutsBoltsSolver.MAX_EXPLORED_STATES)

        val trapped = listOf(
            NutsBoltsAction(2, 0),
            NutsBoltsAction(1, 2),
            NutsBoltsAction(1, 0),
            NutsBoltsAction(2, 1),
        ).fold(start) { state, action -> engine.applyAction(state, action) }

        assertEquals(listOf(NutsBoltsAction(3, 0)), NutsBoltsRules.legalMoves(trapped.bolts, easyCapacity))
        assertTrue(engine.isLost(puzzle, trapped))
        assertFalse(
            NutsBoltsRules.isLostPosition(
                trapped.bolts,
                trapped.moveCount,
                easyCapacity,
                maxExploredStates = 1,
            ),
        )

        val continued = engine.applyContinue(trapped)
        assertFalse(engine.isLost(puzzle, continued))
        assertEquals(trapped.bolts.size + 1, continued.bolts.size)
        assertTrue(continued.bolts.last().isEmpty())
        assertEquals(0, continued.moveCount)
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
    fun hintActionOnEasyFixture() {
        val start = engine.initialState(easyFixture)
        val hint = engine.hintAction(easyFixture, start)
        assertNotNull(hint)
        assertTrue(NutsBoltsRules.isMoveLegal(easyFixture.initialBolts, hint!!.from, hint.to, easyCapacity))
        val nextState = engine.applyAction(start, hint)
        assertTrue(NutsBoltsSolver.isWinnable(nextState.bolts, easyCapacity))
    }

    @Test
    fun hintActionReturnsNullWhenWonOrLost() {
        val wonBolts = listOf(
            listOf(1, 1, 1, 1),
            listOf(2, 2, 2, 2),
            listOf(3, 3, 3, 3),
            emptyList(),
        )
        val wonState = NutsBoltsState(easyFixture, wonBolts, moveCount = 4)
        assertTrue(engine.isWon(easyFixture, wonState))
        assertNull(engine.hintAction(easyFixture, wonState))

        val deadlockedState = NutsBoltsState(
            easyFixture,
            listOf(
                listOf(1, 2, 4, 5),
                listOf(2, 3, 5, 1),
                listOf(4, 5, 3),
                listOf(4, 5, 2, 2),
            ),
            moveCount = 1,
        )
        assertTrue(engine.isLost(easyFixture, deadlockedState))
        assertNull(engine.hintAction(easyFixture, deadlockedState))
    }

    @Test
    fun hintActionPicksFirstMoveOfShortestWin() {
        val puzzle = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 1, 2),
                listOf(1, 1),
                listOf(2, 2),
                emptyList(),
            ),
        )
        val start = engine.initialState(puzzle)
        val hint = engine.hintAction(puzzle, start)
        assertEquals(NutsBoltsAction(from = 0, to = 2), hint)
        val next = engine.applyAction(start, hint!!)
        assertTrue(engine.isWon(puzzle, next))
    }

    @Test
    fun tenWinnableLevelsPerPackWithSameSeedSameOutput() {
        for (pack in Pack.entries) {
            val config = NutsBoltsGenerator.configFor(pack)
            val rng1 = SplitMix64(1)
            val puzzles1 = (1..10).map { engine.generate(rng1, pack) }

            assertEquals(10, puzzles1.size)
            puzzles1.forEach { puzzle ->
                assertEquals(pack, puzzle.pack)
                assertEquals(NutsBoltsCodec.expectedBoltCount(pack), puzzle.initialBolts.size)
                assertEquals(config.difficulty, puzzle.difficulty)
                assertEquals(puzzle, engine.decodePuzzle(engine.encodePuzzle(puzzle)))
                assertTrue(NutsBoltsSolver.isWinnable(puzzle.initialBolts, config.capacity))

                val emptyCount = puzzle.initialBolts.count { it.isEmpty() }
                assertEquals(config.emptyBoltCount, emptyCount)

                puzzle.initialBolts.filter { it.isNotEmpty() }.forEach { bolt ->
                    assertEquals(config.capacity, bolt.size)
                    assertFalse(NutsBoltsRules.isBoltSorted(bolt, config.capacity))
                }

                // Every colour 1..colorCount must appear exactly capacity times (one full bolt per colour).
                val counts = puzzle.initialBolts.flatten().groupingBy { it }.eachCount()
                assertEquals((1..config.colorCount).toSet(), counts.keys)
                assertTrue(counts.values.all { it == config.capacity })
            }

            val rng2 = SplitMix64(1)
            val puzzles2 = (1..10).map { engine.generate(rng2, pack) }
            assertEquals(puzzles1, puzzles2)
        }
    }

    @Test
    fun generatorConfigMatchesPacks() {
        val easy = NutsBoltsGenerator.configFor(Pack.EASY)
        assertEquals(4, easy.boltCount)
        assertEquals(3, easy.colorCount)
        assertEquals(1, easy.emptyBoltCount)
        assertEquals(4, easy.capacity)
        assertEquals("d1", easy.difficulty)

        val medium = NutsBoltsGenerator.configFor(Pack.MEDIUM)
        assertEquals(6, medium.boltCount)
        assertEquals(4, medium.colorCount)
        assertEquals(2, medium.emptyBoltCount)
        assertEquals(4, medium.capacity)
        assertEquals("d2", medium.difficulty)

        val hard = NutsBoltsGenerator.configFor(Pack.HARD)
        assertEquals(8, hard.boltCount)
        assertEquals(6, hard.colorCount)
        assertEquals(2, hard.emptyBoltCount)
        assertEquals(5, hard.capacity)
        assertEquals("d3", hard.difficulty)

        val expert = NutsBoltsGenerator.configFor(Pack.EXPERT)
        assertEquals(10, expert.boltCount)
        assertEquals(8, expert.colorCount)
        assertEquals(2, expert.emptyBoltCount)
        assertEquals(5, expert.capacity)
        assertEquals("d4", expert.difficulty)
    }

    @Test
    fun solverDistinguishesUnsolvableFromLimitReachedAndHintFallsBackToGreedy() {
        val unsolvable = listOf(
            listOf(1, 2, 4, 5),
            listOf(2, 3, 5, 1),
            listOf(4, 5, 3),
            listOf(4, 5, 2, 2),
        )
        assertFalse(NutsBoltsSolver.isWinnable(unsolvable, easyCapacity))
        assertNull(NutsBoltsSolver.solve(unsolvable, easyCapacity))
        val unsolvableResult = NutsBoltsSolver.solveShortest(unsolvable, easyCapacity)
        assertTrue(unsolvableResult is NutsBoltsSolver.SolveResult.Unsolvable)
        assertNull(NutsBoltsSolver.hintAction(unsolvable, easyCapacity, maxShortestExploredStates = 2))

        val mediumPuzzle = engine.generate(SplitMix64(1), Pack.MEDIUM)
        val mediumCapacity = NutsBoltsRules.capacityFor(Pack.MEDIUM)
        val smallLimit = 3
        val limitedShortest = NutsBoltsSolver.solveShortest(
            mediumPuzzle.initialBolts,
            mediumCapacity,
            maxExploredStates = smallLimit,
        )
        assertEquals(NutsBoltsSolver.SolveResult.LimitReached(exploredStates = smallLimit), limitedShortest)

        val hintResult = NutsBoltsSolver.hintSearch(
            mediumPuzzle.initialBolts,
            mediumCapacity,
            maxShortestExploredStates = smallLimit,
        )
        assertTrue(hintResult is NutsBoltsSolver.HintResult.Found)
        val found = hintResult as NutsBoltsSolver.HintResult.Found
        assertEquals(smallLimit, found.shortestExploredStates)
        assertTrue(found.greedyExploredStates > 0)

        var state = engine.initialState(mediumPuzzle)
        var moves = 0
        while (!engine.isWon(mediumPuzzle, state) && moves < 100) {
            val hint = engine.hintAction(mediumPuzzle, state, maxShortestExploredStates = smallLimit)
            assertNotNull(hint, "hintAction must not return null when shortest search hits limit at move $moves")
            state = engine.applyAction(state, hint!!)
            moves++
        }
        assertTrue(engine.isWon(mediumPuzzle, state), "Greedy fallback hints must reach a win")
    }

    @Test
    fun heuristicIsAdmissibleOnSplitColourBoard() {
        val splitBoard = listOf(
            listOf(1),
            listOf(1),
            listOf(1),
            listOf(2, 3),
            emptyList(),
        )
        assertEquals(1, NutsBoltsSolver.heuristic(splitBoard))
        val result = NutsBoltsSolver.solveShortest(splitBoard, easyCapacity)
        assertTrue(result is NutsBoltsSolver.SolveResult.Solved)
        val solved = result as NutsBoltsSolver.SolveResult.Solved
        assertEquals(1, solved.actions.size)
        assertEquals(NutsBoltsAction(from = 3, to = 4), solved.actions.single())
    }

    @Test
    fun shortestSolutionMatchesPlainBfsOnSeededRandomBoardsIncludingSplitColours() {
        val rng = SplitMix64(20261130L)
        var testedBoards = 0
        var solvableBoards = 0
        var splitColourBoards = 0

        for (index in 0 until 120) {
            val capacity = if (index % 2 == 0) 3 else 4
            val boltCount = if (index % 3 == 0) 3 else 4
            val colourCount = if (index % 4 == 0) 2 else 3
            val bolts = randomSmallBoard(rng, boltCount, capacity, colourCount)

            if (hasSplitColour(bolts)) {
                splitColourBoards++
            }

            val bfsLength = bfsShortestWinLength(bolts, capacity)
            val result = NutsBoltsSolver.solveShortest(bolts, capacity)

            if (bfsLength == null) {
                assertTrue(
                    result is NutsBoltsSolver.SolveResult.Unsolvable,
                    "Board $index ($bolts, cap=$capacity) should be Unsolvable, was $result",
                )
            } else {
                solvableBoards++
                assertTrue(
                    result is NutsBoltsSolver.SolveResult.Solved,
                    "Board $index ($bolts, cap=$capacity) should be Solved, was $result",
                )
                val solved = result as NutsBoltsSolver.SolveResult.Solved
                assertEquals(
                    bfsLength,
                    solved.actions.size,
                    "Shortest length mismatch on board $index ($bolts, cap=$capacity)",
                )

                var replay = bolts
                for (action in solved.actions) {
                    assertTrue(NutsBoltsRules.isMoveLegal(replay, action.from, action.to, capacity))
                    replay = NutsBoltsRules.applyMove(replay, action.from, action.to, capacity)
                }
                assertTrue(NutsBoltsRules.isWon(replay, capacity))
            }
            testedBoards++
        }

        assertTrue(testedBoards >= 100)
        assertTrue(solvableBoards >= 30, "Expected at least 30 solvable boards, got $solvableBoards")
        assertTrue(splitColourBoards >= 30, "Expected at least 30 split-colour boards, got $splitColourBoards")
    }

    @Test
    fun hintSolvesFirstTenLevelsOfEveryPackWithinThreeHundredMoves() {
        for (pack in Pack.entries) {
            val rng = SplitMix64(1)
            val capacity = NutsBoltsRules.capacityFor(pack)
            val puzzles = (1..10).map { engine.generate(rng, pack) }

            for ((index, puzzle) in puzzles.withIndex()) {
                var state = engine.initialState(puzzle)
                assertFalse(engine.isWon(puzzle, state), "$pack level $index should not start won")

                val initialHint = NutsBoltsSolver.hintSearch(state.bolts, capacity)
                assertTrue(
                    initialHint is NutsBoltsSolver.HintResult.Found,
                    "hintSearch should succeed at deal for $pack level $index, was $initialHint",
                )

                var moves = 0
                while (!engine.isWon(puzzle, state) && moves < 300) {
                    val hint = engine.hintAction(puzzle, state)
                    assertNotNull(hint, "hintAction returned null at move $moves for $pack level $index")
                    state = engine.applyAction(state, hint!!)
                    moves++
                }

                assertTrue(
                    engine.isWon(puzzle, state),
                    "$pack level $index should be won within 300 moves (took $moves)",
                )
            }
        }
    }

    @Test
    fun midGameExpertStateHintIsNonNull() {
        val rng = SplitMix64(1)
        val expertPuzzle = engine.generate(rng, Pack.EXPERT)
        var state = engine.initialState(expertPuzzle)
        val expertCapacity = NutsBoltsRules.capacityFor(Pack.EXPERT)

        repeat(5) {
            val hint = engine.hintAction(expertPuzzle, state)
            assertNotNull(hint, "Hint should be non-null during play")
            state = engine.applyAction(state, hint!!)
        }

        assertEquals(5, state.moveCount)
        assertFalse(engine.isWon(expertPuzzle, state))
        assertFalse(engine.isLost(expertPuzzle, state))

        val midGameHint = engine.hintAction(expertPuzzle, state)
        assertNotNull(midGameHint, "hintAction should be non-null in mid-game Expert state")
        assertTrue(NutsBoltsRules.isMoveLegal(state.bolts, midGameHint!!.from, midGameHint.to, expertCapacity))
    }

    @Test
    fun expertLevelsHintExploresWithinStateLimit() {
        val rng = SplitMix64(1)
        val expertCapacity = NutsBoltsRules.capacityFor(Pack.EXPERT)
        val puzzles = (1..10).map { engine.generate(rng, Pack.EXPERT) }

        for ((index, puzzle) in puzzles.withIndex()) {
            val hintResult = NutsBoltsSolver.hintSearch(puzzle.initialBolts, expertCapacity)
            assertTrue(
                hintResult is NutsBoltsSolver.HintResult.Found,
                "Expert level $index hint should succeed, was $hintResult",
            )
            val found = hintResult as NutsBoltsSolver.HintResult.Found
            assertTrue(
                found.shortestExploredStates in 1..NutsBoltsSolver.MAX_EXPLORED_STATES,
                "Expert level $index shortest search explored ${found.shortestExploredStates} states",
            )
            assertTrue(
                found.greedyExploredStates <= NutsBoltsSolver.MAX_GREEDY_EXPLORED_STATES,
                "Expert level $index greedy search explored ${found.greedyExploredStates} states",
            )
            assertTrue(
                NutsBoltsRules.isMoveLegal(puzzle.initialBolts, found.action.from, found.action.to, expertCapacity),
            )
        }
    }

    @Test
    fun solverAndHintWorkAfterContinueAddsExtraBolt() {
        val deadlockDeal = easyFixture.copy(
            initialBolts = listOf(
                listOf(1, 1, 2, 3),
                listOf(2, 2, 1, 3),
                listOf(3, 3, 2, 1),
                emptyList(),
            ),
        )
        val lost = engine.applyAction(engine.initialState(deadlockDeal), NutsBoltsAction(from = 2, to = 3))
        assertTrue(engine.isLost(deadlockDeal, lost))
        assertNull(engine.hintAction(deadlockDeal, lost))

        var state = engine.applyContinue(lost)
        assertEquals(5, state.bolts.size)
        var moves = 0
        while (!engine.isWon(deadlockDeal, state) && moves < 50) {
            val hint = engine.hintAction(deadlockDeal, state)
            assertNotNull(hint, "Hint after Continue must solve the board")
            state = engine.applyAction(state, hint!!)
            moves++
        }
        assertTrue(engine.isWon(deadlockDeal, state))
    }

    @Test
    fun canonicalKeySeesEveryBoltAfterManyContinues() {
        val base = List(12) { listOf(1, 2, 1, 2) }
        val first = base + listOf(listOf(3))
        val second = base + listOf(listOf(4))
        assertNotEquals(NutsBoltsSolver.canonicalKey(first, 4), NutsBoltsSolver.canonicalKey(second, 4))
        assertEquals(
            NutsBoltsSolver.canonicalKey(first, 4),
            NutsBoltsSolver.canonicalKey(listOf(listOf(3)) + base, 4),
        )

        val capacityFiveFirst = listOf(listOf(1, 2, 3, 4, 5), listOf(5))
        val capacityFiveSecond = listOf(listOf(1, 2, 3, 4, 4), listOf(5))
        assertNotEquals(
            NutsBoltsSolver.canonicalKey(capacityFiveFirst, 5),
            NutsBoltsSolver.canonicalKey(capacityFiveSecond, 5),
        )
    }

    @Test
    fun solveReturnsEmptyListWhenAlreadyWonAndRejectsInvalidCapacity() {
        val wonBolts = listOf(
            listOf(1, 1, 1, 1),
            listOf(2, 2, 2, 2),
            emptyList(),
            emptyList(),
        )
        assertEquals(emptyList<NutsBoltsAction>(), NutsBoltsSolver.solve(wonBolts, easyCapacity))
        assertTrue(NutsBoltsSolver.isWinnable(wonBolts, easyCapacity))

        assertThrows(IllegalArgumentException::class.java) {
            NutsBoltsSolver.solve(wonBolts, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NutsBoltsSolver.solve(wonBolts, 8)
        }
    }

    private fun randomSmallBoard(
        rng: SplitMix64,
        boltCount: Int,
        capacity: Int,
        colourCount: Int,
    ): List<List<Int>> {
        val bolts = List(boltCount) { mutableListOf<Int>() }
        val totalSlots = boltCount * capacity
        val maxNuts = maxOf(1, totalSlots - capacity)
        val nutCount = 1 + rng.nextInt(maxNuts)
        repeat(nutCount) {
            val candidates = bolts.indices.filter { bolts[it].size < capacity }
            val chosenBolt = candidates[rng.nextInt(candidates.size)]
            val colour = 1 + rng.nextInt(colourCount)
            bolts[chosenBolt].add(colour)
        }
        return bolts.map { it.toList() }
    }

    private fun hasSplitColour(bolts: List<List<Int>>): Boolean {
        val colourBolts = HashMap<Int, Int>()
        for (bolt in bolts) {
            for (colour in bolt.toSet()) {
                colourBolts[colour] = (colourBolts[colour] ?: 0) + 1
            }
        }
        return colourBolts.values.any { it > 1 }
    }

    private fun bfsShortestWinLength(bolts: List<List<Int>>, capacity: Int): Int? {
        if (NutsBoltsRules.isWon(bolts, capacity)) return 0
        val queue = ArrayDeque<Pair<List<List<Int>>, Int>>()
        val visited = HashSet<List<List<Int>>>()
        queue.addLast(bolts to 0)
        visited.add(bolts)

        while (queue.isNotEmpty()) {
            val (current, dist) = queue.removeFirst()
            for (action in NutsBoltsRules.legalMoves(current, capacity)) {
                val next = NutsBoltsRules.applyMove(current, action.from, action.to, capacity)
                if (NutsBoltsRules.isWon(next, capacity)) {
                    return dist + 1
                }
                if (visited.add(next)) {
                    queue.addLast(next to (dist + 1))
                }
            }
        }
        return null
    }
}
