package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object BlockEscapeStateCodec {
    private const val MAGIC = 0x57424553 // "WBES"

    fun encode(state: BlockEscapeState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeUTF(BlockEscapeCodec.encodePuzzle(state.puzzle))
        output.writeBoolean(state.escaped)
        output.writeInt(state.moveCount)
        output.writeInt(state.blocks.size)
        state.blocks.forEach { block ->
            output.writeInt(block.id)
            output.writeInt(block.row)
            output.writeInt(block.column)
        }
    }

    fun decode(bytes: ByteArray): BlockEscapeState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = BlockEscapeCodec.decodeLine(input.readUTF())
        val escaped = input.readBoolean()
        val moveCount = input.readInt()
        require(moveCount >= 0) { "Move count must not be negative" }
        val count = input.readInt()
        require(count == puzzle.blocks.size) { "Saved block count does not match the puzzle" }
        val positions = HashMap<Int, Pair<Int, Int>>()
        repeat(count) {
            val id = input.readInt()
            val row = input.readInt()
            val column = input.readInt()
            require(positions.put(id, row to column) == null) { "Duplicate saved block id" }
        }
        require(positions.keys == puzzle.blocks.map { it.id }.toSet()) { "Saved blocks do not match the puzzle" }
        val blocks = puzzle.blocks.map { block ->
            val (row, column) = requireNotNull(positions[block.id])
            block.copy(row = row, column = column)
        }
        BlockEscapeState(puzzle, blocks, escaped, moveCount)
    }
}
