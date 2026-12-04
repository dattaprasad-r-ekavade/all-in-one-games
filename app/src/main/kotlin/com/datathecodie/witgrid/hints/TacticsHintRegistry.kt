package com.datathecodie.witgrid.hints

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.Technique

internal val tacticsHintRegistry: Map<String, Int> = mapOf(
    "hint_tactics_forces_one" to R.string.hint_tactics_forces_one,
    "hint_tactics_forces_all" to R.string.hint_tactics_forces_all,
    "hint_tactics_smothered" to R.string.hint_tactics_smothered,
    "hint_tactics_back_rank" to R.string.hint_tactics_back_rank,
    "hint_tactics_anastasia" to R.string.hint_tactics_anastasia,
    "hint_tactics_arabian" to R.string.hint_tactics_arabian,
    "hint_tactics_checkmate" to R.string.hint_tactics_checkmate,
    "hint_tactics_action_capture" to R.string.hint_tactics_action_capture,
    "hint_tactics_action_check" to R.string.hint_tactics_action_check,
    "hint_tactics_move" to R.string.hint_tactics_move,
    "hint_tactics_follow_check" to R.string.hint_tactics_follow_check,
    "hint_tactics_follow_capture" to R.string.hint_tactics_follow_capture,
    "hint_tactics_follow_mate" to R.string.hint_tactics_follow_mate,
    "hint_tactics_forces_mate_name" to R.string.hint_tactics_forces_mate_name,
    "hint_tactics_checkmate_name" to R.string.hint_tactics_checkmate_name,
    "hint_tactics_back_rank_name" to R.string.hint_tactics_back_rank_name,
    "hint_tactics_smothered_name" to R.string.hint_tactics_smothered_name,
    "hint_tactics_anastasia_name" to R.string.hint_tactics_anastasia_name,
    "hint_tactics_arabian_name" to R.string.hint_tactics_arabian_name,
    "hint_tactics_anastasia_follow_name" to R.string.hint_tactics_anastasia_follow_name,
    "hint_tactics_arabian_follow_name" to R.string.hint_tactics_arabian_follow_name,
)

internal val tacticsTechniqueNames: Map<Technique, Int> = mapOf(
    Technique("check", "Check", 0) to R.string.hint_technique_tactics_check,
    Technique("capture", "Forced capture", 1) to R.string.hint_technique_tactics_capture,
    Technique("forces-mate", "Forces mate", 2) to R.string.hint_technique_tactics_forces_mate,
    Technique("checkmate", "Checkmate", 3) to R.string.hint_technique_tactics_checkmate,
    Technique("back-rank-mate", "Back-rank mate", 4) to R.string.hint_technique_tactics_back_rank_mate,
    Technique("smothered-mate", "Smothered mate", 5) to R.string.hint_technique_tactics_smothered_mate,
    Technique("anastasia-mate", "Anastasia's mate", 6) to R.string.hint_technique_tactics_anastasia_mate,
    Technique("arabian-mate", "Arabian mate", 7) to R.string.hint_technique_tactics_arabian_mate,
)
