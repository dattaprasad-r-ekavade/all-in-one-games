package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeCellEngineTest {
    private val engine = FreeCellEngine

    private val testPuzzle = FreeCellPuzzle(
        bankId = "fc-fixture-1",
        pack = Pack.MEDIUM,
        difficulty = "d1",
        seed = 42L,
    )

    @Test
    fun engineIdIsFreecell() {
        assertEquals("freecell", engine.id)
    }

    @Test
    fun dealingIsDeterministicFromSeed() {
        val stateOne = engine.initialState(testPuzzle)
        val stateTwo = engine.initialState(testPuzzle)
        assertEquals(stateOne, stateTwo)

        val otherState = engine.initialState(testPuzzle.copy(seed = 999L))
        assertNotEquals(stateOne.tableau, otherState.tableau)
    }

    @Test
    fun dealShapeAll52CardsFaceUpAnd4EmptyFreeCells() {
        val state = engine.initialState(testPuzzle)
        assertEquals(8, state.tableau.size)
        for (column in 0..3) {
            assertEquals(7, state.tableau[column].size)
        }
        for (column in 4..7) {
            assertEquals(6, state.tableau[column].size)
        }
        assertEquals(4, state.freeCells.size)
        assertTrue(state.freeCells.all { it == null })
        assertEquals(4, state.emptyFreeCellCount)
        assertEquals(0, state.emptyTableauColumnCount)
        assertEquals(0, state.totalFoundationCards)
        assertTrue(state.foundations.values.all { it.isEmpty() })

        val allCards = state.tableau.flatten()
        assertEquals(52, allCards.size)
        assertTrue(allCards.all { it.faceUp })
        assertEquals(52, allCards.map { it.rank to it.suit }.toSet().size)
        assertEquals(52, FreeCellRules.totalCardCount(state))
    }

    @Test
    fun seededDealMatchesDeckShuffledOrder() {
        val state = FreeCellDeal.deal(testPuzzle.copy(seed = 1L))
        val shuffled = Deck.shuffled(SplitMix64(1L))
        fun label(card: Card): String = "${card.rankEnum.symbol}${card.suit.symbol}"

        // Verify round-robin placement: first 8 shuffled cards sit at row 0 across columns 0..7.
        val firstRow = state.tableau.map { column -> label(column.first()) }
        assertEquals(listOf("10H", "9C", "AH", "3S", "8H", "JD", "5C", "5S"), firstRow)
        assertEquals(listOf(7, 7, 7, 7, 6, 6, 6, 6), state.tableau.map { it.size })
        for (index in shuffled.indices) {
            assertEquals(shuffled[index].withFaceUp(true), state.tableau[index % 8][index / 8])
        }
    }

    @Test
    fun initialDealIsNotWonAndNotLost() {
        val state = engine.initialState(testPuzzle)
        assertFalse(engine.isWon(testPuzzle, state))
        assertFalse(engine.isLost(testPuzzle, state))
    }

    @Test
    fun freeCellMovesUpdateStateAndValidateBounds() {
        val tableau = List(8) { column ->
            when (column) {
                0 -> listOf(Card(1, Suit.SPADES, true), Card(7, Suit.HEARTS, true))
                1 -> listOf(Card(8, Suit.CLUBS, true))
                else -> emptyList()
            }
        }
        val state = FreeCellState(
            puzzle = testPuzzle,
            tableau = tableau,
            freeCells = listOf(null, null, null, null),
            foundations = Suit.entries.associateWith { emptyList() },
        )

        // Tableau -> FreeCell
        val afterToFreeCell = engine.applyAction(state, CardMove.TableauToFreeCell(0, 2))
        assertEquals(Card(7, Suit.HEARTS, true), afterToFreeCell.freeCells[2])
        assertEquals(listOf(Card(1, Suit.SPADES, true)), afterToFreeCell.tableau[0])
        assertEquals(1, afterToFreeCell.moveCount)

        // Tableau -> Foundation
        val afterToFoundation = engine.applyAction(afterToFreeCell, CardMove.TableauToFoundation(0))
        assertTrue(afterToFoundation.tableau[0].isEmpty())
        assertEquals(listOf(Card(1, Suit.SPADES, true)), afterToFoundation.foundations[Suit.SPADES])

        // FreeCell -> FreeCell
        val afterFreeCellTransfer = engine.applyAction(afterToFoundation, CardMove.FreeCellToFreeCell(2, 0))
        assertNull(afterFreeCellTransfer.freeCells[2])
        assertEquals(Card(7, Suit.HEARTS, true), afterFreeCellTransfer.freeCells[0])

        // FreeCell -> Tableau (7H onto 8C)
        val afterFreeCellToTableau = engine.applyAction(afterFreeCellTransfer, CardMove.FreeCellToTableau(0, 1))
        assertNull(afterFreeCellToTableau.freeCells[0])
        assertEquals(
            listOf(Card(8, Suit.CLUBS, true), Card(7, Suit.HEARTS, true)),
            afterFreeCellToTableau.tableau[1],
        )

        // FreeCell -> Foundation
        val stateWithAceInFreeCell = afterFreeCellToTableau.copy(
            freeCells = listOf(Card(1, Suit.HEARTS, true), null, null, null),
        )
        val afterFreeCellToFoundation = engine.applyAction(stateWithAceInFreeCell, CardMove.FreeCellToFoundation(0))
        assertNull(afterFreeCellToFoundation.freeCells[0])
        assertEquals(listOf(Card(1, Suit.HEARTS, true)), afterFreeCellToFoundation.foundations[Suit.HEARTS])
    }

    @Test
    fun isWonWhenAll52CardsSitOnFoundations() {
        val fullFoundations = Suit.entries.associateWith { suit ->
            (1..13).map { rank -> Card(rank, suit, true) }
        }
        val wonState = FreeCellState(
            puzzle = testPuzzle,
            tableau = List(8) { emptyList() },
            freeCells = List(4) { null },
            foundations = fullFoundations,
            moveCount = 52,
        )
        assertEquals(52, wonState.totalFoundationCards)
        assertTrue(engine.isWon(testPuzzle, wonState))
        assertFalse(engine.isLost(testPuzzle, wonState))
    }

    @Test
    fun isLostFalseAtMoveZeroEvenWhenDeadlockedAndTrueAfterMove() {
        val deadlockedTableau = listOf(
            listOf(Card(2, Suit.SPADES, true)),
            listOf(Card(2, Suit.CLUBS, true)),
            listOf(Card(2, Suit.HEARTS, true)),
            listOf(Card(2, Suit.DIAMONDS, true)),
            listOf(Card(4, Suit.SPADES, true)),
            listOf(Card(4, Suit.CLUBS, true)),
            listOf(Card(4, Suit.HEARTS, true)),
            listOf(Card(4, Suit.DIAMONDS, true)),
        )
        val occupiedFreeCells = listOf(
            Card(6, Suit.SPADES, true),
            Card(6, Suit.CLUBS, true),
            Card(6, Suit.HEARTS, true),
            Card(6, Suit.DIAMONDS, true),
        )
        val initialDeadlocked = FreeCellState(
            puzzle = testPuzzle,
            tableau = deadlockedTableau,
            freeCells = occupiedFreeCells,
            foundations = Suit.entries.associateWith { emptyList() },
            moveCount = 0,
        )
        assertFalse(engine.isLost(testPuzzle, initialDeadlocked))

        val movedDeadlocked = initialDeadlocked.copy(moveCount = 1)
        assertTrue(engine.isLost(testPuzzle, movedDeadlocked))
        assertFalse(engine.isWon(testPuzzle, movedDeadlocked))
    }

    @Test
    fun continueRestoresPreviousStateAndClearsLoss() {
        val beforeFatalMove = FreeCellState(
            puzzle = testPuzzle,
            tableau = listOf(
                listOf(Card(2, Suit.SPADES, true), Card(6, Suit.DIAMONDS, true)),
                listOf(Card(2, Suit.CLUBS, true)),
                listOf(Card(2, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true)),
                listOf(Card(4, Suit.SPADES, true)),
                listOf(Card(4, Suit.CLUBS, true)),
                listOf(Card(4, Suit.HEARTS, true)),
                listOf(Card(4, Suit.DIAMONDS, true)),
            ),
            freeCells = listOf(
                Card(6, Suit.SPADES, true),
                Card(6, Suit.CLUBS, true),
                Card(6, Suit.HEARTS, true),
                null,
            ),
            foundations = Suit.entries.associateWith { emptyList() },
            moveCount = 10,
        )
        val deadlocked = engine.applyAction(beforeFatalMove, CardMove.TableauToFreeCell(0, 3))
        assertTrue(engine.isLost(testPuzzle, deadlocked))

        val continued = engine.applyContinue(deadlocked)
        assertFalse(engine.isLost(testPuzzle, continued))
        assertEquals(beforeFatalMove.tableau, continued.tableau)
        assertEquals(beforeFatalMove.freeCells, continued.freeCells)
        assertEquals(1, continued.extraUndos)

        val afterGraceMove = engine.applyAction(continued, CardMove.TableauToFreeCell(0, 3))
        assertEquals(0, afterGraceMove.extraUndos)
        assertTrue(engine.isLost(testPuzzle, afterGraceMove))

        assertThrows(IllegalArgumentException::class.java) {
            engine.applyContinue(continued)
        }
    }

    @Test
    fun continueAfterSaveRestoresPositionBeforeFatalMove() {
        val beforeFatalMove = FreeCellState(
            puzzle = testPuzzle,
            tableau = listOf(
                listOf(Card(2, Suit.SPADES, true), Card(6, Suit.DIAMONDS, true)),
                listOf(Card(2, Suit.CLUBS, true)),
                listOf(Card(2, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true)),
                listOf(Card(4, Suit.SPADES, true)),
                listOf(Card(4, Suit.CLUBS, true)),
                listOf(Card(4, Suit.HEARTS, true)),
                listOf(Card(4, Suit.DIAMONDS, true)),
            ),
            freeCells = listOf(
                Card(6, Suit.SPADES, true),
                Card(6, Suit.CLUBS, true),
                Card(6, Suit.HEARTS, true),
                null,
            ),
            foundations = Suit.entries.associateWith { emptyList() },
            moveCount = 4,
        )
        val deadlocked = engine.applyAction(beforeFatalMove, CardMove.TableauToFreeCell(0, 3))
        val restored = engine.decodeState(engine.encodeState(deadlocked))
        assertTrue(engine.isLost(testPuzzle, restored))
        assertTrue(restored.previousState != null)
        assertEquals(beforeFatalMove.tableau, restored.previousState?.tableau)
        assertEquals(beforeFatalMove.moveCount, restored.previousState?.moveCount)
        assertNull(restored.previousState?.previousState)

        val continued = engine.applyContinue(restored)
        assertEquals(beforeFatalMove.tableau, continued.tableau)
        assertEquals(beforeFatalMove.freeCells, continued.freeCells)
        assertEquals(1, continued.extraUndos)

        val failedAgain = engine.applyAction(continued, CardMove.TableauToFreeCell(0, 3))
        assertTrue(engine.isLost(testPuzzle, failedAgain))
        val failedAgainAfterSave = engine.decodeState(engine.encodeState(failedAgain))
        assertEquals(continued.tableau, failedAgainAfterSave.previousState?.tableau)
        assertNull(failedAgainAfterSave.previousState?.previousState)

        val continuedAgain = engine.applyContinue(failedAgainAfterSave)
        assertEquals(beforeFatalMove.tableau, continuedAgain.tableau)
        assertEquals(beforeFatalMove.freeCells, continuedAgain.freeCells)
        assertEquals(1, continuedAgain.extraUndos)
    }

    @Test
    fun bankCodecAndStateCodecRoundTripAndRejectMalformedInput() {
        val encodedPuzzle = engine.encodePuzzle(testPuzzle)
        assertEquals(testPuzzle, engine.decodePuzzle(encodedPuzzle))

        val prefixedPuzzle = engine.decodePuzzle("fc-custom|52|seed=12345|HARD|d3")
        assertEquals(12345L, prefixedPuzzle.seed)
        assertEquals(Pack.HARD, prefixedPuzzle.pack)

        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("fc-bad|51|12345|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("fc-bad|52|not-a-seed|EASY|d1")
        }

        val initial = engine.initialState(testPuzzle)
        val afterMove = engine.applyAction(initial, CardMove.TableauToFreeCell(0, 0))
        val encodedState = engine.encodeState(afterMove)
        val decodedState = engine.decodeState(encodedState)
        assertEquals(afterMove, decodedState)
        assertTrue(decodedState.previousState != null)
        assertEquals(afterMove.previousState, decodedState.previousState)
        assertNull(decodedState.previousState?.previousState)

        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(encodedState + byteArrayOf(0))
        }
    }

    @Test
    fun hintsOnlyReachWinOnANearCompleteFixture() {
        val nearWonState = FreeCellState(
            puzzle = testPuzzle,
            tableau = Suit.entries.map { suit -> listOf(Card(13, suit, true)) } +
                List(4) { emptyList<Card>() },
            freeCells = List(4) { null },
            foundations = Suit.entries.associateWith { suit ->
                (1..12).map { rank -> Card(rank, suit, true) }
            },
        )
        var state = nearWonState
        var hintCount = 0
        while (!engine.isWon(testPuzzle, state)) {
            val hint = engine.hintAction(testPuzzle, state)
            assertTrue(hint != null)
            state = engine.applyAction(state, requireNotNull(hint))
            hintCount++
        }
        assertEquals(4, hintCount)
        assertNull(engine.hintAction(testPuzzle, state))
    }

    @Test
    fun seedOneGeneratesTenVerifiedLevelsInEveryPack() {
        for (pack in Pack.entries) {
            val rng = SplitMix64(1L)
            repeat(10) {
                val generated = FreeCellGenerator.generateVerified(rng, pack)
                val puzzle = generated.puzzle
                assertEquals(pack, puzzle.pack)

                var state = engine.initialState(puzzle)
                for (action in generated.solution.moves) {
                    state = engine.applyAction(state, action)
                }
                assertTrue(engine.isWon(puzzle, state))
            }
        }
    }

    @Test
    fun engineGenerationReturnsACodecRoundTrippablePuzzle() {
        val puzzle = engine.generate(SplitMix64(1L), Pack.EASY)
        val replayedPuzzle = engine.generate(SplitMix64(1L), Pack.EASY)
        assertEquals(Pack.EASY, puzzle.pack)
        assertEquals(puzzle, replayedPuzzle)
        assertEquals(puzzle, engine.decodePuzzle(engine.encodePuzzle(puzzle)))
    }

    @Test
    fun unknownSolverBudgetIsNeverTreatedAsLoss() {
        val initial = engine.initialState(testPuzzle)
        val afterOneMove = engine.applyAction(initial, CardMove.TableauToFreeCell(0, 0))
        assertNull(FreeCellSolver.solveDetailed(afterOneMove, maxNodes = 1))
        assertFalse(engine.isLost(testPuzzle, afterOneMove))
    }

    @Test
    fun solverResultFewestEmptyFreeCellsMatchesWinningLine() {
        val generated = FreeCellGenerator.generateVerified(SplitMix64(1L), Pack.MEDIUM)
        val initial = engine.initialState(generated.puzzle)
        val result = generated.solution
        var state = initial
        var fewestEmpty = state.emptyFreeCellCount
        for (move in result.moves) {
            state = engine.applyAction(state, move)
            fewestEmpty = minOf(fewestEmpty, state.emptyFreeCellCount)
        }
        assertTrue(engine.isWon(generated.puzzle, state))
        assertEquals(fewestEmpty, result.fewestEmptyFreeCells)
    }

    @Test
    fun packBandsAreOrderedAndDoNotOverlap() {
        fun packOf(moveCount: Int, fewestEmptyFreeCells: Int): Pack =
            Pack.entries.single { FreeCellGenerator.matchesPack(it, moveCount, fewestEmptyFreeCells) }

        for (fewestEmpty in 0..4) {
            val packs = (60..130).map { packOf(it, fewestEmpty) }
            assertEquals(packs.sorted(), packs, "A longer line is never easier with $fewestEmpty free cells left")
        }
        assertEquals(Pack.EASY, packOf(moveCount = 91, fewestEmptyFreeCells = 1))
        assertEquals(Pack.MEDIUM, packOf(moveCount = 92, fewestEmptyFreeCells = 1))
        assertEquals(Pack.MEDIUM, packOf(moveCount = 120, fewestEmptyFreeCells = 2))
        assertEquals(Pack.MEDIUM, packOf(moveCount = 83, fewestEmptyFreeCells = 0))
        assertEquals(Pack.HARD, packOf(moveCount = 84, fewestEmptyFreeCells = 0))
        assertEquals(Pack.HARD, packOf(moveCount = 88, fewestEmptyFreeCells = 0))
        assertEquals(Pack.EXPERT, packOf(moveCount = 89, fewestEmptyFreeCells = 0))
    }

    @Test
    fun continueTwiceAfterSaveStepsBackTwoMoves() {
        val middle = FreeCellState(
            puzzle = testPuzzle,
            tableau = listOf(
                listOf(Card(2, Suit.SPADES, true), Card(6, Suit.DIAMONDS, true)),
                listOf(Card(2, Suit.CLUBS, true)),
                listOf(Card(2, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true)),
                listOf(Card(4, Suit.SPADES, true)),
                listOf(Card(4, Suit.CLUBS, true)),
                listOf(Card(4, Suit.HEARTS, true)),
                listOf(Card(4, Suit.DIAMONDS, true)),
            ),
            freeCells = listOf(
                Card(6, Suit.SPADES, true),
                Card(6, Suit.CLUBS, true),
                Card(6, Suit.HEARTS, true),
                null,
            ),
            foundations = Suit.entries.associateWith { emptyList() },
            moveCount = 10,
        )
        val earliest = middle.copy(
            tableau = middle.tableau.mapIndexed { index, pile ->
                if (index == 1) listOf(Card(9, Suit.CLUBS, true)) else pile
            },
            moveCount = 9,
            previousState = null,
        )
        val withHistory = middle.copy(previousState = earliest)
        val lost = engine.applyAction(withHistory, CardMove.TableauToFreeCell(0, 3))
        assertTrue(engine.isLost(testPuzzle, lost))
        val restored = engine.decodeState(engine.encodeState(lost))
        assertEquals(middle.tableau, restored.previousState?.tableau)
        assertEquals(earliest.tableau, restored.previousState?.previousState?.tableau)

        val once = engine.applyContinue(restored)
        assertEquals(middle.tableau, once.tableau)
        assertEquals(1, once.extraUndos)
        assertFalse(engine.isLost(testPuzzle, once))
        val twice = engine.applyContinue(once)
        assertEquals(earliest.tableau, twice.tableau)
        assertEquals(earliest.freeCells, twice.freeCells)
        assertEquals(1, twice.extraUndos)
    }

    @Test
    fun aLossRightAfterContinueGoesBackFurtherAlsoAfterASave() {
        val fullCells = listOf(Card(6, Suit.SPADES, true), Card(6, Suit.CLUBS, true), Card(6, Suit.HEARTS, true), null)
        val lastChoice = FreeCellState(
            puzzle = testPuzzle,
            tableau = listOf(
                listOf(Card(2, Suit.SPADES, true), Card(6, Suit.DIAMONDS, true)),
                listOf(Card(2, Suit.CLUBS, true)),
                listOf(Card(2, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true)),
                listOf(Card(4, Suit.SPADES, true)),
                listOf(Card(4, Suit.CLUBS, true)),
                listOf(Card(4, Suit.HEARTS, true)),
                listOf(Card(4, Suit.DIAMONDS, true)),
            ),
            freeCells = fullCells,
            foundations = Suit.entries.associateWith { emptyList() },
            moveCount = 10,
        )
        val earliest = lastChoice.copy(freeCells = fullCells.dropLast(2) + listOf(null, null), moveCount = 9)
        val fatal = CardMove.TableauToFreeCell(0, 3)
        val lost = engine.applyAction(lastChoice.copy(previousState = earliest), fatal)
        val continued = engine.applyContinue(lost)
        assertEquals(lastChoice.freeCells, continued.freeCells)

        val lostAgain = engine.decodeState(engine.encodeState(engine.applyAction(continued, fatal)))
        assertTrue(engine.isLost(testPuzzle, lostAgain))
        val continuedAgain = engine.applyContinue(lostAgain)
        assertEquals(earliest.freeCells, continuedAgain.freeCells)
        assertEquals(1, continuedAgain.extraUndos)
    }

    @Test
    fun undoChainIsLimitedInPlayAndInSaves() {
        fun steps(state: FreeCellState): Int = generateSequence(state.previousState) { it.previousState }.count()
        var deep = engine.initialState(testPuzzle)
        repeat(15) { deep = deep.copy(moveCount = it + 1, previousState = deep) }

        val moved = engine.applyAction(deep, CardMove.TableauToFreeCell(0, 0))
        assertEquals(FreeCellRules.MAX_UNDO_STEPS, steps(moved))
        assertEquals(deep.copy(previousState = null), moved.previousState?.copy(previousState = null))
        assertEquals(moved, engine.decodeState(engine.encodeState(moved)))
        assertThrows(IllegalArgumentException::class.java) { engine.decodeState(engine.encodeState(deep)) }
    }

    @Test
    fun decodeRejectsFaceDownCardsAndStillLoadsThePreviousMagic() {
        val faceDown = FreeCellState(
            puzzle = testPuzzle,
            tableau = List(8) { emptyList() },
            freeCells = listOf(Card(1, Suit.HEARTS, false), null, null, null),
            foundations = Suit.entries.associateWith { emptyList() },
        )
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(engine.encodeState(faceDown))
        }

        val dealt = engine.initialState(testPuzzle)
        val moved = engine.applyAction(dealt, CardMove.TableauToFreeCell(0, 0))
        val current = engine.encodeState(moved)
        val legacy = current.copyOf()
        legacy[0] = 0x57
        legacy[1] = 0x46
        legacy[2] = 0x52
        legacy[3] = 0x43
        val loaded = engine.decodeState(legacy)
        assertEquals(moved.tableau, loaded.tableau)
        assertEquals(moved.freeCells, loaded.freeCells)
        assertEquals(dealt.tableau, loaded.previousState?.tableau)
    }
}
