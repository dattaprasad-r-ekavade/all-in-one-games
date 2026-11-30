package com.datathecodie.witgrid.nav

import com.datathecodie.witgrid.data.settings.AppSettings
import com.datathecodie.witgrid.games.chainburst.ChainBurstBoardOptions
import com.datathecodie.witgrid.games.checkers.CheckersBoardOptions
import com.datathecodie.witgrid.games.chess.ChessBoardOptions
import com.datathecodie.witgrid.games.crazyeights.CrazyEightsBoardOptions
import com.datathecodie.witgrid.games.dominoes.DominoesBoardOptions
import com.datathecodie.witgrid.games.dotsboxes.DotsBoxesBoardOptions
import com.datathecodie.witgrid.games.fourinrow.FourInRowBoardOptions
import com.datathecodie.witgrid.games.hearts.HeartsBoardOptions
import com.datathecodie.witgrid.games.ludo.LudoBoardOptions
import com.datathecodie.witgrid.games.mancala.MancalaBoardOptions
import com.datathecodie.witgrid.games.reversi.ReversiBoardOptions
import com.datathecodie.witgrid.games.seabattle.SeaBattleBoardOptions
import com.datathecodie.witgrid.games.spades.SpadesBoardOptions
import com.datathecodie.witgrid.games.tictactoe.TicTacToeBoardOptions

/** Map player settings to TicTacToeBoardOptions for the match route. */
internal fun ticTacToeBoardOptionsFromSettings(settings: AppSettings): TicTacToeBoardOptions =
    TicTacToeBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to FourInRowBoardOptions for the match route. */
internal fun fourInRowBoardOptionsFromSettings(settings: AppSettings): FourInRowBoardOptions =
    FourInRowBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to MancalaBoardOptions for the match route. */
internal fun mancalaBoardOptionsFromSettings(settings: AppSettings): MancalaBoardOptions =
    MancalaBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to ReversiBoardOptions for the match route. */
internal fun reversiBoardOptionsFromSettings(settings: AppSettings): ReversiBoardOptions =
    ReversiBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to DotsBoxesBoardOptions for the match route. */
internal fun dotsBoxesBoardOptionsFromSettings(settings: AppSettings): DotsBoxesBoardOptions =
    DotsBoxesBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to SeaBattleBoardOptions for the match route. */
internal fun seaBattleBoardOptionsFromSettings(settings: AppSettings): SeaBattleBoardOptions =
    SeaBattleBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to CheckersBoardOptions for the match route. */
internal fun checkersBoardOptionsFromSettings(settings: AppSettings): CheckersBoardOptions =
    CheckersBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to ChainBurstBoardOptions for the match route. */
internal fun chainBurstBoardOptionsFromSettings(settings: AppSettings): ChainBurstBoardOptions =
    ChainBurstBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to HeartsBoardOptions for the match route. */
internal fun heartsBoardOptionsFromSettings(settings: AppSettings): HeartsBoardOptions =
    HeartsBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to SpadesBoardOptions for the match route. */
internal fun spadesBoardOptionsFromSettings(settings: AppSettings): SpadesBoardOptions =
    SpadesBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to CrazyEightsBoardOptions for the match route. */
internal fun crazyEightsBoardOptionsFromSettings(settings: AppSettings): CrazyEightsBoardOptions =
    CrazyEightsBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to DominoesBoardOptions for the match route. */
internal fun dominoesBoardOptionsFromSettings(settings: AppSettings): DominoesBoardOptions =
    DominoesBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to LudoBoardOptions for the match route. */
internal fun ludoBoardOptionsFromSettings(settings: AppSettings): LudoBoardOptions =
    LudoBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )

/** Map player settings to ChessBoardOptions for the match route. */
internal fun chessBoardOptionsFromSettings(settings: AppSettings): ChessBoardOptions =
    ChessBoardOptions(
        hapticsEnabled = settings.hapticsEnabled,
        reduceMotion = settings.reduceMotion,
    )
