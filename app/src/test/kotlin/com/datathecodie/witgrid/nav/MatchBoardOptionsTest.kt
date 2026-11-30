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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MatchBoardOptionsTest {
    @Test
    fun eachOfTheFourteenMappingsFollowsBothSettingValues() {
        val samples = listOf(
            AppSettings(hapticsEnabled = false, reduceMotion = true),
            AppSettings(hapticsEnabled = true, reduceMotion = false),
        )
        assertEquals(2, samples.size)
        for (settings in samples) {
            assertEquals(
                TicTacToeBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                ticTacToeBoardOptionsFromSettings(settings),
            )
            assertEquals(
                FourInRowBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                fourInRowBoardOptionsFromSettings(settings),
            )
            assertEquals(
                MancalaBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                mancalaBoardOptionsFromSettings(settings),
            )
            assertEquals(
                ReversiBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                reversiBoardOptionsFromSettings(settings),
            )
            assertEquals(
                DotsBoxesBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                dotsBoxesBoardOptionsFromSettings(settings),
            )
            assertEquals(
                SeaBattleBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                seaBattleBoardOptionsFromSettings(settings),
            )
            assertEquals(
                CheckersBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                checkersBoardOptionsFromSettings(settings),
            )
            assertEquals(
                ChainBurstBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                chainBurstBoardOptionsFromSettings(settings),
            )
            assertEquals(
                HeartsBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                heartsBoardOptionsFromSettings(settings),
            )
            assertEquals(
                SpadesBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                spadesBoardOptionsFromSettings(settings),
            )
            assertEquals(
                CrazyEightsBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                crazyEightsBoardOptionsFromSettings(settings),
            )
            assertEquals(
                DominoesBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                dominoesBoardOptionsFromSettings(settings),
            )
            assertEquals(
                LudoBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                ludoBoardOptionsFromSettings(settings),
            )
            assertEquals(
                ChessBoardOptions(
                    hapticsEnabled = settings.hapticsEnabled,
                    reduceMotion = settings.reduceMotion,
                ),
                chessBoardOptionsFromSettings(settings),
            )
        }
    }
}
