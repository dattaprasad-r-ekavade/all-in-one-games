package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine

object NumberMergeCodec {
    fun decodeLine(line: String): NumberMergePuzzle {
        val bankLine = PlayBankLine.decode(line)
        require(bankLine.size == NumberMergeRules.boardSize(bankLine.pack)) { "Board size does not match the pack" }
        val seed = bankLine.payload.toLongOrNull()
        requireNotNull(seed) { "Payload must be a signed 64-bit seed" }
        return NumberMergePuzzle(bankLine.id, bankLine.pack, bankLine.difficulty, seed)
    }

    fun encodePuzzle(puzzle: NumberMergePuzzle): String = PlayBankLine(
        id = puzzle.bankId,
        size = NumberMergeRules.boardSize(puzzle.pack),
        payload = puzzle.seed.toString(),
        pack = puzzle.pack,
        difficulty = puzzle.difficulty,
    ).encode()

    fun targetTile(pack: Pack): Int = NumberMergeRules.targetTile(pack)

    fun boardSize(pack: Pack): Int = NumberMergeRules.boardSize(pack)
}
