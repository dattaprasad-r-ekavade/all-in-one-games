package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object MinesweeperStateCodec {
    private const val MAGIC = 0x574D5357 // "WMSW"

    fun encode(state: MinesweeperState): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(MinesweeperCodec.encodePuzzle(state.puzzle))
            output.writeUTF(encodeBits(state.revealed))
            output.writeUTF(encodeBits(state.flagged))
            output.writeInt(state.hitMine?.index ?: -1)
        }

    fun decode(bytes: ByteArray): MinesweeperState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val puzzle = MinesweeperCodec.decodeLine(input.readUTF())
            val revealed = decodeBits(input.readUTF(), puzzle.cellCount)
            val flagged = decodeBits(input.readUTF(), puzzle.cellCount)
            val hitIndex = input.readInt()
            require(hitIndex == -1 || hitIndex in 0 until puzzle.cellCount) {
                "Hit mine index out of range: $hitIndex"
            }
            require((0 until puzzle.cellCount).none { revealed[it] && flagged[it] }) {
                "A cell cannot be both revealed and flagged"
            }
            val mines = MinesweeperRules.minesFor(puzzle)
            val hitMine = if (hitIndex >= 0) Cell(hitIndex) else null
            val revealedMines = revealed.indices.filter { revealed[it] && mines[it] }
            if (hitMine == null) {
                require(revealedMines.isEmpty()) { "Save reveals a mine without a hit" }
            } else {
                require(revealedMines == listOf(hitMine.index)) {
                    "Save hit mine does not match revealed mines"
                }
                require(revealed[hitMine.index]) { "Hit mine must be revealed" }
            }
            val opening = MinesweeperRules.openingFlood(puzzle, mines)
            require(opening.indices.all { index -> !opening[index] || revealed[index] }) {
                "Save hides a cell from the opening flood"
            }
            MinesweeperState(puzzle, mines, revealed, flagged, hitMine)
        }

    private fun encodeBits(flags: List<Boolean>): String =
        flags.joinToString(separator = "") { if (it) "1" else "0" }

    private fun decodeBits(encoded: String, cellCount: Int): List<Boolean> {
        require(encoded.length == cellCount) {
            "Mark string length ${encoded.length} does not match $cellCount"
        }
        return encoded.map { ch ->
            when (ch) {
                '1' -> true
                '0' -> false
                else -> throw IllegalArgumentException("Invalid mark character: $ch")
            }
        }
    }
}
