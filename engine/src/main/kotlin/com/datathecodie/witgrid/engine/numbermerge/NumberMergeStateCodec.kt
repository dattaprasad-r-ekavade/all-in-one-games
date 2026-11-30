package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object NumberMergeStateCodec {
    private const val MAGIC = 0x574E4D53 // "WNMS"

    fun encode(state: NumberMergeState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeUTF(NumberMergeCodec.encodePuzzle(state.puzzle))
        output.writeInt(state.tiles.size)
        state.tiles.forEach { row ->
            output.writeInt(row.size)
            row.forEach(output::writeInt)
        }
        output.writeInt(state.moveCount)
        output.writeInt(state.randomDrawCount)
    }

    fun decode(bytes: ByteArray): NumberMergeState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = NumberMergeCodec.decodeLine(input.readUTF())
        val size = input.readInt()
        require(size == NumberMergeCodec.boardSize(puzzle.pack)) { "Saved board size does not match the pack" }
        val tiles = List(size) {
            val rowSize = input.readInt()
            require(rowSize == size) { "Saved board row has the wrong size" }
            List(rowSize) { input.readInt() }
        }
        NumberMergeRules.validateBoard(tiles, size)
        val moveCount = input.readInt()
        val randomDrawCount = input.readInt()
        require(moveCount >= 0) { "Invalid move count" }
        require(randomDrawCount >= 0 && randomDrawCount % 2 == 0) { "Invalid random draw count" }
        NumberMergeState(puzzle, tiles, moveCount, randomDrawCount)
    }
}
