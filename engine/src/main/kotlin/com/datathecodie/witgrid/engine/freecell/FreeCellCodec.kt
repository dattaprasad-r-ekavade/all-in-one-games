package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Deck
import com.datathecodie.witgrid.engine.core.PlayBankLine

object FreeCellCodec {
    const val DECK_SIZE = Deck.STANDARD_SIZE

    fun decodeLine(line: String): FreeCellPuzzle {
        val bank = PlayBankLine.decode(line)
        require(bank.size == DECK_SIZE) {
            "Expected FreeCell size $DECK_SIZE, got ${bank.size}"
        }
        val seed = bank.payload.removePrefix("seed=").toLongOrNull()
            ?: throw IllegalArgumentException("Invalid deal seed in bank line: ${bank.payload}")
        return FreeCellPuzzle(
            bankId = bank.id,
            pack = bank.pack,
            difficulty = bank.difficulty,
            seed = seed,
            size = bank.size,
        )
    }

    fun encodePuzzle(puzzle: FreeCellPuzzle): String =
        PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.size,
            payload = puzzle.seed.toString(),
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
}
