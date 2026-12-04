package com.datathecodie.witgrid.engine.tactics

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class TacticsHintKey(override val id: String, override val english: String) : HintKey {
    FORCES_ONE("hint_tactics_forces_one", "%1\$s forces %2\$s and sets up %3\$s."),
    FORCES_ALL("hint_tactics_forces_all", "%1\$s leaves a mating continuation against every reply, including %2\$s after %3\$s."),
    SMOTHERED("hint_tactics_smothered", "The knight on %1\$s delivers smothered mate because the king's own pieces block every escape square."),
    BACK_RANK("hint_tactics_back_rank", "The move to %1\$s delivers back-rank mate because the king's own pieces block escape from the rank."),
    ANASTASIA("hint_tactics_anastasia", "The rook on %1\$s delivers Anastasia's mate because the knight and pawn seal the neighbouring file."),
    ARABIAN("hint_tactics_arabian", "The rook on %1\$s delivers Arabian mate, protected by the knight that also cuts off the corner escape."),
    CHECKMATE("hint_tactics_checkmate", "The move to %1\$s delivers checkmate because the king on %2\$s has no legal defence."),
    ACTION_CAPTURE("hint_tactics_action_capture", "The capture on %1\$s"),
    ACTION_CHECK("hint_tactics_action_check", "The checking move to %1\$s"),
    MOVE("hint_tactics_move", "%1\$s to %2\$s"),
    FOLLOW_CHECK("hint_tactics_follow_check", "a check on %1\$s"),
    FOLLOW_CAPTURE("hint_tactics_follow_capture", "a capture on %1\$s"),
    FOLLOW_MATE("hint_tactics_follow_mate", "%1\$s on %2\$s"),
    FORCES_MATE_NAME("hint_tactics_forces_mate_name", "forces mate"),
    CHECKMATE_NAME("hint_tactics_checkmate_name", "checkmate"),
    BACK_RANK_NAME("hint_tactics_back_rank_name", "back-rank mate"),
    SMOTHERED_NAME("hint_tactics_smothered_name", "smothered mate"),
    ANASTASIA_NAME("hint_tactics_anastasia_name", "Anastasia's mate"),
    ARABIAN_NAME("hint_tactics_arabian_name", "Arabian mate"),
    ANASTASIA_FOLLOW_NAME("hint_tactics_anastasia_follow_name", "anastasia's mate"),
    ARABIAN_FOLLOW_NAME("hint_tactics_arabian_follow_name", "arabian mate");
}
