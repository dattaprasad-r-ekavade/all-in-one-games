package com.datathecodie.witgrid.games

import com.datathecodie.witgrid.games.chainburst.ChainBurstGameModule
import com.datathecodie.witgrid.games.checkers.CheckersGameModule
import com.datathecodie.witgrid.games.chess.ChessGameModule
import com.datathecodie.witgrid.games.crazyeights.CrazyEightsGameModule
import com.datathecodie.witgrid.games.dominoes.DominoesGameModule
import com.datathecodie.witgrid.games.dotsboxes.DotsBoxesGameModule
import com.datathecodie.witgrid.games.fourinrow.FourInRowGameModule
import com.datathecodie.witgrid.games.hearts.HeartsGameModule
import com.datathecodie.witgrid.games.ludo.LudoGameModule
import com.datathecodie.witgrid.games.mancala.MancalaGameModule
import com.datathecodie.witgrid.games.reversi.ReversiGameModule
import com.datathecodie.witgrid.games.seabattle.SeaBattleGameModule
import com.datathecodie.witgrid.games.spades.SpadesGameModule
import com.datathecodie.witgrid.games.tictactoe.TicTacToeGameModule

/** Family C catalog: the games against the computer, in Home order. */
object MatchRegistry {
    val games: List<MatchGameModule<*, *, *>> = listOf(
        TicTacToeGameModule,
        FourInRowGameModule,
        MancalaGameModule,
        ReversiGameModule,
        DotsBoxesGameModule,
        SeaBattleGameModule,
        CheckersGameModule,
        ChainBurstGameModule,
        HeartsGameModule,
        SpadesGameModule,
        CrazyEightsGameModule,
        DominoesGameModule,
        LudoGameModule,
        ChessGameModule,
    )

    private val gamesById = games.associateBy { it.id }

    fun find(gameId: String): MatchGameModule<*, *, *>? = gamesById[gameId]
}
