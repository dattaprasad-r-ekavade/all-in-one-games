package com.datathecodie.witgrid.ui.howtoplay

import com.datathecodie.witgrid.R

object HowToPlayContent {
    private val content = mapOf(
        "crowns" to HowToPlay(R.string.htp_crowns_goal, listOf(R.string.htp_crowns_step_1, R.string.htp_crowns_step_2, R.string.htp_crowns_step_3, R.string.htp_crowns_step_4)),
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
    )

    val gameIds: Set<String> = content.keys

    fun forGame(gameId: String): HowToPlay? = content[gameId]
}
