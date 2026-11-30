package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** Versioned save codec for Shikaku player states. */
object ShikakuStateCodec {
    private const val MAGIC = 0x5753484B // "WSHK"

    fun encode(state: ShikakuState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeUTF(ShikakuCodec.encode(state.puzzle))
        output.writeInt(state.rectangleIds.size)
        state.rectangleIds.forEach { output.writeByte(it ?: 0) }
    }

    fun decode(bytes: ByteArray): ShikakuState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = ShikakuCodec.decode(input.readUTF())
        val cellCount = input.readInt()
        require(cellCount == puzzle.grid.cellCount) { "Shikaku save has the wrong cell count" }
        val ids = List<Int?>(cellCount) {
            input.readUnsignedByte().also { id ->
                require(id <= puzzle.rectangleCount) { "Shikaku save has an invalid rectangle ID" }
            }.takeIf { it != 0 }
        }
        ShikakuState(puzzle, ids)
    }
}
