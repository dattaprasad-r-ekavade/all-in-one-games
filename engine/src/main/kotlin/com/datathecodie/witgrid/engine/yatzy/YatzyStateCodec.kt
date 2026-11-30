package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object YatzyStateCodec {
    private const val MAGIC = 0x57595A32 // "WYZ2", state format includes the last scored category.

    fun encode(state: YatzyState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeUTF(YatzyCodec.encodePuzzle(state.puzzle))
        state.dice.forEach(output::writeInt)
        output.writeInt(state.rollsUsed)
        state.scores.forEach { score ->
            output.writeBoolean(score != null)
            if (score != null) output.writeInt(score)
        }
        output.writeInt(state.turnsPlayed)
        output.writeBoolean(state.continued)
        output.writeInt(state.lastScored?.ordinal ?: -1)
    }

    fun decode(bytes: ByteArray): YatzyState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = YatzyCodec.decodeLine(input.readUTF())
        val dice = List(YatzyState.DICE_COUNT) { input.readInt() }
        val rollsUsed = input.readInt()
        val scores = List(YatzyCategory.entries.size) {
            if (input.readBoolean()) input.readInt() else null
        }
        val turnsPlayed = input.readInt()
        val continued = input.readBoolean()
        val lastScoredOrdinal = input.readInt()
        require(lastScoredOrdinal in -1 until YatzyCategory.entries.size) { "Invalid last scored category" }
        val lastScored = if (lastScoredOrdinal == -1) null else YatzyCategory.entries[lastScoredOrdinal]
        scores.forEachIndexed { index, score ->
            if (score != null) {
                val category = YatzyCategory.entries[index]
                require(YatzyRules.isAttainableScore(category, score)) {
                    "Score $score cannot be rolled in $category"
                }
            }
        }
        require(scores.any { it == null } || lastScored != null) {
            "A finished scorecard needs the category scored last"
        }
        YatzyState(puzzle, dice, rollsUsed, scores, turnsPlayed, continued, lastScored)
    }
}
