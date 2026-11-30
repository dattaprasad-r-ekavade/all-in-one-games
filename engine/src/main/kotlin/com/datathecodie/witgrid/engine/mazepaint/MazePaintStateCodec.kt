package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object MazePaintStateCodec {
    private const val MAGIC = 0x574D5053 // "WMPS"

    fun encode(state: MazePaintState): ByteArray {
        validate(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(MazePaintCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.ballCell)
            output.writeInt(state.paintedCells.size)
            state.paintedCells.sorted().forEach(output::writeInt)
            output.writeInt(state.rollCount)
        }
    }

    fun decode(bytes: ByteArray): MazePaintState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val puzzle = MazePaintCodec.decodeLine(input.readUTF())
            val ballCell = input.readInt()
            val paintedCount = input.readInt()
            require(paintedCount in 1..puzzle.openCells.size) { "Invalid painted cell count" }
            val paintedCells = LinkedHashSet<Int>(paintedCount)
            repeat(paintedCount) {
                val cell = input.readInt()
                require(cell in puzzle.openCells) { "Painted cell is outside the open maze" }
                require(paintedCells.add(cell)) { "Duplicate painted cell" }
            }
            val rollCount = input.readInt()
            MazePaintState(puzzle, ballCell, paintedCells, rollCount).also(::validate)
        }

    private fun validate(state: MazePaintState) {
        require(state.ballCell in state.puzzle.openCells) { "Ball is outside the open maze" }
        require(state.paintedCells.isNotEmpty()) { "The starting cell must be painted" }
        require(state.paintedCells.all { it in state.puzzle.openCells }) { "Painted cell is outside the open maze" }
        require(state.ballCell in state.paintedCells) { "Ball cell must be painted" }
        require(state.rollCount >= 0) { "Roll count must not be negative" }
    }
}
