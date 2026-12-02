package com.datathecodie.witgrid.games

import androidx.annotation.StringRes
import com.datathecodie.witgrid.R

/** Display name of a registered game. Every registered game must be listed (a test checks it). */
@StringRes
internal fun gameNameResourceId(gameId: String): Int = when (gameId) {
    "crowns" -> R.string.game_crowns
    "binary" -> R.string.game_binary
    "nonogram" -> R.string.game_nonogram
    "minisudoku" -> R.string.game_minisudoku
    "sudoku" -> R.string.game_sudoku
    "skyscrapers" -> R.string.game_skyscrapers
    "futoshiki" -> R.string.game_futoshiki
    "path" -> R.string.game_path
    "killersudoku" -> R.string.game_killersudoku
    "arrows" -> R.string.game_arrows
    "coloursort" -> R.string.game_coloursort
    "mosaic" -> R.string.game_mosaic
    "klondike" -> R.string.game_klondike
    "tactics" -> R.string.game_tactics
    "spider" -> R.string.game_spider
    "freecell" -> R.string.game_freecell
    "nutsbolts" -> R.string.game_nutsbolts
    "minesweeper" -> R.string.game_minesweeper
    "mazepaint" -> R.string.game_mazepaint
    "blockescape" -> R.string.game_blockescape
    "numbermerge" -> R.string.game_numbermerge
    "yatzy" -> R.string.game_yatzy
    "sliding" -> R.string.game_sliding
    "memory" -> R.string.game_memory
    "shikaku" -> R.string.game_shikaku
    "tictactoe" -> R.string.game_tictactoe
    "fourinrow" -> R.string.game_fourinrow
    "mancala" -> R.string.game_mancala
    "reversi" -> R.string.game_reversi
    "dotsboxes" -> R.string.game_dotsboxes
    "seabattle" -> R.string.game_seabattle
    "checkers" -> R.string.game_checkers
    "chainburst" -> R.string.game_chainburst
    "hearts" -> R.string.game_hearts
    "spades" -> R.string.game_spades
    "crazyeights" -> R.string.game_crazyeights
    "dominoes" -> R.string.game_dominoes
    "ludo" -> R.string.game_ludo
    "chess" -> R.string.game_chess
    "wordsearch" -> R.string.game_wordsearch
    "hangman" -> R.string.game_hangman
    else -> R.string.game_unknown
}
