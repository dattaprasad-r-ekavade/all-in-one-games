package com.datathecodie.witgrid.domain.config

object ConfigKeys {
    const val INTERSTITIAL_ENABLED = "interstitial_enabled"
    const val INTERSTITIAL_MIN_GAP_SEC = "interstitial_min_gap_sec"
    const val INTERSTITIAL_SKIP_FIRST_SESSION = "interstitial_skip_first_session"
    const val FREE_HINTS_PER_DAY = "free_hints_per_day"
    const val OFFLINE_FREE_HINTS_PER_DAY = "offline_free_hints_per_day"
    const val MISTAKE_LIMIT_DEFAULT = "mistake_limit_default"
    const val MISTAKE_LIMIT_COUNT = "mistake_limit_count"
    const val STREAK_FREE_FREEZES_PER_WEEK = "streak_free_freezes_per_week"
    const val PREMIUM_OFFER_ON_AD_FAIL = "premium_offer_on_ad_fail"
    const val BANNER_ENABLED = "banner_enabled"
    const val BANNER_MIN_UPTIME_SEC = "banner_min_uptime_sec"

    private val booleanDefaults = mapOf(
        INTERSTITIAL_ENABLED to true,
        INTERSTITIAL_SKIP_FIRST_SESSION to true,
        MISTAKE_LIMIT_DEFAULT to false,
        PREMIUM_OFFER_ON_AD_FAIL to true,
        BANNER_ENABLED to true,
    )

    private val integerDefaults = mapOf(
        INTERSTITIAL_MIN_GAP_SEC to 90,
        // Plan 8.1a: no banner before 90 s of foreground time in this process.
        BANNER_MIN_UPTIME_SEC to 90,
        "interstitial_levels_crowns" to 1,
        "interstitial_levels_binary" to 2,
        "interstitial_levels_nonogram" to 1,
        "interstitial_levels_nonogram_5x5" to 2,
        "interstitial_levels_minisudoku" to 2,
        // Launch catalog: plan 8.1 values; Futoshiki, Skyscrapers, Mosaic and Killer Sudoku match their GameModule rules.
        "interstitial_levels_sudoku" to 1,
        "interstitial_levels_killersudoku" to 1,
        "interstitial_levels_futoshiki" to 2,
        "interstitial_levels_skyscrapers" to 2,
        "interstitial_levels_mosaic" to 2,
        "interstitial_levels_path" to 2,
        "interstitial_levels_coloursort" to 2,
        "interstitial_levels_arrows" to 2,
        "interstitial_levels_klondike" to 1,
        "interstitial_levels_tactics" to 2,
        // Expansion games: plan 17.3 values; a match is one level, and the two shortest match games use 2.
        "interstitial_levels_spider" to 1,
        "interstitial_levels_freecell" to 1,
        "interstitial_levels_nutsbolts" to 2,
        "interstitial_levels_minesweeper" to 2,
        "interstitial_levels_mazepaint" to 2,
        "interstitial_levels_blockescape" to 2,
        "interstitial_levels_numbermerge" to 1,
        "interstitial_levels_yatzy" to 1,
        "interstitial_levels_sliding" to 2,
        "interstitial_levels_memory" to 2,
        "interstitial_levels_shikaku" to 2,
        "interstitial_levels_tictactoe" to 2,
        "interstitial_levels_fourinrow" to 2,
        "interstitial_levels_mancala" to 1,
        "interstitial_levels_reversi" to 1,
        "interstitial_levels_dotsboxes" to 1,
        "interstitial_levels_seabattle" to 1,
        "interstitial_levels_checkers" to 1,
        "interstitial_levels_chainburst" to 1,
        "interstitial_levels_hearts" to 1,
        "interstitial_levels_spades" to 1,
        "interstitial_levels_crazyeights" to 1,
        "interstitial_levels_dominoes" to 1,
        "interstitial_levels_ludo" to 1,
        "interstitial_levels_chess" to 1,
        "interstitial_levels_wordsearch" to 2,
        "interstitial_levels_hangman" to 2,
        FREE_HINTS_PER_DAY to 1,
        OFFLINE_FREE_HINTS_PER_DAY to 3,
        MISTAKE_LIMIT_COUNT to 3,
        STREAK_FREE_FREEZES_PER_WEEK to 1,
    )

    fun interstitialLevelsKey(gameId: String, boardSize: Int): String = when {
        gameId == "nonogram" && boardSize == 5 -> "interstitial_levels_nonogram_5x5"
        else -> "interstitial_levels_$gameId"
    }

    fun booleanDefault(key: String): Boolean = booleanDefaults[key]
        ?: throw IllegalArgumentException("Unknown Boolean config key: $key")

    fun intDefault(key: String): Int = integerDefaults[key]
        ?: throw IllegalArgumentException("Unknown integer config key: $key")

    fun allDefaults(): Map<String, Any> = booleanDefaults + integerDefaults
}
