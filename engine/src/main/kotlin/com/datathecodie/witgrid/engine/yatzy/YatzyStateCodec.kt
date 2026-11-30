package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object YatzyStateCodec {
    private const val MAGIC = 0x57595A53 // "WYZS"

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
        YatzyState(puzzle, dice, rollsUsed, scores, turnsPlayed, continued)
    }
}
