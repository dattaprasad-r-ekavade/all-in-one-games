package com.datathecodie.witgrid.ui.preview

import androidx.compose.ui.graphics.drawscope.DrawScope
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsState
import com.datathecodie.witgrid.engine.shikaku.ShikakuState
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.engine.spider.SpiderState
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.engine.yatzy.YatzyState
import com.datathecodie.witgrid.games.blockescape.drawBlockEscapeMotif
import com.datathecodie.witgrid.games.blockescape.drawBlockEscapeThumbnail
import com.datathecodie.witgrid.games.chainburst.drawChainBurstMotif
import com.datathecodie.witgrid.games.checkers.drawCheckersMotif
import com.datathecodie.witgrid.games.chess.drawChessMotif
import com.datathecodie.witgrid.games.crazyeights.drawCrazyEightsMotif
import com.datathecodie.witgrid.games.dominoes.drawDominoesMotif
import com.datathecodie.witgrid.games.dotsboxes.drawDotsBoxesMotif
import com.datathecodie.witgrid.games.fourinrow.drawFourInRowMotif
import com.datathecodie.witgrid.games.freecell.drawFreeCellMotif
import com.datathecodie.witgrid.games.freecell.drawFreeCellThumbnail
import com.datathecodie.witgrid.games.hangman.drawHangmanMotif
import com.datathecodie.witgrid.games.hangman.drawHangmanThumbnail
import com.datathecodie.witgrid.games.hearts.drawHeartsMotif
import com.datathecodie.witgrid.games.ludo.drawLudoMotif
import com.datathecodie.witgrid.games.mancala.drawMancalaMotif
import com.datathecodie.witgrid.games.mazepaint.drawMazePaintMotif
import com.datathecodie.witgrid.games.mazepaint.drawMazePaintThumbnail
import com.datathecodie.witgrid.games.memory.drawMemoryMotif
import com.datathecodie.witgrid.games.memory.drawMemoryThumbnail
import com.datathecodie.witgrid.games.minesweeper.drawMinesweeperMotif
import com.datathecodie.witgrid.games.minesweeper.drawMinesweeperThumbnail
import com.datathecodie.witgrid.games.numbermerge.drawNumberMergeMotif
import com.datathecodie.witgrid.games.numbermerge.drawNumberMergeThumbnail
import com.datathecodie.witgrid.games.nutsbolts.drawNutsBoltsMotif
import com.datathecodie.witgrid.games.nutsbolts.drawNutsBoltsThumbnail
import com.datathecodie.witgrid.games.reversi.drawReversiMotif
import com.datathecodie.witgrid.games.seabattle.drawSeaBattleMotif
import com.datathecodie.witgrid.games.shikaku.drawShikakuMotif
import com.datathecodie.witgrid.games.shikaku.drawShikakuThumbnail
import com.datathecodie.witgrid.games.sliding.drawSlidingMotif
import com.datathecodie.witgrid.games.sliding.drawSlidingThumbnail
import com.datathecodie.witgrid.games.spades.drawSpadesMotif
import com.datathecodie.witgrid.games.spider.drawSpiderMotif
import com.datathecodie.witgrid.games.spider.drawSpiderThumbnail
import com.datathecodie.witgrid.games.tictactoe.drawTicTacToeMotif
import com.datathecodie.witgrid.games.wordsearch.drawWordSearchMotif
import com.datathecodie.witgrid.games.wordsearch.drawWordSearchThumbnail
import com.datathecodie.witgrid.games.yatzy.drawYatzyMotif
import com.datathecodie.witgrid.games.yatzy.drawYatzyThumbnail
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** Home pictures that a game draws itself. The launch games use [GameMotif] instead. */
internal val gameMotifs: Map<String, DrawScope.(WitgridColors) -> Unit> = mapOf(
    "spider" to { colors -> drawSpiderMotif(colors) },
    "freecell" to { colors -> drawFreeCellMotif(colors) },
    "nutsbolts" to { colors -> drawNutsBoltsMotif(colors) },
    "minesweeper" to { colors -> drawMinesweeperMotif(colors) },
    "mazepaint" to { colors -> drawMazePaintMotif(colors) },
    "blockescape" to { colors -> drawBlockEscapeMotif(colors) },
    "numbermerge" to { colors -> drawNumberMergeMotif(colors) },
    "yatzy" to { colors -> drawYatzyMotif(colors) },
    "sliding" to { colors -> drawSlidingMotif(colors) },
    "memory" to { colors -> drawMemoryMotif(colors) },
    "shikaku" to { colors -> drawShikakuMotif(colors) },
    "tictactoe" to { colors -> drawTicTacToeMotif(colors) },
    "fourinrow" to { colors -> drawFourInRowMotif(colors) },
    "mancala" to { colors -> drawMancalaMotif(colors) },
    "reversi" to { colors -> drawReversiMotif(colors) },
    "dotsboxes" to { colors -> drawDotsBoxesMotif(colors) },
    "seabattle" to { colors -> drawSeaBattleMotif(colors) },
    "checkers" to { colors -> drawCheckersMotif(colors) },
    "chainburst" to { colors -> drawChainBurstMotif(colors) },
    "hearts" to { colors -> drawHeartsMotif(colors) },
    "spades" to { colors -> drawSpadesMotif(colors) },
    "crazyeights" to { colors -> drawCrazyEightsMotif(colors) },
    "dominoes" to { colors -> drawDominoesMotif(colors) },
    "ludo" to { colors -> drawLudoMotif(colors) },
    "chess" to { colors -> drawChessMotif(colors) },
    "wordsearch" to { colors -> drawWordSearchMotif(colors) },
    "hangman" to { colors -> drawHangmanMotif(colors) },
)

/** Draws a saved state with the picture of its own game; false when the game has none. */
internal fun DrawScope.drawGameThumbnail(state: Any, colors: WitgridColors): Boolean {
    when (state) {
        is SpiderState -> drawSpiderThumbnail(state, colors)
        is FreeCellState -> drawFreeCellThumbnail(state, colors)
        is NutsBoltsState -> drawNutsBoltsThumbnail(state, colors)
        is MinesweeperState -> drawMinesweeperThumbnail(state, colors)
        is MazePaintState -> drawMazePaintThumbnail(state, colors)
        is BlockEscapeState -> drawBlockEscapeThumbnail(state, colors)
        is NumberMergeState -> drawNumberMergeThumbnail(state, colors)
        is YatzyState -> drawYatzyThumbnail(state, colors)
        is SlidingState -> drawSlidingThumbnail(state, colors)
        is MemoryState -> drawMemoryThumbnail(state, colors)
        is ShikakuState -> drawShikakuThumbnail(state, colors)
        is WordSearchState -> drawWordSearchThumbnail(state, colors)
        is HangmanState -> drawHangmanThumbnail(state, colors)
        else -> return false
    }
    return true
}
