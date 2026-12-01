package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.binary.BinaryState
import com.datathecodie.witgrid.engine.arrows.ArrowsState
import com.datathecodie.witgrid.engine.coloursort.ColourSortState
import com.datathecodie.witgrid.engine.core.Mark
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
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.TacticsState

@Composable
internal fun playPuzzleStatus(state: Any): String? {
    if (!shouldShowCellProgressStatus(state.javaClass)) return null
    return when (state) {
    is CrownsState -> stringResource(R.string.play_crowns_count, state.marks.count { it == Mark.FILLED }, state.puzzle.size)
    is BinaryState, is MiniSudokuState, is NonogramState, is SkyscrapersState,
    is KillerSudokuState, is SudokuState, is FutoshikiState, is PathState,
    is ArrowsState, is ColourSortState, is KlondikeState, is MosaicState -> null
    is TacticsState -> {
        val copy = tacticsStatusCopy(state)
        stringResource(
            R.string.play_tactics_status,
            stringResource(if (copy.whiteToMove) R.string.play_tactics_white else R.string.play_tactics_black),
            copy.mateRemaining,
        )
    }
    else -> null
}
}

internal fun shouldShowCellProgressStatus(stateType: Class<*>): Boolean = listOf(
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
).none { it.isAssignableFrom(stateType) }

internal data class TacticsStatusCopy(
    val whiteToMove: Boolean,
    val mateRemaining: Int,
)

internal fun tacticsStatusCopy(state: TacticsState): TacticsStatusCopy = TacticsStatusCopy(
    whiteToMove = state.currentBoard.sideToMove == PieceColor.WHITE,
    mateRemaining = tacticsMateRemaining(state.puzzle.mateIn, state.completedPlayerMoves.size),
)

internal fun tacticsMateRemaining(mateIn: Int, completedPlayerMoves: Int): Int =
    (mateIn - completedPlayerMoves).coerceAtLeast(1)
