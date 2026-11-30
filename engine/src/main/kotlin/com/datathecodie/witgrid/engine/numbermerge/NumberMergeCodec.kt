package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine

object NumberMergeCodec {
    fun decodeLine(line: String): NumberMergePuzzle {
        val bankLine = PlayBankLine.decode(line)
        val boardSize = NumberMergeRules.boardSize(bankLine.pack)
        require(bankLine.size == boardSize) { "Board size does not match the pack" }
        val parts = bankLine.payload.split(':', limit = 2)
        val seed = parts.first().toLongOrNull()
        requireNotNull(seed) { "Payload must be a signed 64-bit seed" }
        val startingTiles = if (parts.size == 1) {
            null
        } else {
            val values = parts[1].split(',').map {
                requireNotNull(it.toIntOrNull()) { "Invalid starting tile" }
            }
            require(values.size == boardSize * boardSize) { "Starting board dimensions do not match the pack" }
            values.chunked(boardSize).also { NumberMergeRules.validateBoard(it, boardSize) }
        }
        return NumberMergePuzzle(bankLine.id, bankLine.pack, bankLine.difficulty, seed, startingTiles)
    }

    fun encodePuzzle(puzzle: NumberMergePuzzle): String {
        val boardSize = NumberMergeRules.boardSize(puzzle.pack)
        puzzle.startingTiles?.let { NumberMergeRules.validateBoard(it, boardSize) }
        val payload = puzzle.startingTiles?.let { tiles ->
            "${puzzle.seed}:${tiles.flatten().joinToString(",")}"
        } ?: puzzle.seed.toString()
        return PlayBankLine(
            id = puzzle.bankId,
            size = boardSize,
            payload = payload,
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
    }

    fun targetTile(pack: Pack): Int = NumberMergeRules.targetTile(pack)

    fun boardSize(pack: Pack): Int = NumberMergeRules.boardSize(pack)
}
