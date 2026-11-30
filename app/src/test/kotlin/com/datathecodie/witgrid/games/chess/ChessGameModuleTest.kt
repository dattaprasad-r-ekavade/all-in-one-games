package com.datathecodie.witgrid.games.chess

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.chess.ChessEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.games.GameCategory
import com.datathecodie.witgrid.ui.theme.WitgridColors
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class ChessGameModuleTest {
    @Test
    fun exposesChessAsAnUnregisteredBoardMatchModule() {
        assertSame(ChessEngine, ChessGameModule.engine)
        assertEquals("chess", ChessGameModule.id)
        assertEquals(GameCategory.BOARD, ChessGameModule.category)
        assertEquals(R.string.game_chess, ChessGameModule.nameResourceId)
        assertEquals(R.string.play_rules_chess, ChessGameModule.rulesResourceId)
        assertEquals(R.string.intro_coach_chess, ChessGameModule.introCoachLineResourceId)

        val reference = ChessGameModule.levelRef(Pack.EASY, 1L)
        assertEquals(R.string.intro_coach_chess, reference.introCoachLineResourceId)
        assertNull(ChessGameModule.levelRef(Pack.HARD, 1L).introCoachLineResourceId)
        val match = ChessGameModule.matchFor(reference)
        val initial = ChessGameModule.engine.initialState(match)
        assertEquals(PieceColor.WHITE, initial.board.sideToMove)
        val motif: DrawScope.(WitgridColors) -> Unit = { colors -> drawChessMotif(colors) }
        assertNotNull(motif)
    }
}
