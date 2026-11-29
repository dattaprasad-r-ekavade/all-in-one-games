package com.datathecodie.witgrid.engine.spider

import com.datathecodie.witgrid.engine.core.PlayBankLine

/**
 * Family B bank-line codec for [SpiderPuzzle].
 */
object SpiderCodec {
    const val DECK_SIZE = SpiderDeal.DECK_SIZE

    /** Decodes a Family B bank line into a [SpiderPuzzle]. */
    fun decodeLine(line: String): SpiderPuzzle {
        val bank = PlayBankLine.decode(line)
        require(bank.size == DECK_SIZE) {
            "Expected Spider size $DECK_SIZE, got ${bank.size}"
        }
        val seed = bank.payload.removePrefix("seed=").toLongOrNull()
            ?: throw IllegalArgumentException("Invalid deal seed in bank line: ${bank.payload}")
        return SpiderPuzzle(
            bankId = bank.id,
            pack = bank.pack,
            difficulty = bank.difficulty,
            seed = seed,
            size = bank.size,
        )
    }

    /** Encodes [puzzle] into its canonical Family B bank line. */
    fun encodePuzzle(puzzle: SpiderPuzzle): String =
        PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.size,
            payload = puzzle.seed.toString(),
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
}
