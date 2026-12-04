package com.datathecodie.witgrid.ui.howtoplay

import com.datathecodie.witgrid.R

object HowToPlayContent {
    private val content = mapOf(
        "crowns" to HowToPlay(R.string.htp_crowns_goal, listOf(R.string.htp_crowns_step_1, R.string.htp_crowns_step_2, R.string.htp_crowns_step_3, R.string.htp_crowns_step_4, R.string.htp_crowns_step_5)),
        "binary" to HowToPlay(R.string.htp_binary_goal, listOf(R.string.htp_binary_step_1, R.string.htp_binary_step_2, R.string.htp_binary_step_3, R.string.htp_binary_step_4)),
        "nonogram" to HowToPlay(R.string.htp_nonogram_goal, listOf(R.string.htp_nonogram_step_1, R.string.htp_nonogram_step_2, R.string.htp_nonogram_step_3)),
        "minisudoku" to HowToPlay(R.string.htp_minisudoku_goal, listOf(R.string.htp_minisudoku_step_1, R.string.htp_minisudoku_step_2, R.string.htp_minisudoku_step_3)),
        "sudoku" to HowToPlay(R.string.htp_sudoku_goal, listOf(R.string.htp_sudoku_step_1, R.string.htp_sudoku_step_2, R.string.htp_sudoku_step_3)),
        "skyscrapers" to HowToPlay(R.string.htp_skyscrapers_goal, listOf(R.string.htp_skyscrapers_step_1, R.string.htp_skyscrapers_step_2, R.string.htp_skyscrapers_step_3)),
        "futoshiki" to HowToPlay(R.string.htp_futoshiki_goal, listOf(R.string.htp_futoshiki_step_1, R.string.htp_futoshiki_step_2, R.string.htp_futoshiki_step_3)),
        "path" to HowToPlay(R.string.htp_path_goal, listOf(R.string.htp_path_step_1, R.string.htp_path_step_2, R.string.htp_path_step_3)),
        "killersudoku" to HowToPlay(R.string.htp_killersudoku_goal, listOf(R.string.htp_killersudoku_step_1, R.string.htp_killersudoku_step_2, R.string.htp_killersudoku_step_3, R.string.htp_killersudoku_step_4)),
        "mosaic" to HowToPlay(R.string.htp_mosaic_goal, listOf(R.string.htp_mosaic_step_1, R.string.htp_mosaic_step_2, R.string.htp_mosaic_step_3)),
        "tactics" to HowToPlay(R.string.htp_tactics_goal, listOf(R.string.htp_tactics_step_1, R.string.htp_tactics_step_2, R.string.htp_tactics_step_3)),
        "coloursort" to HowToPlay(R.string.htp_coloursort_goal, listOf(R.string.htp_coloursort_step_1, R.string.htp_coloursort_step_2, R.string.htp_coloursort_step_3)),
        "arrows" to HowToPlay(R.string.htp_arrows_goal, listOf(R.string.htp_arrows_step_1, R.string.htp_arrows_step_2, R.string.htp_arrows_step_3)),
        "klondike" to HowToPlay(R.string.htp_klondike_goal, listOf(R.string.htp_klondike_step_1, R.string.htp_klondike_step_2, R.string.htp_klondike_step_3)),
        "blockescape" to HowToPlay(R.string.htp_blockescape_goal, listOf(R.string.htp_blockescape_step_1, R.string.htp_blockescape_step_2, R.string.htp_blockescape_step_3)),
        "freecell" to HowToPlay(R.string.htp_freecell_goal, listOf(R.string.htp_freecell_step_1, R.string.htp_freecell_step_2, R.string.htp_freecell_step_3, R.string.htp_freecell_step_4)),
        "hangman" to HowToPlay(R.string.htp_hangman_goal, listOf(R.string.htp_hangman_step_1, R.string.htp_hangman_step_2, R.string.htp_hangman_step_3)),
        "mazepaint" to HowToPlay(R.string.htp_mazepaint_goal, listOf(R.string.htp_mazepaint_step_1, R.string.htp_mazepaint_step_2, R.string.htp_mazepaint_step_3)),
        "memory" to HowToPlay(R.string.htp_memory_goal, listOf(R.string.htp_memory_step_1, R.string.htp_memory_step_2, R.string.htp_memory_step_3, R.string.htp_memory_step_4)),
        "minesweeper" to HowToPlay(R.string.htp_minesweeper_goal, listOf(R.string.htp_minesweeper_step_1, R.string.htp_minesweeper_step_2, R.string.htp_minesweeper_step_3)),
        "numbermerge" to HowToPlay(R.string.htp_numbermerge_goal, listOf(R.string.htp_numbermerge_step_1, R.string.htp_numbermerge_step_2, R.string.htp_numbermerge_step_3)),
        "nutsbolts" to HowToPlay(R.string.htp_nutsbolts_goal, listOf(R.string.htp_nutsbolts_step_1, R.string.htp_nutsbolts_step_2, R.string.htp_nutsbolts_step_3)),
        "shikaku" to HowToPlay(R.string.htp_shikaku_goal, listOf(R.string.htp_shikaku_step_1, R.string.htp_shikaku_step_2, R.string.htp_shikaku_step_3)),
        "sliding" to HowToPlay(R.string.htp_sliding_goal, listOf(R.string.htp_sliding_step_1, R.string.htp_sliding_step_2, R.string.htp_sliding_step_3)),
        "spider" to HowToPlay(R.string.htp_spider_goal, listOf(R.string.htp_spider_step_1, R.string.htp_spider_step_2, R.string.htp_spider_step_3, R.string.htp_spider_step_4)),
        "wordsearch" to HowToPlay(R.string.htp_wordsearch_goal, listOf(R.string.htp_wordsearch_step_1, R.string.htp_wordsearch_step_2, R.string.htp_wordsearch_step_3)),
        "yatzy" to HowToPlay(R.string.htp_yatzy_goal, listOf(R.string.htp_yatzy_step_1, R.string.htp_yatzy_step_2, R.string.htp_yatzy_step_3, R.string.htp_yatzy_step_4)),
        "chainburst" to HowToPlay(R.string.htp_chainburst_goal, listOf(R.string.htp_chainburst_step_1, R.string.htp_chainburst_step_2, R.string.htp_chainburst_step_3)),
        "checkers" to HowToPlay(R.string.htp_checkers_goal, listOf(R.string.htp_checkers_step_1, R.string.htp_checkers_step_2, R.string.htp_checkers_step_3, R.string.htp_checkers_step_4, R.string.htp_checkers_step_5)),
        "chess" to HowToPlay(R.string.htp_chess_goal, listOf(R.string.htp_chess_step_1, R.string.htp_chess_step_2, R.string.htp_chess_step_3, R.string.htp_chess_step_4, R.string.htp_chess_step_5)),
        "crazyeights" to HowToPlay(R.string.htp_crazyeights_goal, listOf(R.string.htp_crazyeights_step_1, R.string.htp_crazyeights_step_2, R.string.htp_crazyeights_step_3, R.string.htp_crazyeights_step_4)),
        "dominoes" to HowToPlay(R.string.htp_dominoes_goal, listOf(R.string.htp_dominoes_step_1, R.string.htp_dominoes_step_2, R.string.htp_dominoes_step_3)),
        "dotsboxes" to HowToPlay(R.string.htp_dotsboxes_goal, listOf(R.string.htp_dotsboxes_step_1, R.string.htp_dotsboxes_step_2, R.string.htp_dotsboxes_step_3)),
        "fourinrow" to HowToPlay(R.string.htp_fourinrow_goal, listOf(R.string.htp_fourinrow_step_1, R.string.htp_fourinrow_step_2, R.string.htp_fourinrow_step_3)),
        "hearts" to HowToPlay(R.string.htp_hearts_goal, listOf(R.string.htp_hearts_step_1, R.string.htp_hearts_step_2, R.string.htp_hearts_step_3, R.string.htp_hearts_step_4, R.string.htp_hearts_step_5)),
        "ludo" to HowToPlay(R.string.htp_ludo_goal, listOf(R.string.htp_ludo_step_1, R.string.htp_ludo_step_2, R.string.htp_ludo_step_3, R.string.htp_ludo_step_4)),
        "mancala" to HowToPlay(R.string.htp_mancala_goal, listOf(R.string.htp_mancala_step_1, R.string.htp_mancala_step_2, R.string.htp_mancala_step_3)),
        "reversi" to HowToPlay(R.string.htp_reversi_goal, listOf(R.string.htp_reversi_step_1, R.string.htp_reversi_step_2, R.string.htp_reversi_step_3)),
        "seabattle" to HowToPlay(R.string.htp_seabattle_goal, listOf(R.string.htp_seabattle_step_1, R.string.htp_seabattle_step_2, R.string.htp_seabattle_step_3)),
        "spades" to HowToPlay(R.string.htp_spades_goal, listOf(R.string.htp_spades_step_1, R.string.htp_spades_step_2, R.string.htp_spades_step_3, R.string.htp_spades_step_4)),
        "tictactoe" to HowToPlay(R.string.htp_tictactoe_goal, listOf(R.string.htp_tictactoe_step_1, R.string.htp_tictactoe_step_2, R.string.htp_tictactoe_step_3, R.string.htp_tictactoe_step_4)),
    )

    val gameIds: Set<String> = content.keys

    fun forGame(gameId: String): HowToPlay? = content[gameId]
}
