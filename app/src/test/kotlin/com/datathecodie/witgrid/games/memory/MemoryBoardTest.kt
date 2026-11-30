package com.datathecodie.witgrid.games.memory

import com.datathecodie.witgrid.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MemoryBoardTest {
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
