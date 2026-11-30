package com.datathecodie.witgrid.engine.yatzy

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine

/** Family B bank codec; the payload contains the deterministic deal seed. */
object YatzyCodec {
    fun targetFor(pack: Pack): Int = when (pack) {
        Pack.EASY -> 150
        Pack.MEDIUM -> 190
        Pack.HARD -> 210
        Pack.EXPERT -> 250
    }

    fun difficultyFor(pack: Pack): String = when (pack) {
        Pack.EASY -> "d1"
        Pack.MEDIUM -> "d2"
        Pack.HARD -> "d3"
        Pack.EXPERT -> "d4"
    }

    fun decodeLine(line: String): YatzyPuzzle {
        val bank = PlayBankLine.decode(line)
        require(bank.size == YatzyState.DICE_COUNT) { "Yatzy deals have five dice" }
        val seed = requireNotNull(bank.payload.toLongOrNull()) { "Invalid deal seed" }
        return YatzyPuzzle(bank.id, bank.pack, bank.difficulty, seed, targetFor(bank.pack))
    }

    fun encodePuzzle(puzzle: YatzyPuzzle): String {
        require(puzzle.targetScore == targetFor(puzzle.pack)) { "Target does not match pack" }
        return PlayBankLine(
            id = puzzle.bankId,
            size = YatzyState.DICE_COUNT,
            payload = puzzle.seed.toString(),
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
    }
}
