package com.datathecodie.witgrid.games.mazepaint

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.mazepaint.MazePaintCodec
import com.datathecodie.witgrid.engine.mazepaint.MazePaintDirection
import com.datathecodie.witgrid.engine.mazepaint.MazePaintPuzzle
import com.datathecodie.witgrid.engine.mazepaint.Roll
import com.datathecodie.witgrid.games.BankSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.InputStream

class MazePaintGameModuleTest {
    @Test
    fun swipeRollsFixtureToCompletionThroughGameModule() {
        val puzzle = MazePaintPuzzle(
            bankId = "mp-easy-fixture",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 2,
            height = 1,
            startCell = 0,
            wallCells = emptySet(),
        )
        val bank = FakeBankSource(
            mapOf("bank/mazepaint-easy.txt.gz" to MazePaintCodec.encodePuzzle(puzzle)),
        )
        val module = MazePaintGameModule
        val level = module.loadLevel(module.firstLevelRef(Pack.EASY, bank), bank)
        var state = module.newState(level)

        assertFalse(module.isWon(level, state))
        val direction = MazePaintBoardInput.directionForSwipe(
            horizontal = 100f,
            vertical = 2f,
            threshold = 24f,
        ) ?: error("Fixture swipe should resolve to a direction")
        assertEquals(MazePaintDirection.RIGHT, direction)
        assertTrue(MazePaintBoardInput.canRoll(puzzle, state, direction))
        state = module.applyAction(state, Roll(direction))

        assertTrue(module.isWon(level, state))
        assertFalse(module.isLost(level, state))
    }

    @Test
    fun swipeMappingRejectsShortGesturesAndStationaryRolls() {
        assertEquals(null, MazePaintBoardInput.directionForSwipe(horizontal = 8f, vertical = 3f, threshold = 24f))
        assertEquals(
            MazePaintDirection.UP,
            MazePaintBoardInput.directionForSwipe(horizontal = 2f, vertical = -80f, threshold = 24f),
        )

        val puzzle = MazePaintPuzzle(
            bankId = "mp-single-cell",
            pack = Pack.EASY,
            difficulty = "d1",
            width = 1,
            height = 1,
            startCell = 0,
            wallCells = emptySet(),
        )
        val state = MazePaintGameModule.engine.initialState(puzzle)
        assertFalse(MazePaintBoardInput.canRoll(puzzle, state, MazePaintDirection.RIGHT))
    }

    private class FakeBankSource(private val files: Map<String, String>) : BankSource {
        override fun open(path: String): InputStream {
            val text = files[path] ?: throw FileNotFoundException(path)
            return ByteArrayInputStream("$text\n".toByteArray(Charsets.UTF_8))
        }
    }
}
