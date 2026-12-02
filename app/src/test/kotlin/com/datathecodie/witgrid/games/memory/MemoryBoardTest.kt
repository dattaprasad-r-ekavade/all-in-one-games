package com.datathecodie.witgrid.games.memory

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemoryState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MemoryBoardTest {
    @Test
    fun repeatedSymbolShapesGetCountableMarks() {
        assertEquals(listOf(1, 2, 3), (0..2).map { memorySymbolMarkCount(it * 6) })
    }

    @Test
    fun remainingFlipsIncludeContinuesAndHideForUnlimitedDeals() {
        val limited = MemoryPuzzle("limited", Pack.HARD, "d1", 6, 4, 1, flipLimit = 36)
        val state = MemoryState(limited, List(24) { false }, List(24) { false }, flipCount = 20, extraFlips = 5)
        assertEquals(21, memoryRemainingFlips(state))

        val unlimited = limited.copy(flipLimit = null)
        assertEquals(null, memoryRemainingFlips(MemoryState(unlimited, List(24) { false }, List(24) { false }, 0)))
    }

    @Test
    fun memoryCardLabelChoosesResourceAndOneBasedArgumentsForEachCardState() {
        assertEquals(
            MemoryCardLabel(R.string.memory_card_matched_accessibility_label, listOf(4, 7)),
            memoryCardLabel(cellIndex = 3, symbol = 6, isFaceUp = true, isMatched = true),
        )
        assertEquals(
            MemoryCardLabel(R.string.memory_card_matched_accessibility_label, listOf(4, 7)),
            memoryCardLabel(cellIndex = 3, symbol = 6, isFaceUp = false, isMatched = true),
        )
        assertEquals(
            MemoryCardLabel(R.string.memory_card_face_up_accessibility_label, listOf(2, 5)),
            memoryCardLabel(cellIndex = 1, symbol = 4, isFaceUp = true, isMatched = false),
        )
        assertEquals(
            MemoryCardLabel(R.string.memory_card_face_down_accessibility_label, listOf(9)),
            memoryCardLabel(cellIndex = 8, symbol = 4, isFaceUp = false, isMatched = false),
        )
    }
}
