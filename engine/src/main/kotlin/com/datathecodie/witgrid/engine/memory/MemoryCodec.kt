package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.PlayBankLine

/** Canonical bank line and payload codec for a seeded Memory Pairs deal. */
object MemoryCodec {
    fun decodeLine(line: String): MemoryPuzzle {
        val bank = PlayBankLine.decode(line)
        val fields = bank.payload.split(',')
        require(fields.size == 4) { "Memory payload must contain width, height, seed and flip limit" }
        val width = requireNotNull(fields[0].toIntOrNull()) { "Invalid board width" }
        val height = requireNotNull(fields[1].toIntOrNull()) { "Invalid board height" }
        val seed = requireNotNull(fields[2].toLongOrNull()) { "Invalid layout seed" }
        val flipLimit = if (fields[3] == "-") null else {
            requireNotNull(fields[3].toIntOrNull()) { "Invalid flip limit" }
        }
        return MemoryPuzzle(bank.id, bank.pack, bank.difficulty, width, height, seed, flipLimit)
            .also { require(bank.size == it.cellCount) { "Bank size does not match board dimensions" } }
    }

    fun encodePuzzle(puzzle: MemoryPuzzle): String = PlayBankLine(
        id = puzzle.bankId,
        size = puzzle.cellCount,
        payload = "${puzzle.width},${puzzle.height},${puzzle.seed},${puzzle.flipLimit ?: "-"}",
        pack = puzzle.pack,
        difficulty = puzzle.difficulty,
    ).encode()

    fun encodeState(state: MemoryState): ByteArray {
        MemoryRules.validateState(state)
        return MemoryStateCodec.encode(state)
    }

    fun decodeState(bytes: ByteArray): MemoryState = MemoryStateCodec.decode(bytes)
}
