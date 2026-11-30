package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object SlidingStateCodec {
    private const val MAGIC = 0x57534C53 // "WSLS"

    fun encode(state: SlidingState): ByteArray {
        validateState(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(SlidingCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.moveCount)
            output.writeInt(state.tiles.size)
            state.tiles.forEach(output::writeInt)
        }
    }

    fun decode(bytes: ByteArray): SlidingState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val puzzle = SlidingCodec.decodeLine(input.readUTF())
        val moveCount = input.readInt()
        require(moveCount >= 0) { "Invalid move count" }
        val tileCount = input.readInt()
        require(tileCount == puzzle.size * puzzle.size) { "Saved tile count does not match the board" }
        val tiles = List(tileCount) { input.readInt() }
        SlidingRules.validateTiles(puzzle.size, tiles)
        require(SlidingRules.isSolvable(puzzle.size, tiles)) { "Saved tile permutation is not solvable" }
        SlidingState(puzzle, tiles, moveCount)
    }

    private fun validateState(state: SlidingState) {
        SlidingCodec.encodePuzzle(state.puzzle)
        require(state.moveCount >= 0) { "Invalid move count" }
        SlidingRules.validateTiles(state.puzzle.size, state.tiles)
        require(SlidingRules.isSolvable(state.puzzle.size, state.tiles)) { "Saved tile permutation is not solvable" }
    }
}
