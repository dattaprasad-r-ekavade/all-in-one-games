package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** Versioned save codec for Memory Pairs. */
object MemoryStateCodec {
    private const val MAGIC = 0x574D5032 // "WMP2", format 2 adds the Continue allowance.

    fun encode(state: MemoryState): ByteArray {
        MemoryRules.validateState(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(MemoryCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.faceUp.size)
            state.faceUp.forEach(output::writeBoolean)
            state.matched.forEach(output::writeBoolean)
            output.writeInt(state.flipCount)
            output.writeInt(state.extraFlips)
        }
    }

    fun decode(bytes: ByteArray): MemoryState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = MemoryCodec.decodeLine(input.readUTF())
        val cellCount = input.readInt()
        require(cellCount == puzzle.cellCount) { "Saved card count does not match board" }
        val faceUp = List(cellCount) { input.readBoolean() }
        val matched = List(cellCount) { input.readBoolean() }
        val flipCount = input.readInt()
        val extraFlips = input.readInt()
        MemoryState(puzzle, faceUp, matched, flipCount, extraFlips).also(MemoryRules::validateState)
    }
}
