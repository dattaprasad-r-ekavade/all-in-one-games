package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperEngineTest {
    private val engine = MinesweeperEngine

    private val easyFixture = MinesweeperPuzzle(
        bankId = "mi-fixture-8",
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 1L,
        opening = Cell(0),
    )

    @Test
    fun engineIdIsMinesweeper() {
        assertEquals("minesweeper", engine.id)
    }

    @Test
    fun initialDealIsNotLostAndOpensAZero() {
        val puzzle = engine.decodePuzzle(engine.encodePuzzle(easyFixture))
        val start = engine.initialState(puzzle)
        assertFalse(engine.isLost(puzzle, start))
        assertNull(start.hitMine)
        assertEquals(10, start.mines.count { it })
        assertTrue(start.revealed[puzzle.opening.index])
        assertEquals(
            0,
            MinesweeperRules.adjacentMineCount(puzzle.board, start.mines, puzzle.opening),
        )
        assertFalse(start.mines[puzzle.opening.index])
        for (neighbour in puzzle.board.neighbours(puzzle.opening)) {
            assertFalse(start.mines[neighbour.index])
            assertTrue(start.revealed[neighbour.index])
        }
        assertEquals(10, MinesweeperRules.remainingMines(start))
    }

    @Test
    fun everyPackDealsWithoutLoss() {
        for (pack in Pack.entries) {
            val puzzle = MinesweeperPuzzle("mi-$pack", pack, "d1", 7L, Cell(0))
            val start = engine.initialState(puzzle)
            assertFalse(engine.isLost(puzzle, start), "$pack deal must not be lost")
            assertEquals(MinesweeperRules.mineCountFor(pack), start.mines.count { it })
            assertTrue(start.revealed[0])
            assertEquals(
                0,
                MinesweeperRules.adjacentMineCount(puzzle.board, start.mines, puzzle.opening),
            )
        }
    }

    @Test
    fun dealingIsDeterministicFromSeed() {
        val first = engine.initialState(easyFixture)
        val second = engine.initialState(easyFixture)
        assertEquals(first, second)
        val other = engine.initialState(easyFixture.copy(seed = 99L))
        assertFalse(first.mines == other.mines)
    }

    @Test
    fun revealRemainingSafeCellsWins() {
        val start = handmadeEasyState()
        assertFalse(engine.isWon(easyFixture, start))
        val won = revealAllSafe(start)
        assertTrue(engine.isWon(easyFixture, won))
        assertFalse(engine.isLost(easyFixture, won))
        assertNull(won.hitMine)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(won, MinesweeperAction.Flag(firstHidden(won)))
        }
    }

    @Test
    fun revealingAMineLoses() {
        val start = handmadeEasyState()
        val mine = firstHiddenMine(start)
        assertTrue(MinesweeperRules.isRevealLegal(start, mine))
        val lost = engine.applyAction(start, MinesweeperAction.Reveal(mine))
        assertTrue(engine.isLost(easyFixture, lost))
        assertFalse(engine.isWon(easyFixture, lost))
        assertEquals(mine, lost.hitMine)
        assertTrue(lost.revealed[mine.index])
        assertFalse(lost.flagged[mine.index])
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(lost, MinesweeperAction.Reveal(firstHidden(lost)))
        }
    }

    @Test
    fun continueFlagsTheHitMineAndPlayGoesOn() {
        val start = handmadeEasyState()
        val mine = firstHiddenMine(start)
        val lost = engine.applyAction(start, MinesweeperAction.Reveal(mine))
        assertTrue(engine.isLost(easyFixture, lost))

        val continued = engine.applyContinue(lost)
        assertFalse(engine.isLost(easyFixture, continued))
        assertFalse(engine.isWon(easyFixture, continued))
        assertNull(continued.hitMine)
        assertFalse(continued.revealed[mine.index])
        assertTrue(continued.flagged[mine.index])
        assertEquals(9, MinesweeperRules.remainingMines(continued))

        val won = revealAllSafe(continued)
        assertTrue(engine.isWon(easyFixture, won))
        assertTrue(won.flagged[mine.index])
    }

    @Test
    fun continueThrowsWhenNotLost() {
        val start = handmadeEasyState()
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyContinue(start)
        }
        val won = revealAllSafe(start)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyContinue(won)
        }
    }

    @Test
    fun continueCanApplyAfterASecondMineHit() {
        val start = handmadeEasyState()
        val firstMine = firstHiddenMine(start)
        val afterFirst = engine.applyContinue(engine.applyAction(start, MinesweeperAction.Reveal(firstMine)))
        val secondMine = firstHiddenMine(afterFirst)
        val lostAgain = engine.applyAction(afterFirst, MinesweeperAction.Reveal(secondMine))
        assertTrue(engine.isLost(easyFixture, lostAgain))
        val continued = engine.applyContinue(lostAgain)
        assertFalse(engine.isLost(easyFixture, continued))
        assertTrue(continued.flagged[firstMine.index])
        assertTrue(continued.flagged[secondMine.index])
    }

    @Test
    fun flagTogglesOnAHiddenCell() {
        val start = handmadeEasyState()
        val cell = firstHidden(start)
        assertTrue(MinesweeperRules.isFlagLegal(start, cell))
        val flagged = engine.applyAction(start, MinesweeperAction.Flag(cell))
        assertTrue(flagged.flagged[cell.index])
        assertFalse(flagged.revealed[cell.index])
        assertEquals(MinesweeperRules.remainingMines(start) - 1, MinesweeperRules.remainingMines(flagged))
        assertFalse(engine.isLost(easyFixture, flagged))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(flagged, MinesweeperAction.Reveal(cell))
        }
        val unflagged = engine.applyAction(flagged, MinesweeperAction.Flag(cell))
        assertFalse(unflagged.flagged[cell.index])
        assertEquals(start.flagged, unflagged.flagged)
    }

    @Test
    fun flagOnARevealedCellThrows() {
        val start = engine.initialState(easyFixture)
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, MinesweeperAction.Flag(easyFixture.opening))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, MinesweeperAction.Reveal(easyFixture.opening))
        }
    }

    @Test
    fun revealNumberedCellOpensOnlyThatCell() {
        val start = handmadeEasyState()
        val numbered = Cell(34)
        assertFalse(start.revealed[numbered.index])
        assertFalse(start.mines[numbered.index])
        assertTrue(
            MinesweeperRules.adjacentMineCount(start.puzzle.board, start.mines, numbered) > 0,
        )
        val opened = engine.applyAction(start, MinesweeperAction.Reveal(numbered))
        assertTrue(opened.revealed[numbered.index])
        assertEquals(start.revealed.count { it } + 1, opened.revealed.count { it })
        assertFalse(engine.isWon(easyFixture, opened))
        assertFalse(engine.isLost(easyFixture, opened))
    }

    @Test
    fun outOfBoundsActionsThrow() {
        val start = engine.initialState(easyFixture)
        assertFalse(MinesweeperRules.isRevealLegal(start, Cell(64)))
        assertFalse(MinesweeperRules.isFlagLegal(start, Cell(64)))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, MinesweeperAction.Reveal(Cell(64)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, MinesweeperAction.Flag(Cell(64)))
        }
    }

    @Test
    fun overflagMakesRemainingMinesNegative() {
        val start = handmadeEasyState()
        var state = start
        repeat(11) {
            val cell = firstHidden(state)
            state = engine.applyAction(state, MinesweeperAction.Flag(cell))
        }
        assertEquals(-1, MinesweeperRules.remainingMines(state))
        assertFalse(engine.isLost(easyFixture, state))
        assertFalse(engine.isWon(easyFixture, state))
    }

    @Test
    fun bankLineRoundTrips() {
        val encoded = engine.encodePuzzle(easyFixture)
        assertEquals("mi-fixture-8|64|1,0|EASY|d1", encoded)
        assertEquals(easyFixture, engine.decodePuzzle(encoded))

        val expert = MinesweeperPuzzle("mi-ex", Pack.EXPERT, "d4", -7L, Cell(383))
        assertEquals(expert, engine.decodePuzzle(engine.encodePuzzle(expert)))
        assertEquals("mi-ex|384|-7,383|EXPERT|d4", engine.encodePuzzle(expert))
    }

    @Test
    fun malformedBankLineThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("only-three|fields|here")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("mi-bad|64|1,0|MEDIUM|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("mi-bad|64|1|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("mi-bad|64|seed,0|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("mi-bad|64|1,-1|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodePuzzle("mi-bad|64|1,64|EASY|d1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            MinesweeperPuzzle("mi-bad", Pack.EASY, "d1", 1L, Cell(64))
        }
    }

    @Test
    fun decodeRequiresTheOpeningFloodToStayRevealed() {
        val start = engine.initialState(easyFixture)
        assertTrue(start.revealed.any { it })
        val hidden = "0".repeat(start.puzzle.cellCount)
        fun save(revealed: String) = VersionedStateCodec.encode(0x574D5357) { output ->
            output.writeUTF(engine.encodePuzzle(easyFixture))
            output.writeUTF(revealed)
            output.writeUTF(hidden)
            output.writeInt(-1)
        }
        val flood = start.revealed.joinToString("") { if (it) "1" else "0" }
        val otherCell = start.revealed.indices.first { start.revealed[it] && it != start.puzzle.opening.index }
        val oneHidden = flood.replaceRange(otherCell, otherCell + 1, "0")

        assertEquals(start, engine.decodeState(save(flood)))
        assertThrows(IllegalArgumentException::class.java) { engine.decodeState(save(hidden)) }
        assertThrows(IllegalArgumentException::class.java) { engine.decodeState(save(oneHidden)) }
        assertEquals(start, engine.decodeState(engine.encodeState(start)))
    }

    @Test
    fun continueTwiceAcrossSaveAndLoad() {
        val start = unwonEasyDeal()
        val firstMine = firstHiddenMine(start)
        val firstLoss = engine.applyAction(start, MinesweeperAction.Reveal(firstMine))
        val restoredFirstLoss = engine.decodeState(engine.encodeState(firstLoss))
        assertTrue(engine.isLost(start.puzzle, restoredFirstLoss))
        val continued = engine.applyContinue(restoredFirstLoss)
        assertFalse(engine.isLost(start.puzzle, continued))
        assertTrue(continued.flagged[firstMine.index])
        assertFalse(continued.revealed[firstMine.index])

        val secondMine = firstHiddenMine(continued)
        assertTrue(secondMine.index != firstMine.index)
        val secondLoss = engine.applyAction(continued, MinesweeperAction.Reveal(secondMine))
        val restoredSecondLoss = engine.decodeState(engine.encodeState(secondLoss))
        assertTrue(engine.isLost(start.puzzle, restoredSecondLoss))
        val continuedAgain = engine.applyContinue(restoredSecondLoss)
        assertFalse(engine.isLost(start.puzzle, continuedAgain))
        assertTrue(continuedAgain.flagged[firstMine.index])
        assertTrue(continuedAgain.flagged[secondMine.index])

        val opening = MinesweeperRules.openingFlood(start.puzzle, start.mines)
        assertTrue(opening.indices.all { index -> !opening[index] || continuedAgain.revealed[index] })
    }

    @Test
    fun stateCodecRoundTripsMidPlayAndLoss() {
        val start = unwonEasyDeal()
        val flagged = engine.applyAction(start, MinesweeperAction.Flag(firstHidden(start)))
        assertEquals(flagged, engine.decodeState(engine.encodeState(flagged)))

        val lost = engine.applyAction(start, MinesweeperAction.Reveal(firstHiddenMine(start)))
        val restoredLost = engine.decodeState(engine.encodeState(lost))
        assertEquals(lost, restoredLost)
        assertTrue(engine.isLost(start.puzzle, restoredLost))

        val continued = engine.applyContinue(lost)
        assertEquals(continued, engine.decodeState(engine.encodeState(continued)))
    }

    @Test
    fun malformedStateThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(byteArrayOf(1, 2, 3))
        }
        val magic = 0x574D5357
        val start = engine.initialState(easyFixture)
        val revealedBits = start.revealed.joinToString("") { if (it) "1" else "0" }
        val flaggedBits = start.flagged.joinToString("") { if (it) "1" else "0" }

        val wrongLength = VersionedStateCodec.encode(magic) { output ->
            output.writeUTF(engine.encodePuzzle(easyFixture))
            output.writeUTF(revealedBits.dropLast(1))
            output.writeUTF(flaggedBits)
            output.writeInt(-1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(wrongLength)
        }

        val revealedAndFlagged = revealedBits.toCharArray()
        val flaggedCopy = flaggedBits.toCharArray()
        val opened = revealedBits.indexOf('1')
        flaggedCopy[opened] = '1'
        val bothMarks = VersionedStateCodec.encode(magic) { output ->
            output.writeUTF(engine.encodePuzzle(easyFixture))
            output.writeUTF(String(revealedAndFlagged))
            output.writeUTF(String(flaggedCopy))
            output.writeInt(-1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(bothMarks)
        }

        val badHit = VersionedStateCodec.encode(magic) { output ->
            output.writeUTF(engine.encodePuzzle(easyFixture))
            output.writeUTF(revealedBits)
            output.writeUTF(flaggedBits)
            output.writeInt(0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            engine.decodeState(badHit)
        }
    }

    @Test
    fun hintActionIsNullWhenWonLostOrAmbiguousAndReturnsAfterContinue() {
        val puzzle = engine.generate(SplitMix64(1), Pack.EASY)
        val start = engine.initialState(puzzle)
        assertNotNull(engine.hintAction(puzzle, start))

        val won = revealAllSafe(start)
        assertTrue(engine.isWon(puzzle, won))
        assertNull(engine.hintAction(puzzle, won))

        val mine = firstHiddenMine(start)
        val lost = engine.applyAction(start, MinesweeperAction.Reveal(mine))
        assertTrue(engine.isLost(puzzle, lost))
        assertNull(engine.hintAction(puzzle, lost))

        val continued = engine.applyContinue(lost)
        assertFalse(engine.isLost(puzzle, continued))
        var state = continued
        var steps = 0
        while (!engine.isWon(puzzle, state)) {
            assertTrue(steps < puzzle.cellCount, "Hints did not reach a win after Continue")
            val hint = requireNotNull(engine.hintAction(puzzle, state))
            state = engine.applyAction(state, hint)
            assertFalse(engine.isLost(puzzle, state))
            steps++
        }
        assertTrue(engine.isWon(puzzle, state))
        assertNull(engine.hintAction(puzzle, state))

        assertNull(engine.hintAction(easyFixture, handmadeEasyState()))
    }

    /**
     * Easy 8x8 with a mine wall on row 3 plus two cells on row 4.
     * Opening at cell 0 then floods only rows 0-2, so win, loss and Continue
     * do not depend on a SplitMix64 layout.
     */
    private fun handmadeEasyState(): MinesweeperState {
        val mines = MutableList(64) { false }
        for (index in 24..33) mines[index] = true
        val flagged = List(64) { false }
        val revealed = MinesweeperRules.floodReveal(
            easyFixture.board,
            mines,
            List(64) { false },
            flagged,
            easyFixture.opening,
        )
        val state = MinesweeperState(easyFixture, mines.toList(), revealed, flagged, null)
        assertFalse(engine.isLost(easyFixture, state))
        assertFalse(engine.isWon(easyFixture, state))
        assertEquals(24, state.revealed.count { it })
        return state
    }

    private fun unwonEasyDeal(): MinesweeperState {
        for (seed in 1L..500L) {
            val puzzle = easyFixture.copy(seed = seed)
            val start = engine.initialState(puzzle)
            if (!engine.isWon(puzzle, start)) return start
        }
        error("No unwon Easy deal in seeds 1..500")
    }

    private fun revealAllSafe(start: MinesweeperState): MinesweeperState {
        var state = start
        for (index in 0 until state.puzzle.cellCount) {
            if (!state.mines[index] && !state.revealed[index] && !state.flagged[index]) {
                state = engine.applyAction(state, MinesweeperAction.Reveal(Cell(index)))
            }
        }
        return state
    }

    private fun firstHidden(state: MinesweeperState): Cell =
        Cell(
            state.revealed.indices.first { index ->
                !state.revealed[index] && !state.flagged[index]
            },
        )

    private fun firstHiddenMine(state: MinesweeperState): Cell =
        Cell(
            state.mines.indices.first { index ->
                state.mines[index] && !state.revealed[index] && !state.flagged[index]
            },
        )
}
