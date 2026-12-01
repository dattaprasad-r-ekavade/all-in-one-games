package com.datathecodie.witgrid.ui.screens.play

import com.datathecodie.witgrid.engine.arrows.ArrowsState
import com.datathecodie.witgrid.engine.binary.BinaryState
import com.datathecodie.witgrid.engine.coloursort.ColourSortState
import com.datathecodie.witgrid.engine.crowns.CrownsState
import com.datathecodie.witgrid.engine.futoshiki.FutoshikiState
import com.datathecodie.witgrid.engine.klondike.KlondikeState
import com.datathecodie.witgrid.engine.killersudoku.KillerSudokuState
import com.datathecodie.witgrid.engine.mosaic.MosaicState
import com.datathecodie.witgrid.engine.minisudoku.MiniSudokuState
import com.datathecodie.witgrid.engine.nonogram.NonogramState
import com.datathecodie.witgrid.engine.path.PathState
import com.datathecodie.witgrid.engine.skyscrapers.SkyscrapersState
import com.datathecodie.witgrid.engine.sudoku.SudokuState
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlayPuzzleStatusTest {
    @Test
    fun hidesCellProgressForEveryCountedPlayGameAndKeepsOtherStatuses() {
        val hiddenStatuses = listOf(
            BinaryState::class.java,
            MiniSudokuState::class.java,
            NonogramState::class.java,
            SkyscrapersState::class.java,
            KillerSudokuState::class.java,
            SudokuState::class.java,
            FutoshikiState::class.java,
            PathState::class.java,
            ArrowsState::class.java,
            ColourSortState::class.java,
            KlondikeState::class.java,
            MosaicState::class.java,
        )
        hiddenStatuses.forEach { assertFalse(shouldShowCellProgressStatus(it)) }
        assertTrue(shouldShowCellProgressStatus(CrownsState::class.java))
        assertTrue(shouldShowCellProgressStatus(Any::class.java))
    }
}
