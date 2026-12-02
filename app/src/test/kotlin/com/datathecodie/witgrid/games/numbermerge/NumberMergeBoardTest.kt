package com.datathecodie.witgrid.games.numbermerge

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NumberMergeBoardTest {
    @Test
    fun paletteRepeatedValuesGetDifferentVisualCycles() {
        assertEquals(0, numberMergePaletteCycle(2, 8))
        assertEquals(1, numberMergePaletteCycle(512, 8))
        assertEquals(0, numberMergePaletteCycle(4, 8))
        assertEquals(1, numberMergePaletteCycle(1024, 8))
    }
}
